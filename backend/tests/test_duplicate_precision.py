"""Dedupe precision, after a rule asymmetry halved the live catalog.

The price rule refuses a both-null match explicitly, and documents why. The
mileage rule did the opposite: a listing with no mileage skipped the mileage
filter entirely, so every mileage-less car of one make/model/year inside a 3%
price band matched every other one across sources. Mileage is frequently absent
on Sri Lankan ads, so this flagged roughly half the catalog as duplicate, and
`live_listing_filter` excludes duplicates from every live view.

These tests pin the rule: an unknown mileage must be corroborated by district
and title, and a pass that would flag too much of a source is refused rather
than applied.
"""

import sys
from datetime import datetime, timezone
from pathlib import Path

from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

sys.path.append(str(Path(__file__).resolve().parents[1]))

from app.utils.deduplication import (
    _mileage_match,
    _titles_agree,
    mark_duplicates_batch,
)
from db.models import Base, CarListing


def _session():
    engine = create_engine("sqlite:///:memory:")
    Base.metadata.create_all(bind=engine)
    return sessionmaker(bind=engine)()


def _listing(
    source_id: str,
    *,
    source: str = "ikman",
    district: str = "Colombo",
    title: str = "Toyota Aqua 2018",
    price: int = 5_000_000,
    mileage=None,
    year: int = 2018,
) -> CarListing:
    now = datetime.now(timezone.utc)
    return CarListing(
        source=source,
        source_id=source_id,
        scraped_at=now,
        first_seen_at=now,
        last_seen_at=now,
        make="Toyota",
        model="Aqua",
        year=year,
        price_lkr=price,
        mileage=mileage,
        district=district,
        title=title,
        url=f"https://example.com/{source_id}",
        is_outlier=False,
        is_duplicate=False,
        is_active=True,
    )


def test_unknown_mileage_requires_the_titles_to_agree():
    listing = _listing("a", title="Toyota Aqua S Grade 2018")
    same_car = _listing("b", title="Toyota Aqua S Grade 2018")
    other_car = _listing("c", title="Toyota Aqua G Leather 2015 import")

    assert _mileage_match(listing, same_car) is True
    assert _mileage_match(listing, other_car) is False


def test_titles_agree_measures_against_the_shorter_title():
    short = _listing("a", title="Toyota Aqua")
    long = _listing("b", title="Toyota Aqua S Grade 2018 pearl white low mileage")
    assert _titles_agree(short, long) is True


def test_known_mileage_still_matches_within_the_band():
    listing = _listing("a", mileage=50_000)
    close = _listing("b", mileage=51_000)
    far = _listing("c", mileage=120_000)

    assert _mileage_match(listing, close) is True
    assert _mileage_match(listing, far) is False


def test_cross_district_null_mileage_listings_are_not_duplicates():
    db = _session()
    try:
        db.add(_listing("a", district="Colombo", title="Toyota Aqua 2018"))
        db.add(_listing("b", source="riyasewana", district="Kandy", title="Toyota Aqua 2018"))
        db.commit()

        marked = mark_duplicates_batch(db)
    finally:
        db.close()

    assert marked == 0


def test_same_car_cross_posted_is_still_caught():
    db = _session()
    try:
        db.add(_listing("a", district="Colombo", title="Toyota Aqua S Grade 2018"))
        db.add(
            _listing(
                "b",
                source="riyasewana",
                district="Colombo",
                title="Toyota Aqua S Grade 2018",
            )
        )
        db.commit()

        marked = mark_duplicates_batch(db)
        duplicates = db.query(CarListing).filter(CarListing.is_duplicate == True).count()  # noqa: E712
    finally:
        db.close()

    assert marked == 1
    assert duplicates == 1


def test_a_pass_that_would_flag_too_much_of_a_source_is_refused():
    db = _session()
    try:
        # Forty distinct cars, each with a cross-posted twin: a pass that
        # applied them all would remove every one of them from live views.
        for index in range(40):
            db.add(
                _listing(
                    f"a{index}",
                    district="Colombo",
                    title=f"Toyota Aqua S Grade {2010 + index}",
                    year=2010 + index,
                )
            )
            db.add(
                _listing(
                    f"b{index}",
                    source="riyasewana",
                    district="Colombo",
                    title=f"Toyota Aqua S Grade {2010 + index}",
                    year=2010 + index,
                )
            )
        db.commit()

        marked = mark_duplicates_batch(db, max_duplicate_fraction=0.1)
        duplicates = db.query(CarListing).filter(CarListing.is_duplicate == True).count()  # noqa: E712
    finally:
        db.close()

    assert marked == 0
    assert duplicates == 0


def test_the_guard_lets_a_pass_through_when_the_rate_is_plausible():
    db = _session()
    try:
        for index in range(40):
            db.add(
                _listing(
                    f"a{index}",
                    district="Colombo",
                    title=f"Toyota Aqua S Grade {1980 + index}",
                    year=1980 + index,
                )
            )
        # One genuine cross-post out of forty-one listings.
        db.add(
            _listing(
                "b0",
                source="riyasewana",
                district="Colombo",
                title="Toyota Aqua S Grade 1980",
                year=1980,
            )
        )
        db.commit()

        marked = mark_duplicates_batch(db, max_duplicate_fraction=0.25)
    finally:
        db.close()

    assert marked == 1
