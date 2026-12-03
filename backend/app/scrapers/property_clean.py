"""Normalisation for property listings, ported from PropertyLK's cleaner.

The functions here are the parts of ``scraper/cleaner.py`` in
ardenostudio/sri-lanka-property-price-intelligence-platform that the two
property parsers actually feed: price strings ("Rs. 45 Mn", "Rs 12,500 per
perch"), land sizes ("17.5 perches", "2 acres", "1,816 sqft"), bedroom and
bathroom counts, coordinates, the 443-entry suburb-to-district map, short-term
rental detection and the outlier bands that keep a bad scrape out of market
aggregates.

Everything is pure: no database, no network, no structlog. The database pass
(upsert, duplicate flagging, lifecycle) lives in app.utils.property_upsert.
"""

from __future__ import annotations

import re
from decimal import Decimal, InvalidOperation
from typing import Any, Optional

from app.scrapers.property_locations import DISTRICTS, LOCATION_DISTRICT_MAP

ACRE_IN_PERCHES = Decimal("160")

# Outlier bands — kept identical to the proven PropertyLK thresholds so the
# property vertical flags the same listings the companion platform did.
MIN_SALE_PRICE_LKR = Decimal("500000")
MAX_SALE_PRICE_LKR = Decimal("2000000000")
MIN_RENT_PRICE_LKR = Decimal("5000")
MAX_RENT_PRICE_LKR = Decimal("10000000")
MIN_PRICE_PER_PERCH_LKR = Decimal("10000")
MAX_PRICE_PER_PERCH_LKR = Decimal("50000000")
MAX_LAND_SIZE_PERCHES = Decimal("10000")

_PROPERTY_TYPES = ("house", "apartment", "land", "commercial")
_LISTING_TYPES = ("sale", "rent")

_CURRENCY_NOISE_RE = re.compile(r"(?i)\b(?:rs\.?|lkr|slr)\b")
_QUALIFIER_RE = re.compile(
    r"(?i)\b(?:negotiable|fixed\s+price|ono|per\s+month|per\s+month|monthly|"
    r"per\s+night|per\s+day|per\s+perch|perch|psf|per\s+sq\.?\s*ft)\b"
)
_NUMBER_RE = re.compile(r"\d+(?:\.\d+)?")
_BEDROOMS_RE = re.compile(r"(?i)(\d+)\s*(?:bed(?:room(?:ed)?)?s?|br\b|bhk)")
_SIZE_HINT_RE = re.compile(
    r"(?i)(\d+(?:\.\d+)?)\s*(perches?|acres?|sq\.?\s*ft|sqft|square\s+feet)"
)

_SHORT_TERM_PRICE_SIGNALS = (
    "per night",
    "per day",
    "/night",
    "/day",
    "nightly",
    "daily rate",
)
_SHORT_TERM_TEXT_SIGNALS = _SHORT_TERM_PRICE_SIGNALS + (
    "holiday home",
    "holiday villa",
    "holiday bungalow",
    "holiday cabin",
    "vacation home",
    "vacation villa",
    "vacation rental",
    "short stay",
    "short-stay",
    "short term rental",
    "short-term rental",
    "airbnb",
)

_PROPERTY_TYPE_HINTS = (
    ("apartment", ("apartment", "condo", "flat", "penthouse")),
    ("land", ("land", "plot", "bare land")),
    ("commercial", ("commercial", "office", "shop", "warehouse", "manufactur")),
    ("house", ("house", "villa", "bungalow", "annex", "cottage")),
)


def to_decimal(value: Any) -> Optional[Decimal]:
    """Coerce a number or numeric string to Decimal, ignoring currency noise."""
    if value is None or value == "":
        return None
    if isinstance(value, Decimal):
        return value
    try:
        return Decimal(str(value).replace(",", "").strip())
    except (InvalidOperation, ValueError):
        match = _NUMBER_RE.search(str(value))
        if not match:
            return None
        try:
            return Decimal(match.group(0))
        except InvalidOperation:
            return None


def _positive(value: Optional[Decimal]) -> Optional[Decimal]:
    if value is None or value <= 0:
        return None
    return value


def parse_price(raw_price: Any) -> tuple[Optional[Decimal], Optional[Decimal]]:
    """Parse a Sri Lankan asking price into (total_lkr, price_per_perch_lkr).

    Mirrors the proven parser: "Rs. 45 Mn" and "45 million" scale by 1e6,
    "Rs 12,500 per perch" yields only a per-perch rate (the total is unknown
    until a land size is present — :func:`derive_price_rates` closes that gap).
    """
    if raw_price is None or raw_price == "":
        return None, None

    text = str(raw_price).strip()
    lowered = text.lower()
    if "negotiable" in lowered and not _NUMBER_RE.search(lowered):
        return None, None

    is_per_perch = "per perch" in lowered

    cleaned = _CURRENCY_NOISE_RE.sub(" ", text.replace(",", ""))
    cleaned = _QUALIFIER_RE.sub(" ", cleaned)

    multiplier = Decimal("1")
    if re.search(r"(?i)\bmillion\b", cleaned):
        multiplier = Decimal("1000000")
    elif re.search(r"(?i)\bmn\b", cleaned):
        multiplier = Decimal("1000000")
    elif re.search(r"(?i)\d\s*m\b", cleaned):
        multiplier = Decimal("1000000")
    elif re.search(r"(?i)\d\s*k\b", cleaned):
        multiplier = Decimal("1000")
    cleaned = re.sub(r"(?i)\b(?:million|mn|m|k)\b", " ", cleaned)

    match = _NUMBER_RE.search(cleaned)
    if not match:
        return None, None

    try:
        amount = Decimal(match.group(0)) * multiplier
    except InvalidOperation:
        return None, None

    amount = _positive(amount)
    if amount is None:
        return None, None

    if is_per_perch:
        return None, amount
    return amount, None


def parse_size(raw_size: Any, title: str = "") -> tuple[Optional[Decimal], Optional[Decimal]]:
    """Parse land area and floor area from a size string or the title.

    Returns ``(land_size_perches, floor_area_sqft)``; acres convert at 160
    perches per acre. A string that carries both ("20 perch land, 2,500 sqft
    house") fills both, unlike the original which returned only the first hit.
    """
    text = f"{raw_size or ''} {title or ''}".strip().lower()
    if not text:
        return None, None

    perches: Optional[Decimal] = None
    sqft: Optional[Decimal] = None

    acre_match = re.search(r"([\d,]+\.?\d*)\s*acres?", text)
    if acre_match:
        acres = to_decimal(acre_match.group(1).replace(",", ""))
        if acres:
            perches = acres * ACRE_IN_PERCHES

    if perches is None:
        perch_match = re.search(
            r"([\d,]+\.?\d*)\s*(?:perch(?:es)?|p\b)(?![a-z])", text
        )
        if perch_match:
            perches = to_decimal(perch_match.group(1).replace(",", ""))

    sqft_match = re.search(
        r"([\d,]+\.?\d*)\s*(?:sq\.?\s*ft|sqft|square\s+fee?t)", text
    )
    if sqft_match:
        sqft = to_decimal(sqft_match.group(1).replace(",", ""))

    return _positive(perches), _positive(sqft)


def size_hint_from_text(text: Any) -> Optional[str]:
    """Return the size-bearing fragment of a free-text detail line, if any."""
    if text is None:
        return None
    value = str(text).strip()
    if not value:
        return None
    if _SIZE_HINT_RE.search(value):
        return value
    if re.search(r"(?i)perch|acre|sq\.?\s*ft|sqft", value):
        return value
    return None


def parse_bedrooms(title: str, raw_size: str = "") -> Optional[int]:
    """Extract a bedroom count from the title or size string."""
    text = f"{title or ''} {raw_size or ''}".lower()
    match = _BEDROOMS_RE.search(text)
    if match:
        count = int(match.group(1))
        return count if 1 <= count <= 20 else None
    if "studio" in text:
        return 1
    return None


def parse_count(value: Any) -> Optional[int]:
    """Coerce a structured beds/baths value to a sane small integer."""
    if value is None or value == "":
        return None
    match = _NUMBER_RE.search(str(value))
    if not match:
        return None
    try:
        count = int(float(match.group(0)))
    except (TypeError, ValueError):
        return None
    return count if 1 <= count <= 20 else None


def coords_from_raw(payload: dict | None) -> tuple[Optional[Decimal], Optional[Decimal]]:
    """Source-provided lat/lng, rejecting zero placeholders and impossible values."""
    data = payload if isinstance(payload, dict) else {}
    lat = to_decimal(data.get("lat"))
    lng = to_decimal(data.get("lng"))
    if lng is None:
        lng = to_decimal(data.get("lon"))
    if lat is None or lng is None:
        return None, None
    if not (Decimal("-90") <= lat <= Decimal("90")):
        return None, None
    if not (Decimal("-180") <= lng <= Decimal("180")):
        return None, None
    if abs(lat) < Decimal("0.000001") and abs(lng) < Decimal("0.000001"):
        return None, None
    return lat, lng


def parse_location(
    raw_location: Any,
    title: str = "",
) -> tuple[Optional[str], Optional[str], str]:
    """Resolve (district, city, confidence) from a free-text location.

    Order: the suburb map (longest key first), then a direct district-name
    match, then the trailing comma part. A trailing part that matches no known
    district is still returned as the district with ``medium`` confidence, as
    the proven cleaner did.
    """
    raw = str(raw_location or "").strip()
    text = f"{raw} {title or ''}".lower().strip()
    if not text:
        return None, None, "low"

    parts = [part.strip() for part in raw.split(",")]
    city = parts[0] if parts and parts[0] else None

    for location, district in sorted(
        LOCATION_DISTRICT_MAP.items(), key=lambda item: len(item[0]), reverse=True
    ):
        if location.lower() in text:
            return district, city or location, "high"

    for district in DISTRICTS:
        if re.search(rf"(?<![a-z]){re.escape(district.lower())}(?![a-z])", text):
            return district, city, "high"

    if len(parts) > 1:
        candidate = parts[-1].strip()
        for district in DISTRICTS:
            if district.lower() == candidate.lower():
                return district, city, "medium"
        if candidate:
            return candidate.title(), city, "medium"

    return None, city, "low"


def normalize_property_type(value: Any, default: str = "house") -> str:
    """Map a marketplace category label to house/apartment/land/commercial."""
    text = str(value or "").strip().lower()
    if not text:
        return default
    for property_type, hints in _PROPERTY_TYPE_HINTS:
        if any(hint in text for hint in hints):
            return property_type
    return default


def normalize_listing_type(value: Any, default: str = "sale") -> str:
    text = str(value or "").strip().lower()
    if text in {"rentals", "rental", "rent", "to_rent", "for_rent"}:
        return "rent"
    if text in {"sales", "sale", "land", "to_sale", "for_sale"}:
        return "sale"
    return default


def detect_short_term(raw_price: Any, title: str, description: str = "") -> bool:
    """True when the ad is a nightly/daily let rather than a monthly rental.

    Short-term lets are priced per night, so including them in monthly rent
    medians would drag the whole district's band down by an order of magnitude.
    """
    price_text = str(raw_price or "").lower()
    body_text = f"{title or ''} {description or ''}".lower()
    if any(signal in price_text for signal in _SHORT_TERM_PRICE_SIGNALS):
        return True
    return any(signal in body_text for signal in _SHORT_TERM_TEXT_SIGNALS)


def derive_price_rates(
    price_lkr: Optional[Decimal],
    price_per_perch: Optional[Decimal],
    land_size_perches: Optional[Decimal],
) -> tuple[Optional[Decimal], Optional[Decimal]]:
    """Close the gap between a total price and a per-perch rate."""
    if price_lkr is None and price_per_perch is not None and land_size_perches:
        price_lkr = (price_per_perch * land_size_perches).quantize(Decimal("0.01"))
    elif price_lkr is not None and price_per_perch is None and land_size_perches:
        price_per_perch = (price_lkr / land_size_perches).quantize(Decimal("0.01"))
    return price_lkr, price_per_perch


def outlier_reason(
    *,
    listing_type: str,
    price_lkr: Optional[Decimal],
    price_per_perch: Optional[Decimal],
    land_size_perches: Optional[Decimal],
) -> Optional[str]:
    """Return why a listing looks mispriced, or ``None`` when it is plausible."""
    reasons: list[str] = []
    is_rent = (listing_type or "").lower() == "rent"

    if price_lkr is not None:
        if is_rent:
            if price_lkr < MIN_RENT_PRICE_LKR:
                reasons.append("Rent too low (<5K LKR/month)")
            if price_lkr > MAX_RENT_PRICE_LKR:
                reasons.append("Rent too high (>10M LKR/month)")
        else:
            if price_lkr < MIN_SALE_PRICE_LKR:
                reasons.append("Sale price too low (<500K LKR)")
            if price_lkr > MAX_SALE_PRICE_LKR:
                reasons.append("Price too high (>2B LKR)")

    if price_per_perch is not None:
        if price_per_perch > MAX_PRICE_PER_PERCH_LKR:
            reasons.append("Price per perch too high (>50M)")
        if price_per_perch < MIN_PRICE_PER_PERCH_LKR:
            reasons.append("Price per perch too low (<10K)")

    if land_size_perches is not None and land_size_perches > MAX_LAND_SIZE_PERCHES:
        reasons.append("Size too large (>10000 perches)")

    return "; ".join(reasons) if reasons else None


def normalize_property_payload(payload: dict[str, Any]) -> Optional[dict[str, Any]]:
    """Turn one parser's mapped ad into a PropertyListing-shaped dict.

    Returns ``None`` only when the ad is unusable at all (no source id, no
    title, no URL). Missing prices, sizes, bedrooms or coordinates are normal
    on real inventory and are left as ``None`` rather than raising.
    """
    if not isinstance(payload, dict):
        return None

    source_id = str(payload.get("source_id") or "").strip()
    url = str(payload.get("url") or "").strip()
    title = str(payload.get("title") or "").strip()
    if not source_id or not url or not title:
        return None

    description = payload.get("description")
    raw_json = payload.get("raw_json") if isinstance(payload.get("raw_json"), dict) else {}

    price_lkr, price_per_perch = parse_price(payload.get("raw_price"))

    land_size_perches = to_decimal(payload.get("land_size_perches"))
    floor_area_sqft = to_decimal(payload.get("floor_area_sqft"))
    if land_size_perches is None and floor_area_sqft is None:
        land_size_perches, floor_area_sqft = parse_size(
            payload.get("raw_size"), title
        )

    bedrooms = parse_count(payload.get("bedrooms"))
    if bedrooms is None:
        bedrooms = parse_bedrooms(title, str(payload.get("raw_size") or ""))
    bathrooms = parse_count(payload.get("bathrooms"))

    price_lkr, price_per_perch = derive_price_rates(
        price_lkr, price_per_perch, land_size_perches
    )

    district, city, confidence = parse_location(payload.get("raw_location"), title)
    lat, lng = coords_from_raw(raw_json)
    if lat is not None and lng is not None:
        confidence = "high"

    listing_type = normalize_listing_type(payload.get("listing_type"))
    property_type = normalize_property_type(payload.get("property_type"))

    is_short_term = bool(payload.get("is_short_term")) or detect_short_term(
        payload.get("raw_price"), title, description or ""
    )
    reason = outlier_reason(
        listing_type=listing_type,
        price_lkr=price_lkr,
        price_per_perch=price_per_perch,
        land_size_perches=land_size_perches,
    )

    return {
        "source": str(payload.get("source") or "").strip() or None,
        "source_id": source_id,
        "url": url,
        "title": title,
        "property_type": property_type,
        "listing_type": listing_type,
        "price_lkr": price_lkr,
        "price_per_perch": price_per_perch,
        "land_size_perches": land_size_perches,
        "floor_area_sqft": floor_area_sqft,
        "bedrooms": bedrooms,
        "bathrooms": bathrooms,
        "district": district,
        "city": city,
        "lat": lat,
        "lng": lng,
        "geocode_confidence": confidence,
        "raw_location": payload.get("raw_location"),
        "raw_size": payload.get("raw_size"),
        "raw_price": payload.get("raw_price"),
        "description": description,
        "thumbnail_url": payload.get("thumbnail_url"),
        "images": payload.get("images") or [],
        "is_short_term": is_short_term,
        "is_outlier": reason is not None,
        "outlier_reason": reason,
        "raw_json": raw_json,
    }


__all__ = [
    "coords_from_raw",
    "derive_price_rates",
    "detect_short_term",
    "normalize_listing_type",
    "normalize_property_payload",
    "normalize_property_type",
    "outlier_reason",
    "parse_bedrooms",
    "parse_count",
    "parse_location",
    "parse_price",
    "parse_size",
    "size_hint_from_text",
    "to_decimal",
]
