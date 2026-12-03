"""Property model, production schema patch, upsert and lifecycle wiring."""

import asyncio
import sys
from datetime import datetime, timedelta
from pathlib import Path

from sqlalchemy import create_engine, inspect, text
from sqlalchemy.orm import sessionmaker
from sqlalchemy.pool import StaticPool

sys.path.append(str(Path(__file__).resolve().parents[1]))

from app.scrapers.property_sync import run_property_source
from app.utils.listing_lifecycle import mark_inactive_listings
from app.utils.property_upsert import upsert_property_listing
from db.models import Base, CarListing, PropertyListing
from db.schema_patches import apply_schema_patches

_NOW = datetime(2026, 12, 2, 9, 0)  # naive UTC, matches utc_now()


def _session():
    engine = create_engine(
        "sqlite:///:memory:",
        connect_args={"check_same_thread": False},
        poolclass=StaticPool,
    )
    Base.metadata.create_all(bind=engine)
    return sessionmaker(bind=engine)()


def _payload(**overrides):
    data = {
        "source": "ikman_property",
        "source_id": "6b0eddbd746b99f092e8209b",
        "url": "https://ikman.lk/en/ad/house",
        "title": "Three bedroom house in Negombo",
        "property_type": "house",
        "listing_type": "sale",
        "price_lkr": 84000000,
        "price_per_perch": 5600000,
        "land_size_perches": 15,
        "floor_area_sqft": 4520,
        "bedrooms": 3,
        "bathrooms": 2,
        "district": "Gampaha",
        "city": "Negombo",
        "raw_location": "Negombo, Gampaha",
        "is_short_term": False,
        "is_outlier": False,
        "is_duplicate": False,
        "scraped_at": _NOW,
    }
    data.update(overrides)
    return data


def _naive(value):
    return value.replace(tzinfo=None) if value is not None and value.tzinfo else value


def test_property_listing_table_has_the_contract_columns():
    columns = {column.name for column in PropertyListing.__table__.columns}

    for required in (
        "id",
        "source",
        "source_id",
        "url",
        "title",
        "property_type",
        "listing_type",
        "price_lkr",
        "price_per_perch",
        "land_size_perches",
        "floor_area_sqft",
        "bedrooms",
        "bathrooms",
        "district",
        "city",
        "lat",
        "lng",
        "raw_location",
        "first_seen_at",
        "last_seen_at",
        "scraped_at",
        "content_updated_at",
        "is_active",
        "is_duplicate",
    ):
        assert required in columns

    index_names = {index.name for index in PropertyListing.__table__.indexes}
    assert "idx_property_listings_source_source_id" in index_names
    assert "idx_property_listings_district" in index_names
    assert "idx_property_listings_listing_type" in index_names
    assert "idx_property_listings_price" in index_names


def test_schema_patch_creates_property_table_on_a_legacy_database():
    engine = create_engine("sqlite:///:memory:")
    with engine.begin() as conn:
        conn.execute(
            text(
                "CREATE TABLE car_listings ("
                "id INTEGER PRIMARY KEY, source VARCHAR(20) NOT NULL, title TEXT)"
            )
        )

    apply_schema_patches(engine)

    inspector = inspect(engine)
    assert "property_listings" in inspector.get_table_names()
    columns = {column["name"] for column in inspector.get_columns("property_listings")}
    assert {"land_size_perches", "floor_area_sqft", "is_active"}.issubset(columns)
    index_names = {index["name"] for index in inspector.get_indexes("property_listings")}
    assert "idx_property_listings_district" in index_names


def test_upsert_inserts_then_updates_without_rewriting_first_seen():
    db = _session()
    assert upsert_property_listing(db, "ikman_property", _payload(), now=_NOW) is True
    db.commit()

    later = _NOW + timedelta(days=1)
    assert (
        upsert_property_listing(
            db,
            "ikman_property",
            _payload(title="House in Negombo — relisted", scraped_at=later),
            now=later,
        )
        is False
    )
    db.commit()

    listing = db.query(PropertyListing).one()
    assert listing.title == "House in Negombo — relisted"
    assert _naive(listing.first_seen_at) == _NOW
    assert _naive(listing.last_seen_at) == later


def test_price_change_bumps_content_updated_at_and_lifecycle_flips_back():
    db = _session()
    upsert_property_listing(db, "ikman_property", _payload(), now=_NOW)
    db.commit()

    listing = db.query(PropertyListing).one()
    listing.is_active = False
    stamp = _naive(listing.content_updated_at)
    db.commit()

    later = _NOW + timedelta(days=2)
    upsert_property_listing(
        db,
        "ikman_property",
        _payload(price_lkr=79000000, scraped_at=later),
        now=later,
    )
    db.commit()

    db.expire_all()
    listing = db.query(PropertyListing).one()
    assert listing.is_active is True
    assert listing.price_lkr == 79000000
    assert _naive(listing.content_updated_at) > (stamp or _NOW)


def test_cross_source_duplicate_is_flagged():
    db = _session()
    upsert_property_listing(db, "ikman_property", _payload(), now=_NOW)
    db.commit()

    upsert_property_listing(
        db,
        "lpw_property",
        _payload(
            source="lpw_property",
            source_id="41887213",
            url="https://www.lankapropertyweb.com/sale/property_details-41887213.html",
            raw_location="Colombo 07, Colombo",
        ),
        now=_NOW + timedelta(hours=2),
    )
    db.commit()

    canonical = db.query(PropertyListing).filter_by(source="ikman_property").one()
    duplicate = db.query(PropertyListing).filter_by(source="lpw_property").one()
    assert duplicate.is_duplicate is True
    assert duplicate.duplicate_of == canonical.id


def test_lifecycle_sweep_targets_property_rows_and_leaves_vehicles_alone():
    db = _session()
    old = _NOW - timedelta(days=30)

    for index in range(4):
        upsert_property_listing(
            db,
            "ikman_property",
            _payload(
                source_id=f"fresh-{index}",
                url=f"https://ikman.lk/en/ad/fresh-{index}",
                raw_location=f"Negombo {index}, Gampaha",
                scraped_at=_NOW,
            ),
            now=_NOW,
        )
    stale = PropertyListing(
        source="ikman_property",
        source_id="stale-1",
        url="https://ikman.lk/en/ad/stale-1",
        title="Stale property",
        scraped_at=old,
        first_seen_at=old,
        last_seen_at=old,
        is_active=True,
    )
    db.add(stale)

    vehicle = CarListing(
        source="ikman",
        source_id="car-1",
        scraped_at=old,
        first_seen_at=old,
        last_seen_at=old,
        make="Toyota",
        model="Aqua",
        price_lkr=5_000_000,
        title="Toyota Aqua",
        url="https://example.com/car-1",
        is_active=True,
    )
    db.add(vehicle)
    db.commit()

    result = mark_inactive_listings(db, model=PropertyListing, now=_NOW)

    assert result["deactivated_by_source"] == {"ikman_property": 1}
    db.expire_all()
    assert db.query(PropertyListing).filter_by(source_id="stale-1").one().is_active is False
    assert db.query(PropertyListing).filter_by(source_id="fresh-0").one().is_active is True
    assert db.query(CarListing).filter_by(source_id="car-1").one().is_active is True


class _FakeScraper:
    SOURCE = "ikman_property"

    def __init__(self, db):
        self.db = db

    async def scrape(self, max_pages: int = 5):
        upsert_property_listing(
            self.db,
            self.SOURCE,
            _payload(source_id="run-1", url="https://ikman.lk/en/ad/run-1"),
            now=_NOW,
        )
        self.db.commit()
        return 1, 1


def test_run_property_source_returns_found_new_and_lifecycle_counts():
    db = _session()

    result = asyncio.run(run_property_source(_FakeScraper, db, max_pages=1))

    assert result["source"] == "ikman_property"
    assert result["found"] == 1
    assert result["new"] == 1
    assert result["deactivated"] == 0
    assert db.query(PropertyListing).filter_by(source_id="run-1").one().is_active is True


def test_run_property_source_survives_an_empty_checkpoint():
    db = _session()

    result = asyncio.run(run_property_source(_FakeScraper, db, max_pages=1, run_lifecycle=False))

    assert result["warnings"] == []
    assert result["deactivated"] == 0
