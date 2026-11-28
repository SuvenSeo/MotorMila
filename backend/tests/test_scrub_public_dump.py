import importlib.util
import sqlite3
from pathlib import Path

import pytest

_spec = importlib.util.spec_from_file_location(
    "scrub_public_dump", Path(__file__).resolve().parents[1] / "scripts" / "ops" / "scrub_public_dump.py"
)
scrub_public_dump = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(scrub_public_dump)


def _db(tmp_path: Path) -> Path:
    path = tmp_path / "public.db"
    con = sqlite3.connect(path)
    con.execute("CREATE TABLE car_listings (id INTEGER, title TEXT, contact_name TEXT, contact_phone TEXT, owner_user_id TEXT)")
    con.execute("INSERT INTO car_listings VALUES (1, 'Aqua 2014', 'Nimal', '0771234567', 'nimal@example.com')")
    con.execute("INSERT INTO car_listings VALUES (2, 'Vitz 2016', NULL, NULL, NULL)")
    con.execute("CREATE TABLE leads (id INTEGER, phone TEXT)")
    con.execute("INSERT INTO leads VALUES (1, '0770000000')")
    con.execute("CREATE TABLE platform_users (id INTEGER, email TEXT)")
    con.execute("INSERT INTO platform_users VALUES (1, 'a@example.com')")
    con.commit()
    con.close()
    return path


def test_scrub_removes_people_but_keeps_vehicle_facts(tmp_path):
    path = _db(tmp_path)
    report = scrub_public_dump.scrub(path)
    con = sqlite3.connect(path)
    assert con.execute("SELECT COUNT(*) FROM leads").fetchone()[0] == 0
    assert con.execute("SELECT COUNT(*) FROM platform_users").fetchone()[0] == 0
    assert con.execute("SELECT title, contact_name, contact_phone, owner_user_id FROM car_listings WHERE id=1").fetchone() == (
        "Aqua 2014", None, None, None,
    )
    assert con.execute("SELECT COUNT(*) FROM car_listings").fetchone()[0] == 2
    assert report["listing_rows_scrubbed"] == 1


def test_scrub_is_idempotent_and_tolerates_missing_tables(tmp_path):
    path = tmp_path / "old.db"
    con = sqlite3.connect(path)
    con.execute("CREATE TABLE car_listings (id INTEGER, title TEXT)")
    con.commit()
    con.close()
    scrub_public_dump.scrub(path)
    scrub_public_dump.scrub(path)


def test_verify_fails_loudly(tmp_path):
    path = _db(tmp_path)
    con = sqlite3.connect(path)
    with pytest.raises(SystemExit):
        scrub_public_dump.verify(con)
