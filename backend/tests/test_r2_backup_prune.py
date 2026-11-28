from datetime import date, timedelta
import importlib.util
from pathlib import Path

_spec = importlib.util.spec_from_file_location(
    "r2_backup", Path(__file__).resolve().parents[1] / "scripts" / "ops" / "r2_backup.py"
)
r2_backup = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(r2_backup)


def test_keeps_recent_dailies_and_monthly_firsts():
    today = date(2026, 11, 22)
    days = [today - timedelta(days=i) for i in range(0, 120)]
    doomed = set(r2_backup.select_for_deletion(days, today, keep_daily=30, keep_monthly=12))
    kept = set(days) - doomed
    # newest 30 days kept
    assert all(today - timedelta(days=i) in kept for i in range(30))
    # first backup of each month kept
    for first in (date(2026, 7, 26), date(2026, 8, 1), date(2026, 9, 1), date(2026, 10, 1)):
        assert first in kept
    # an ordinary old day goes
    assert date(2026, 9, 15) in doomed


def test_never_deletes_when_few_backups():
    today = date(2026, 11, 22)
    days = [today - timedelta(days=i) for i in range(5)]
    assert r2_backup.select_for_deletion(days, today, keep_daily=30, keep_monthly=12) == []
