"""Persistence for property listings: upsert, price-change stamping, duplicates.

Mirrors ``app.utils.listing_upsert`` for cars, with two property-specific rules:

* A re-scrape never rewrites ``first_seen_at`` (the public "newest" grid must
  keep showing genuinely new inventory) and never lets a thinner scrape wipe a
  gallery or description that the row already has.
* A row that reappears at its source flips ``is_active`` back to True, and a
  price change bumps ``content_updated_at`` so the sitemap's ``lastmod`` moves.

Duplicate flagging is the ported two-pass heuristic: an exact location match
within the source, then the same price + district + property type across a
different marketplace (the same house listed on ikman and LankaPropertyWeb).
"""

from __future__ import annotations

from datetime import datetime, timedelta

import structlog
from sqlalchemy.orm import Session

from app.scrapers.property_clean import to_decimal
from app.utils.time import utc_now
from db.models import PropertyListing

log = structlog.get_logger()

DUPLICATE_WINDOW_DAYS = 7

_IMMUTABLE_KEYS = frozenset({"id", "source", "source_id", "first_seen_at"})
_SKIP_EMPTY_KEYS = frozenset({"images", "description", "thumbnail_url", "raw_location"})
_WRITABLE_KEYS = frozenset(
    column.name
    for column in PropertyListing.__table__.columns
    if column.name not in _IMMUTABLE_KEYS
)


def _payload_rows(payload: dict) -> dict:
    """Keep only real columns; size_hint/geocode helpers and raw_* extras are dropped."""
    return {
        key: value
        for key, value in payload.items()
        if key in _WRITABLE_KEYS and not key.startswith("_")
    }


def _find_duplicate(
    db: Session,
    *,
    price_lkr,
    raw_location: str | None,
    district: str | None,
    property_type: str | None,
    source: str,
    source_id: str,
    cutoff: datetime,
) -> PropertyListing | None:
    if price_lkr is None:
        return None

    base = db.query(PropertyListing).filter(
        PropertyListing.price_lkr == price_lkr,
        PropertyListing.source_id != source_id,
        PropertyListing.last_seen_at >= cutoff,
    )

    if raw_location:
        match = base.filter(PropertyListing.raw_location == raw_location).first()
        if match is not None:
            return match

    if district and property_type:
        return (
            base.filter(
                PropertyListing.district == district,
                PropertyListing.property_type == property_type,
                PropertyListing.source != source,
            ).first()
        )
    return None


def upsert_property_listing(
    db: Session,
    source: str,
    payload: dict,
    *,
    now: datetime | None = None,
) -> bool:
    """Insert or update one property listing keyed on (source, source_id).

    Returns True when the row is new. A missing price is allowed — some ads
    genuinely omit it — but a row without a source id or title is skipped by
    :func:`app.scrapers.property_clean.normalize_property_payload` upstream.
    """
    rows = _payload_rows(payload)
    source_id = str(payload.get("source_id") or "").strip()
    if not source_id:
        return False

    current = now or utc_now()

    existing = (
        db.query(PropertyListing)
        .filter(
            PropertyListing.source == source,
            PropertyListing.source_id == source_id,
        )
        .first()
    )

    if existing is not None:
        old_price = to_decimal(existing.price_lkr)
        was_active = bool(existing.is_active)
        for key, value in rows.items():
            if key in _SKIP_EMPTY_KEYS and not value:
                continue
            setattr(existing, key, value)
        existing.last_seen_at = current
        existing.is_active = True

        new_price = to_decimal(rows.get("price_lkr"))
        price_changed = new_price is not None and new_price != old_price
        if price_changed or not was_active:
            existing.content_updated_at = current
        return False

    listing = PropertyListing(**rows)
    listing.source = source
    listing.source_id = source_id
    listing.scraped_at = listing.scraped_at or current
    listing.first_seen_at = current
    listing.last_seen_at = current
    listing.is_active = True
    listing.content_updated_at = current

    duplicate = _find_duplicate(
        db,
        price_lkr=listing.price_lkr,
        raw_location=listing.raw_location,
        district=listing.district,
        property_type=listing.property_type,
        source=source,
        source_id=source_id,
        cutoff=current - timedelta(days=DUPLICATE_WINDOW_DAYS),
    )
    if duplicate is not None:
        listing.is_duplicate = True
        listing.duplicate_of = duplicate.id
        log.info(
            "property_duplicate_flagged",
            source=source,
            source_id=source_id,
            duplicate_of=duplicate.id,
        )

    db.add(listing)
    return True


def upsert_property_listings_batch(
    db: Session,
    source: str,
    payloads: list[dict],
    *,
    log_tag: str = "property_batch",
    now: datetime | None = None,
) -> int:
    """Upsert a page of listings with one commit, one savepoint per row.

    A single malformed row rolls back only itself; the rest of the page still
    lands, which matters because the property feeds mix land, house, apartment
    and commercial shapes in the same result set.
    """
    current = now or utc_now()
    inserted = 0
    for payload in payloads:
        try:
            with db.begin_nested():
                if upsert_property_listing(db, source, payload, now=current):
                    inserted += 1
        except Exception:
            log.warning(
                f"{log_tag}_row_skipped",
                source=source,
                source_id=str(payload.get("source_id") or "")[:200],
            )
    db.commit()
    return inserted


__all__ = [
    "DUPLICATE_WINDOW_DAYS",
    "upsert_property_listing",
    "upsert_property_listings_batch",
]


def buffered_upsert_property_listing(
    scraper, payload: dict, *, batch_size: int = 40
) -> bool:
    """Buffer a payload on the scraper, flushing to the DB when full.

    Same batching contract as ``app.utils.listing_upsert``: one commit per
    ``batch_size`` rows instead of one per row, with the caller flushing the
    tail via :func:`flush_property_upsert_buffer`.
    """
    buffer = getattr(scraper, "_upsert_buffer", None)
    if buffer is None:
        buffer = scraper._upsert_buffer = []
    if len(buffer) >= batch_size:
        flush_property_upsert_buffer(scraper)
        buffer = scraper._upsert_buffer
    buffer.append(payload)
    return True


def flush_property_upsert_buffer(scraper) -> None:
    pending = getattr(scraper, "_upsert_buffer", None)
    if not pending:
        return
    upsert_property_listings_batch(
        scraper.db,
        scraper.SOURCE,
        pending,
        log_tag=f"{scraper.SOURCE}_property_batch",
    )
    scraper._upsert_buffer = []
