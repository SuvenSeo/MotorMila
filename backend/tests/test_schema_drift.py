"""Regression guard for schema drift between the model and the patch list.

Production served 500s on every listing read for months while /health reported
"db ok": `car_listings` was missing the `images` column, because the column was
added to the ORM model but never to `_CAR_LISTING_COLUMN_PATCHES`. Aggregates
that project a few columns kept working, so nothing looked broken.

These tests fail if a model column again has no way of reaching an existing
database.
"""

from sqlalchemy import create_engine, inspect, text

from db.models import Base, CarListing
from db.schema_patches import _CAR_LISTING_COLUMN_PATCHES, apply_schema_patches


def _legacy_car_listings_schema() -> list[str]:
    """DDL for a car_listings table that predates the patched columns."""
    patched = {column for column, _pg, _sqlite in _CAR_LISTING_COLUMN_PATCHES}
    statements = []
    for column in CarListing.__table__.columns:
        if column.name in patched:
            continue
        statements.append(f'"{column.name}" TEXT')
    return statements


def test_every_car_listing_column_is_covered_by_patches():
    """Each model column must exist, or be addable by a patch."""
    columns = {column.name for column in CarListing.__table__.columns}
    patched = {column for column, _pg, _sqlite in _CAR_LISTING_COLUMN_PATCHES}
    base = set(Base.metadata.tables["car_listings"].columns.keys())
    uncovered = columns - patched - base
    assert not uncovered, f"model columns with no migration path: {sorted(uncovered)}"


def test_apply_schema_patches_adds_images_to_a_legacy_table():
    """A database created before `images` existed must gain it on startup."""
    engine = create_engine("sqlite://")
    statements = _legacy_car_listings_schema()
    with engine.begin() as conn:
        conn.execute(text(f"CREATE TABLE car_listings ({', '.join(statements)})"))

    assert "images" not in {c["name"] for c in inspect(engine).get_columns("car_listings")}

    apply_schema_patches(engine)

    present = {c["name"] for c in inspect(engine).get_columns("car_listings")}
    expected = {column.name for column in CarListing.__table__.columns}
    assert "images" in present
    assert not (expected - present), f"still missing after patch: {sorted(expected - present)}"


def test_full_row_select_works_after_patch():
    """The failure mode was a whole-row SELECT, so assert that specifically."""
    engine = create_engine("sqlite://")
    statements = _legacy_car_listings_schema()
    with engine.begin() as conn:
        conn.execute(text(f"CREATE TABLE car_listings ({', '.join(statements)})"))

    apply_schema_patches(engine)

    columns = ", ".join(f'"{c.name}"' for c in CarListing.__table__.columns)
    with engine.begin() as conn:
        rows = conn.execute(text(f"SELECT {columns} FROM car_listings")).fetchall()
    assert rows == []
