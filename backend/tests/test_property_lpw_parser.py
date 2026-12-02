"""Parser tests for the LankaPropertyWeb property source (search2 payloads)."""

import json
import sys
from decimal import Decimal
from pathlib import Path

sys.path.append(str(Path(__file__).resolve().parents[1]))

from app.scrapers.property_clean import normalize_property_payload
from app.scrapers.property_lpw import (
    SEARCH_TYPES,
    extract_bootstrap_credentials,
    map_lpw_property_ad,
)

FIXTURES = Path(__file__).parent / "fixtures" / "scraper_payloads"


def _ads() -> list[dict]:
    payload = json.loads((FIXTURES / "lpw_property_search.json").read_text())
    return payload["ads"]


def test_bootstrap_credentials_are_extracted_from_public_html():
    html = (FIXTURES / "lpw_bootstrap.html").read_text()

    token, secure_key = extract_bootstrap_credentials(html)

    assert token and token.count(".") == 2
    assert secure_key == "2JIOMXS"


def test_bootstrap_html_without_credentials_returns_nones():
    assert extract_bootstrap_credentials("<html>nothing here</html>") == (None, None)
    assert extract_bootstrap_credentials("") == (None, None)


def test_search_types_request_sale_rent_and_land():
    assert [search_type for search_type, _, _ in SEARCH_TYPES] == [
        "sales",
        "rentals",
        "land",
    ]


def test_house_ad_carries_beds_baths_size_and_coordinates():
    payload = map_lpw_property_ad(_ads()[0], default_property_type="house", default_listing_type="sale")
    normalized = normalize_property_payload(payload)

    assert normalized is not None
    assert normalized["source"] == "lpw_property"
    assert normalized["source_id"] == "41887213"
    assert normalized["property_type"] == "house"
    assert normalized["listing_type"] == "sale"
    assert normalized["price_lkr"] == Decimal("45000000")
    assert normalized["land_size_perches"] == Decimal("10")
    assert normalized["floor_area_sqft"] == Decimal("2500")
    assert normalized["bedrooms"] == 4
    assert normalized["bathrooms"] == 3
    assert normalized["district"] == "Colombo"
    assert normalized["city"] == "Colombo 07"
    assert normalized["lat"] == Decimal("6.9061")
    assert normalized["lng"] == Decimal("79.8657")
    assert normalized["geocode_confidence"] == "high"


def test_acre_land_ad_converts_to_perches():
    payload = map_lpw_property_ad(_ads()[1], default_listing_type="sale")
    normalized = normalize_property_payload(payload)

    assert normalized is not None
    assert normalized["property_type"] == "land"
    assert normalized["land_size_perches"] == Decimal("320")
    assert normalized["price_lkr"] == Decimal("28000000")
    assert normalized["district"] == "Matara"
    assert normalized["city"] == "Weligama"


def test_relative_links_are_absolutised():
    payload = map_lpw_property_ad(_ads()[1])

    assert payload["url"] == (
        "https://www.lankapropertyweb.com/sale/property_details-41887240.html"
    )


def test_nightly_villa_is_flagged_short_term():
    payload = map_lpw_property_ad(_ads()[2], default_listing_type="rent")
    normalized = normalize_property_payload(payload)

    assert normalized is not None
    assert normalized["is_short_term"] is True
    assert normalized["price_lkr"] == Decimal("25000")


def test_ad_without_id_is_skipped_and_missing_fields_do_not_raise():
    assert map_lpw_property_ad({}) is None
    assert map_lpw_property_ad({"ad_id": None, "heading_main": "x"}) is None

    payload = map_lpw_property_ad({"ad_id": 99, "heading_main": "Bare listing"})
    normalized = normalize_property_payload(payload)

    assert normalized is not None
    assert normalized["price_lkr"] is None
    assert normalized["land_size_perches"] is None
    assert normalized["bedrooms"] is None
    assert normalized["lat"] is None
    assert normalized["url"] == (
        "https://www.lankapropertyweb.com/sale/property_details-99.html"
    )


def test_invalid_coordinates_are_rejected_not_raised():
    payload = map_lpw_property_ad(
        {"ad_id": 100, "heading_main": "House", "lat": "0", "lon": "0"}
    )
    normalized = normalize_property_payload(payload)

    assert normalized is not None
    assert normalized["lat"] is None
    assert normalized["lng"] is None
