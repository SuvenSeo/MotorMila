"""Strip personal data from a SQLite catalog file before it is published.

The merged catalog DB is PUBLIC: manus-to-live.yml uploads it to the public
R2 bucket (failover source) and to the `merged-db` GitHub release, and
neon-export dumps are public release assets too. It must carry vehicle facts
only. Before this script the workflow wiped 10 user tables inline but missed
several (leads, legal_requests, payments, device tokens, audit log) and never
touched car_listings, whose user-submitted ads carry the seller's
contact_name, contact_phone and owner_user_id (= account email).

What it does (idempotent):
  * DELETE every row of each PII table that exists,
  * NULL the personal columns on car_listings,
  * with PRAGMA secure_delete=ON so freed pages are zeroed (deleted rows are
    not recoverable from the published file),
  * then VERIFY and exit non-zero if anything personal is left.

Usage: python backend/scripts/ops/scrub_public_dump.py backend/motormila.db
"""

from __future__ import annotations

import sqlite3
import sys
from pathlib import Path

PII_TABLES = (
    "platform_users",
    "user_invites",
    "market_alerts",
    "market_alert_matches",
    "user_notifications",
    "user_feedback",
    "analytics_events",
    "dealer_profiles",
    "push_subscriptions",
    "device_push_tokens",
    "notification_delivery_log",
    "leads",
    "legal_requests",
    "payhere_payments",
    "payhere_notifications",
    "billing_webhook_events",
    "admin_audit_log",
)

# car_listings columns that can hold a person's details (user-submitted ads).
LISTING_PII_COLUMNS = ("contact_name", "contact_phone", "owner_user_id")


def _tables(con: sqlite3.Connection) -> set[str]:
    return {row[0] for row in con.execute("SELECT name FROM sqlite_master WHERE type='table'")}


def _columns(con: sqlite3.Connection, table: str) -> set[str]:
    return {row[1] for row in con.execute(f'PRAGMA table_info("{table}")')}


def scrub(path: Path) -> dict:
    con = sqlite3.connect(path)
    try:
        con.execute("PRAGMA secure_delete=ON")
        present = _tables(con)
        report: dict = {"tables_wiped": {}, "listing_rows_scrubbed": 0}
        for table in PII_TABLES:
            if table in present:
                report["tables_wiped"][table] = con.execute(f'DELETE FROM "{table}"').rowcount
        if "car_listings" in present:
            cols = [c for c in LISTING_PII_COLUMNS if c in _columns(con, "car_listings")]
            if cols:
                sets = ", ".join(f'"{c}" = NULL' for c in cols)
                where = " OR ".join(f'"{c}" IS NOT NULL' for c in cols)
                report["listing_rows_scrubbed"] = con.execute(
                    f"UPDATE car_listings SET {sets} WHERE {where}"
                ).rowcount
        con.commit()
        verify(con)
        return report
    finally:
        con.close()


def verify(con: sqlite3.Connection) -> None:
    present = _tables(con)
    leftovers = []
    for table in PII_TABLES:
        if table in present:
            n = con.execute(f'SELECT COUNT(*) FROM "{table}"').fetchone()[0]
            if n:
                leftovers.append(f"{table}: {n} rows")
    if "car_listings" in present:
        for col in LISTING_PII_COLUMNS:
            if col in _columns(con, "car_listings"):
                n = con.execute(f'SELECT COUNT(*) FROM car_listings WHERE "{col}" IS NOT NULL').fetchone()[0]
                if n:
                    leftovers.append(f"car_listings.{col}: {n} rows")
    if leftovers:
        raise SystemExit("personal data still present after scrub: " + "; ".join(leftovers))


def main(argv: list[str]) -> int:
    if len(argv) != 2:
        print(__doc__)
        return 2
    path = Path(argv[1])
    if not path.is_file():
        raise SystemExit(f"no such SQLite file: {path}")
    report = scrub(path)
    print(f"scrubbed {path}: {report}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
