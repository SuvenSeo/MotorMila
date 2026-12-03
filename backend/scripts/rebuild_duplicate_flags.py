"""Rebuild cross-source duplicate flags with the corrected matching rule.

The old rule treated a missing mileage as "any mileage is acceptable", so every
mileage-less car of one make/model/year inside a 3% price band matched every
other one across sources. About half the catalog was flagged duplicate, and
`live_listing_filter` excludes duplicates from every live view, which is how the
visible listings fell from 226,215 to 130,598.

Correcting the rule stops new over-flagging but leaves the existing flags in
place. This script clears them for the requested sources and re-runs the pass.

Dry run by default; pass --apply to write. Always prints before/after so the
change is visible rather than inferred.

Usage:
    HOT_DATABASE_URL=postgres://... python -m scripts.rebuild_duplicate_flags
    HOT_DATABASE_URL=... python -m scripts.rebuild_duplicate_flags --apply
    HOT_DATABASE_URL=... python -m scripts.rebuild_duplicate_flags --apply --source riyasewana
"""

from __future__ import annotations

import argparse
import json
import sys

import time

from sqlalchemy import func, or_, update
from sqlalchemy.exc import OperationalError

from app.utils.deduplication import mark_duplicates_batch
from db import session as db_session
from db.models import CarListing, live_listing_filter


def _counts(db) -> dict:
    total = db.query(func.count(CarListing.id)).scalar() or 0
    live = db.query(func.count(CarListing.id)).filter(live_listing_filter()).scalar() or 0
    duplicates = (
        db.query(func.count(CarListing.id))
        .filter(CarListing.is_duplicate == True)  # noqa: E712
        .scalar()
        or 0
    )
    return {"rows": int(total), "live": int(live), "duplicates": int(duplicates)}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--apply",
        action="store_true",
        help="Write the change. Without it the script only reports what it would do.",
    )
    parser.add_argument(
        "--source",
        action="append",
        default=[],
        help="Limit the reset to these sources. Repeatable. Default: every source.",
    )
    parser.add_argument("--batch-size", type=int, default=1000)
    args = parser.parse_args()

    # Ensure the table exists and the patched columns are present, so this runs
    # against a fresh database as well as an old one.
    db_session.init_db()

    db = db_session.SessionLocal()
    try:
        before = _counts(db)
        print(json.dumps({"before": before}, indent=2))

        filters = [CarListing.is_duplicate == True]  # noqa: E712
        if args.source:
            filters.append(
                or_(*[func.lower(CarListing.source) == s.strip().lower() for s in args.source])
            )
        flagged = db.query(func.count(CarListing.id)).filter(*filters).scalar() or 0

        if not args.apply:
            print(
                json.dumps(
                    {
                        "dry_run": True,
                        "would_reset": int(flagged),
                        "note": "Re-run with --apply to reset and re-run the pass.",
                    },
                    indent=2,
                )
            )
            return 0

        # Both halves are idempotent: clearing a flag twice is a no-op, and the
        # pass only considers unflagged rows. So a dropped connection midway is
        # retried rather than left half-done — the first production run died on
        # "SSL connection has been closed unexpectedly" after clearing 136,046
        # flags and before re-flagging anything.
        def _attempt() -> tuple[int, int]:
            return _reset_and_pass(db, filters, args.batch_size)

        attempts = 0
        while True:
            try:
                reset_total, marked = _attempt()
                break
            except OperationalError as exc:
                attempts += 1
                if attempts >= 3:
                    print(json.dumps({"failed": str(exc).splitlines()[0][:200]}))
                    raise
                print(json.dumps({"retry": attempts, "reason": str(exc).splitlines()[0][:160]}))
                db.rollback()
                time.sleep(5 * attempts)

        after = _counts(db)
        print(
            json.dumps(
                {
                    "reset": reset_total,
                    "marked": int(marked),
                    "after": after,
                    "recovered_live": after["live"] - before["live"],
                },
                indent=2,
            )
        )
        return 0
    finally:
        db.close()


def _reset_and_pass(db, filters, batch_size: int) -> tuple[int, int]:
    """Clear the requested flags in bounded transactions, then re-run the pass."""
    reset_total = 0
    while True:
        ids = [
            row[0]
            for row in db.query(CarListing.id).filter(*filters).limit(batch_size).all()
        ]
        if not ids:
            break
        db.execute(
            update(CarListing)
            .where(CarListing.id.in_(ids))
            .values(is_duplicate=False, duplicate_of=None),
            execution_options={"synchronize_session": False},
        )
        db.commit()
        reset_total += len(ids)
        print(json.dumps({"reset": reset_total}))

    marked = mark_duplicates_batch(db, batch_size=batch_size)
    return reset_total, marked
if __name__ == "__main__":
    sys.exit(main())
