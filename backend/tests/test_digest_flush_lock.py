"""The digest/price-drop jobs must run in at most one process at a time."""

from __future__ import annotations

from types import SimpleNamespace

from app.services import digest_flush_scheduler as sched
from db import session as db_session
from db import sqlite_failover


class _FakeConn:
    def __init__(self, acquired: bool, calls: list):
        self._acquired = acquired
        self._calls = calls

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return False

    def begin(self):
        conn = self

        class _Tx:
            def __enter__(self_inner):
                conn._calls.append("begin")
                return self_inner

            def __exit__(self_inner, *exc):
                conn._calls.append("end")
                return False

        return _Tx()

    def execute(self, statement, params=None):
        self._calls.append(("execute", str(statement), dict(params or {})))
        return SimpleNamespace(scalar=lambda: self._acquired)


def _fake_pg_engine(acquired: bool, calls: list):
    return SimpleNamespace(
        dialect=SimpleNamespace(name="postgresql"),
        connect=lambda: _FakeConn(acquired, calls),
    )


def test_lock_acquired_on_postgres(monkeypatch):
    calls: list = []
    monkeypatch.setattr(sqlite_failover, "failover_active", lambda: False)
    monkeypatch.setattr(db_session, "hot_engine", _fake_pg_engine(True, calls))
    with sched.cluster_job_lock(sched.DIGEST_FLUSH_LOCK_KEY) as acquired:
        assert acquired is True
        assert calls[-1][0] == "execute"
        assert "pg_try_advisory_xact_lock" in calls[-1][1]
        assert calls[-1][2] == {"key": sched.DIGEST_FLUSH_LOCK_KEY}
    # Transaction closed after the body -> lock released.
    assert calls[-1] == "end"


def test_second_process_skips_when_lock_held(monkeypatch):
    monkeypatch.setattr(sqlite_failover, "failover_active", lambda: False)
    monkeypatch.setattr(db_session, "hot_engine", _fake_pg_engine(False, []))
    with sched.cluster_job_lock(sched.DIGEST_FLUSH_LOCK_KEY) as acquired:
        assert acquired is False


def test_jobs_skip_during_sqlite_failover(monkeypatch):
    monkeypatch.setattr(sqlite_failover, "failover_active", lambda: True)
    monkeypatch.setattr(
        db_session,
        "hot_engine",
        SimpleNamespace(
            dialect=SimpleNamespace(name="postgresql"),
            connect=lambda: (_ for _ in ()).throw(AssertionError("must not touch the DB")),
        ),
    )
    with sched.cluster_job_lock(sched.PRICE_DROP_PUSH_LOCK_KEY) as acquired:
        assert acquired is False


def test_sqlite_primary_runs_without_lock(monkeypatch):
    monkeypatch.setattr(sqlite_failover, "failover_active", lambda: False)
    monkeypatch.setattr(db_session, "hot_engine", SimpleNamespace(dialect=SimpleNamespace(name="sqlite")))
    with sched.cluster_job_lock(sched.DIGEST_FLUSH_LOCK_KEY) as acquired:
        assert acquired is True
