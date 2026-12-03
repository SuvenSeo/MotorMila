"""Parser tests for the ikman property source, against the live API shapes."""

import json
import sys
from decimal import Decimal
from pathlib import Path

import pytest

sys.path.append(str(Path(__file__).resolve().parents[1]))

from app.scrapers.property_clean import normalize_property_payload
from app.scrapers.property_ikman import (
    CATEGORY_LISTING_TYPE,
    CATEGORY_PROPERTY_TYPE,
    PROPERTY_CATEGORY_IDS,
    map_ikman_property_ad,
    map_ikman_property_detail,
)

FIXTURES = Path(__file__).parent / "fixtures" / "scraper_payloads"


def _serp_results() -> list[dict]:
    payload = json.loads((FIXTURES / "ikman_property_serp.json").read_text())
    return payload["serp"]["results"]


def _detail_payload() -> dict:
    return json.loads((FIXTURES / "ikman_property_detail.json").read_text())


def test_category_map_covers_every_requested_category():
    assert PROPERTY_CATEGORY_IDS == (415, 942, 937, 416, 938, 939, 940, 413, 943)
    for category_id in PROPERTY_CATEGORY_IDS:
        assert category_id in CATEGORY_PROPERTY_TYPE
        assert CATEGORY_LISTING_TYPE[category_id] in {"sale", "rent"}
    # Short-term (936) is intentionally absent: nightly lets never enter medians.
    assert 936 not in PROPERTY_CATEGORY_IDS
    assert CATEGORY_LISTING_TYPE[942] == "sale" and CATEGORY_LISTING_TYPE[943] == "rent"


def test_house_ad_maps_beds_baths_and_both_sizes():
    payload = map_ikman_property_ad(_serp_results()[0])
    normalized = normalize_property_payload(payload)

    assert normalized is not None
    assert normalized["source"] == "ikman_property"
    assert normalized["source_id"] == "6b0eddbd746b99f092e8209b"
    assert normalized["url"].startswith("https://ikman.lk/en/ad/")
    assert normalized["title"] == "3 STOREY LUXURY HOUSE FOR SALE IN NEGOMBO"
    assert normalized["property_type"] == "house"
    assert normalized["listing_type"] == "sale"
    assert normalized["price_lkr"] == Decimal("84000000")
    assert normalized["land_size_perches"] == Decimal("15.0")
    assert normalized["floor_area_sqft"] == Decimal("4520.0")
    assert normalized["bedrooms"] == 4
    assert normalized["bathrooms"] == 4
    assert normalized["district"] == "Gampaha"
    assert normalized["city"] == "Negombo"
    assert normalized["is_short_term"] is False
    assert normalized["is_outlier"] is False
    assert normalized["thumbnail_url"].endswith("/640/480/fitted.jpg")
    assert len(normalized["images"]) == 2


def test_land_ad_derives_total_from_per_perch_price():
    payload = map_ikman_property_ad(_serp_results()[1])
    normalized = normalize_property_payload(payload)

    assert normalized is not None
    assert normalized["property_type"] == "land"
    assert normalized["land_size_perches"] == Decimal("6.3")
    assert normalized["price_per_perch"] == Decimal("900000")
    assert normalized["price_lkr"] == Decimal("5670000.00")
    assert normalized["district"] == "Colombo"
    assert normalized["city"] == "Homagama"


def test_short_term_ad_is_flagged_not_dropped_by_the_mapper():
    payload = map_ikman_property_ad(_serp_results()[2])
    normalized = normalize_property_payload(payload)

    assert normalized is not None
    assert normalized["is_short_term"] is True
    assert normalized["listing_type"] == "rent"


def test_serp_ad_without_id_or_title_is_skipped_without_raising():
    assert map_ikman_property_ad({}) is None
    assert map_ikman_property_ad({"id": "6b0eddbd746b99f092e8209b"}) is None
    assert map_ikman_property_ad({"id": "x", "title": "Too short an id"}) is None


def test_serp_ad_tolerates_missing_money_and_location():
    payload = map_ikman_property_ad(
        {
            "id": "6b0eddbd746b99f092e8209a",
            "title": "House with no price",
            "url": "https://ikman.lk/en/ad/no-price",
            "category": {"id": 415},
        }
    )
    normalized = normalize_property_payload(payload)

    assert normalized is not None
    assert normalized["price_lkr"] is None
    assert normalized["raw_location"] is None
    assert normalized["district"] is None


def test_contact_details_are_stripped_from_raw_json():
    payload = map_ikman_property_ad(_serp_results()[0])

    contact = payload["raw_json"].get("contact_card") or {}
    assert "phone_numbers" not in contact
    assert "email" not in contact
    assert contact.get("account_type") == "private"


def test_detail_payload_enriches_size_and_description():
    enriched = map_ikman_property_detail(_detail_payload())

    assert enriched["source_id"] == "6b0eddbd746b99f092e8209b"
    assert enriched["land_size_perches"] == Decimal("15.0")
    assert enriched["floor_area_sqft"] == Decimal("4520.0")
    assert enriched["bedrooms"] == 4
    assert enriched["bathrooms"] == 4
    assert "lagoon" in (enriched["description"] or "")
    assert enriched["images"]


def test_detail_payload_missing_properties_does_not_raise():
    enriched = map_ikman_property_detail({"ad": {"id": "abc", "title": "bare"}})

    assert enriched["land_size_perches"] is None
    assert enriched["bedrooms"] is None
    assert enriched["images"] == []
