"""Normalisation tests for the property vertical (ported cleaner behaviour)."""

from decimal import Decimal
import sys
from pathlib import Path

import pytest

sys.path.append(str(Path(__file__).resolve().parents[1]))

from app.scrapers.property_clean import (
    derive_price_rates,
    detect_short_term,
    normalize_property_payload,
    outlier_reason,
    parse_bedrooms,
    parse_location,
    parse_price,
    parse_size,
)


@pytest.mark.parametrize(
    ("raw", "total", "per_perch"),
    [
        ("Rs. 45 Mn", Decimal("45000000"), None),
        ("Rs 45 million", Decimal("45000000"), None),
        ("Rs 2.5M", Decimal("2500000.0"), None),
        ("LKR 95,000,000", Decimal("95000000"), None),
        ("Rs 84,000,000", Decimal("84000000"), None),
        ("Rs. 30,000 per month", Decimal("30000"), None),
        ("Rs 12,500 per perch", None, Decimal("12500")),
        ("Rs 450,000 per perch", None, Decimal("450000")),
        ("Negotiable", None, None),
        ("", None, None),
        (None, None, None),
    ],
)
def test_parse_price_handles_marketplace_spellings(raw, total, per_perch):
    assert parse_price(raw) == (total, per_perch)


def test_parse_size_converts_acres_to_perches():
    # 1 acre = 160 perches, the ratio the source cleaner used.
    assert parse_size("2 acres") == (Decimal("320"), None)
    assert parse_size("0.5 acre") == (Decimal("80.0"), None)


def test_parse_size_reads_perches_and_square_feet():
    assert parse_size("17.5 perches") == (Decimal("17.5"), None)
    assert parse_size("1,170.0 perches") == (Decimal("1170.0"), None)
    assert parse_size("1,816.0 sqft") == (None, Decimal("1816.0"))
    assert parse_size("2,500 sq ft") == (None, Decimal("2500"))


def test_parse_size_fills_land_and_floor_from_one_string():
    assert parse_size("20 perch land, 2500 sqft house") == (
        Decimal("20"),
        Decimal("2500"),
    )


def test_parse_size_ignores_text_without_a_size():
    assert parse_size("Luxury house in Colombo") == (None, None)
    assert parse_size(None) == (None, None)


def test_per_perch_rate_plus_land_size_derives_total_price():
    price, per_perch = parse_price("Rs 900,000 per perch")
    perches, _ = parse_size("6.3 perches")

    total, rate = derive_price_rates(price, per_perch, perches)

    assert total == Decimal("5670000.00")
    assert rate == Decimal("900000")


def test_total_price_plus_land_size_derives_per_perch_rate():
    total, rate = derive_price_rates(Decimal("9000000"), None, Decimal("15.0"))

    assert total == Decimal("9000000")
    assert rate == Decimal("600000.00")


def test_short_term_rental_detected_from_price_and_copy():
    assert detect_short_term("Rs 15,000 per night", "Beach villa")
    assert detect_short_term("Rs 25,000 /day", "Villa")
    assert detect_short_term("Rs 300,000 per month", "Holiday home in Galle")
    assert detect_short_term("Rs 60,000", "Airbnb style annex")
    assert not detect_short_term("Rs 60,000 per month", "Three bedroom house")


@pytest.mark.parametrize(
    ("raw_location", "district", "city"),
    [
        ("Kohuwala, Colombo", "Colombo", "Kohuwala"),
        ("Nugegoda", "Colombo", "Nugegoda"),
        ("Weligama, Matara", "Matara", "Weligama"),
        ("Negombo, Gampaha", "Gampaha", "Negombo"),
        ("Jaffna", "Jaffna", "Jaffna"),
        ("Batticaloa", "Batticaloa", "Batticaloa"),
    ],
)
def test_parse_location_resolves_suburb_to_district(raw_location, district, city):
    resolved_district, resolved_city, confidence = parse_location(raw_location)

    assert resolved_district == district
    assert resolved_city == city
    assert confidence == "high"


def test_parse_location_falls_back_to_trailing_part():
    district, city, confidence = parse_location("Somewhere New, Ratnapura")

    assert district == "Ratnapura"
    assert city == "Somewhere New"
    assert confidence in {"high", "medium"}


def test_parse_location_on_empty_input_is_low_confidence():
    assert parse_location(None) == (None, None, "low")
    assert parse_location("") == (None, None, "low")


def test_parse_bedrooms_reads_title_and_studio():
    assert parse_bedrooms("3 Bedroom Apartment in Colombo") == 3
    assert parse_bedrooms("Studio annex in Dehiwala") == 1
    assert parse_bedrooms("Land for sale") is None


def test_outlier_bands_split_sale_and_rent():
    assert "Sale price too low" in outlier_reason(
        listing_type="sale",
        price_lkr=Decimal("300000"),
        price_per_perch=None,
        land_size_perches=None,
    )
    assert outlier_reason(
        listing_type="sale",
        price_lkr=Decimal("45000000"),
        price_per_perch=Decimal("3000000"),
        land_size_perches=Decimal("15"),
    ) is None
    assert outlier_reason(
        listing_type="rent",
        price_lkr=Decimal("35000"),
        price_per_perch=None,
        land_size_perches=None,
    ) is None
    assert "Rent too low" in outlier_reason(
        listing_type="rent",
        price_lkr=Decimal("1000"),
        price_per_perch=None,
        land_size_perches=None,
    )
    assert "per perch too low" in outlier_reason(
        listing_type="sale",
        price_lkr=Decimal("5000000"),
        price_per_perch=Decimal("500"),
        land_size_perches=Decimal("10"),
    )


def test_normalize_missing_fields_does_not_raise():
    payload = normalize_property_payload(
        {
            "source": "ikman_property",
            "source_id": "ad-1",
            "url": "https://ikman.lk/en/ad/ad-1",
            "title": "House for sale",
        }
    )

    assert payload is not None
    assert payload["price_lkr"] is None
    assert payload["land_size_perches"] is None
    assert payload["bedrooms"] is None
    assert payload["district"] is None
    assert payload["is_outlier"] is False


def test_normalize_rejects_unusable_rows():
    assert normalize_property_payload({}) is None
    assert normalize_property_payload(
        {"source_id": "x", "url": "https://example.com", "title": ""}
    ) is None


def test_normalize_marks_short_term_and_outliers():
    payload = normalize_property_payload(
        {
            "source": "lpw_property",
            "source_id": "55",
            "url": "https://example.com/55",
            "title": "Villa with nightly rate",
            "raw_price": "Rs 20,000 per night",
            "raw_location": "Unawatuna, Galle",
            "raw_size": "20 perches",
            "property_type": "house",
            "listing_type": "rent",
        }
    )

    assert payload is not None
    assert payload["is_short_term"] is True
    assert payload["district"] == "Galle"
    assert payload["land_size_perches"] == Decimal("20")
    assert payload["price_lkr"] == Decimal("20000")
