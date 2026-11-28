"""Enforce the retention periods promised in the Privacy Policy (section 7).

  leads           -> deleted 12 months after created_at
  legal_requests  -> deleted 3 years after created_at (record that we acted)

Dry run by default: prints what WOULD be deleted. Pass --apply to delete.
Reads HOT_DATABASE_URL (Neon) or --url. Small bounded DELETEs; safe to rerun.
Payment records (6 years, accounting law) are intentionally not touched yet.
"""

from __future__ import annotations

import argparse
import os
import sys
from datetime import datetime, timedelta, timezone

from sqlalchemy import create_engine, text
from sqlalchemy.pool import NullPool

RULES = (
    ("leads", "created_at", 365),
    ("legal_requests", "created_at", 3 * 365),
)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--url", default=os.getenv("HOT_DATABASE_URL", ""))
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args(argv)
    if not args.url:
        raise SystemExit("HOT_DATABASE_URL (or --url) is required")
    url = args.url.replace("postgres://", "postgresql://", 1)
    engine = create_engine(url, poolclass=NullPool)
    now = datetime.now(timezone.utc)
    total = 0
    with engine.begin() as conn:
        for table, column, days in RULES:
            cutoff = now - timedelta(days=days)
            try:
                count = conn.execute(
                    text(f'SELECT COUNT(*) FROM "{table}" WHERE "{column}" < :cutoff'), {"cutoff": cutoff}
                ).scalar()
            except Exception as exc:  # noqa: BLE001 - table may not exist yet
                print(f"{table}: skipped ({str(exc).splitlines()[0][:120]})")
                continue
            print(f"{table}: {count} row(s) older than {days} days (before {cutoff.date()})")
            if args.apply and count:
                conn.execute(text(f'DELETE FROM "{table}" WHERE "{column}" < :cutoff'), {"cutoff": cutoff})
                total += int(count)
    print(("deleted " if args.apply else "dry run, would delete ") + str(total if args.apply else "the rows above"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
