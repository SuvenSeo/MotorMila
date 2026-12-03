"""Guards for two defects the public snapshot shipped this week.

1. `manifest.json` reported `listing_count: 0` while `stats-summary.json` in the
   same directory reported 130,598. The daily stats-only run skips the catalog,
   and the manifest was written from the empty catalog, so it clobbered the last
   good count. Anything reading the manifest concluded the catalog was empty.

2. `district-prices.json` shipped Nuwara Eliya twice. The query groups by the
   raw scraper district string, and the endpoint normalised each row without
   merging, so two spellings of one district became two points.
"""

import json
import sys
from datetime import datetime, timezone
from pathlib import Path

from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

sys.path.append(str(Path(__file__).resolve().parents[1]))

import export_public_snapshots as export
from app.api.v1.endpoints.stats import merge_district_price_rows
from db.models import Base, CarListing


def _session():
    engine = create_engine("sqlite:///:memory:")
    Base.metadata.create_all(bind=engine)
    return sessionmaker(bind=engine)()


def _listing(source_id: str, *, district: str, price: int = 5_000_000) -> CarListing:
    now = datetime.now(timezone.utc)
    return CarListing(
        source="ikman",
        source_id=source_id,
        scraped_at=now,
        first_seen_at=now,
        last_seen_at=now,
        make="Toyota",
        model="Aqua",
        year=2018,
        price_lkr=price,
        district=district,
        title=source_id,
        url=f"https://example.com/{source_id}",
        is_outlier=False,
        is_active=True,
    )


def test_previous_manifest_counts_are_read_back():
    tmp = Path(_tmpdir())
    (tmp / "manifest.json").write_text(
        json.dumps({"listing_count": 130598, "priced_listing_count": 129878}),
        encoding="utf-8",
    )
    counts = export._read_previous_manifest_counts(tmp)
    assert counts == {"listing_count": 130598, "priced_listing_count": 129878}


def test_previous_manifest_counts_tolerate_a_missing_or_bad_file():
    tmp = Path(_tmpdir())
    assert export._read_previous_manifest_counts(tmp) == {}
    (tmp / "manifest.json").write_text("not json", encoding="utf-8")
    assert export._read_previous_manifest_counts(tmp) == {}
    (tmp / "manifest.json").write_text(json.dumps({"listing_count": "many"}), encoding="utf-8")
    assert export._read_previous_manifest_counts(tmp) == {}


def test_stats_only_run_keeps_the_last_good_listing_counts():
    tmp = Path(_tmpdir())
    (tmp / "manifest.json").write_text(
        json.dumps({"listing_count": 130598, "priced_listing_count": 129878}),
        encoding="utf-8",
    )

    db = _session()
    try:
        manifest = export.build_snapshot(tmp, skip_catalog=True, db=db)
    finally:
        db.close()

    assert manifest["listing_count"] == 130598
    assert manifest["priced_listing_count"] == 129878
    written = json.loads((tmp / "manifest.json").read_text(encoding="utf-8"))
    assert written["listing_count"] == 130598


def test_full_run_still_reports_its_own_counts():
    tmp = Path(_tmpdir())
    db = _session()
    try:
        db.add(_listing("a", district="Colombo"))
        db.add(_listing("b", district="Colombo"))
        db.commit()
        manifest = export.build_snapshot(tmp, skip_catalog=False, db=db)
    finally:
        db.close()

    assert manifest["listing_count"] == 2
    assert manifest["priced_listing_count"] == 2


def test_district_rows_merge_two_spellings_of_one_district():
    rows = [
        ("Nuwara Eliya", 284, 2_100_000.0),
        ("Nuwara-Eliya", 85, 1_600_000.0),
        ("Colombo", 10, 7_000_000.0),
    ]
    merged = merge_district_price_rows(rows)

    districts = [row[0] for row in merged]
    assert districts.count("Nuwara Eliya") == 1
    assert districts.count("Colombo") == 1

    nuwara = next(row for row in merged if row[0] == "Nuwara Eliya")
    assert nuwara[1] == 369
    expected_avg = (2_100_000.0 * 284 + 1_600_000.0 * 85) / 369
    assert abs(nuwara[2] - expected_avg) < 0.01


def test_district_rows_sort_by_count_and_drop_unknown_districts():
    rows = [
        ("Colombo", 10, 7_000_000.0),
        ("Gampaha", 40, 2_600_000.0),
        ("Nowhere Land", 900, 1.0),
    ]
    merged = merge_district_price_rows(rows)

    assert [row[0] for row in merged] == ["Gampaha", "Colombo"]
    assert all(row[1] > 0 and row[2] > 0 for row in merged)


def _tmpdir() -> str:
    import tempfile

    return tempfile.mkdtemp()
