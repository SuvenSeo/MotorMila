"""Run one property source end to end: scrape, quality check, lifecycle sweep.

The property vertical is not wired into ``run_sync`` yet, so this module is
the single entry point a scheduler will call per source. It reuses the vehicle
pipeline's guard rails rather than reimplementing them:

* ``create_scrape_checkpoint`` / ``validate_post_scrape`` — same
  mass-deactivation and price-anomaly thresholds, pointed at
  ``PropertyListing``.
* ``trip_if_needed`` — a property source that trips the breaker is never swept.
* ``mark_inactive_listings`` — the one lifecycle implementation, now taking
  the table to sweep.
"""

from __future__ import annotations

import structlog
from sqlalchemy.orm import Session

from app.utils.listing_lifecycle import mark_inactive_listings
from app.utils.scrape_checkpoint import create_scrape_checkpoint, validate_post_scrape
from app.utils.scrape_circuit_breaker import CIRCUIT_OPEN_SOURCES, trip_if_needed
from db.models import PropertyListing

log = structlog.get_logger()


async def run_property_source(
    scraper_cls,
    db: Session,
    *,
    max_pages: int = 5,
    run_lifecycle: bool = True,
) -> dict:
    """Scrape one property source and sweep listings that stopped appearing."""
    source = scraper_cls.SOURCE
    checkpoint = create_scrape_checkpoint(db, source, model=PropertyListing)

    found, new = await scraper_cls(db).scrape(max_pages=max_pages)

    warnings = validate_post_scrape(db, source, checkpoint, model=PropertyListing)
    for warning in warnings:
        log.warning("property_scrape_quality_warning", source=source, detail=warning)
    trip_if_needed(source, warnings)

    lifecycle: dict = {}
    if run_lifecycle:
        if source in CIRCUIT_OPEN_SOURCES:
            log.warning(
                "property_lifecycle_circuit_guard",
                source=source,
                reason="circuit_open_after_scrape_anomaly",
            )
        else:
            lifecycle = mark_inactive_listings(db, model=PropertyListing)

    result = {
        "source": source,
        "found": int(found or 0),
        "new": int(new or 0),
        "warnings": warnings,
        "deactivated": lifecycle.get("deactivated_total", 0),
    }
    log.info("property_source_run_complete", **result)
    return result


__all__ = ["run_property_source"]
