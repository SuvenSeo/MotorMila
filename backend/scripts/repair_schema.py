"""Apply schema patches to the configured database and report the result.

Used by .github/workflows/repair-schema.yml so a column that the application
cannot add at startup (a lock timeout, or a Space serving an older build) can
be applied directly by CI, which holds the database credentials.

Usage:
    HOT_DATABASE_URL=postgres://... python -m scripts.repair_schema
"""

from __future__ import annotations

import json
import sys

from sqlalchemy import inspect, text

from db import session as db_session
from db.models import CarListing
from db.schema_patches import apply_schema_patches, patch_failure_report


def main() -> int:
    engine = db_session.hot_engine
    print(f"dialect={engine.dialect.name}")

    apply_schema_patches(engine)

    with engine.connect() as conn:
        present = {c["name"] for c in inspect(conn).get_columns("car_listings")}
        rows = conn.execute(text("SELECT count(*) FROM car_listings")).scalar()

    expected = {column.name for column in CarListing.__table__.columns}
    missing = sorted(expected - present)
    report = {
        "car_listings": int(rows or 0),
        "missing_columns": missing,
        "patch_failures": patch_failure_report(),
    }
    print(json.dumps(report, indent=2))
    return 0 if not missing else 1


if __name__ == "__main__":
    sys.exit(main())
