"""Writes must be refused (not silently lost) while serving the failover dump."""

from __future__ import annotations

import pytest
from starlette.applications import Starlette
from starlette.responses import JSONResponse
from starlette.routing import Route
from starlette.testclient import TestClient

from app.core import failover_guard
from app.core.failover_guard import FailoverWriteGuardMiddleware, is_write_allowed_during_failover


async def _ok(request):
    return JSONResponse({"ok": True})


def _client() -> TestClient:
    app = Starlette(
        routes=[
            Route("/api/v1/alerts", _ok, methods=["GET", "POST"]),
            Route("/api/v1/payhere/notify", _ok, methods=["POST"]),
            Route("/api/v1/auth/login", _ok, methods=["POST"]),
            Route("/api/v1/calculators/landed-cost", _ok, methods=["POST"]),
        ]
    )
    app.add_middleware(FailoverWriteGuardMiddleware)
    return TestClient(app)


@pytest.fixture
def failover_on(monkeypatch):
    monkeypatch.setattr(failover_guard, "_failover_active", lambda: True)
    monkeypatch.setattr(failover_guard, "_dedicated_auth_store", lambda: False)


def test_reads_pass_during_failover(failover_on):
    assert _client().get("/api/v1/alerts").status_code == 200


@pytest.mark.parametrize("path", ["/api/v1/alerts", "/api/v1/payhere/notify"])
def test_writes_refused_during_failover(failover_on, path):
    response = _client().post(path, json={})
    assert response.status_code == 503
    assert response.json()["code"] == "read_only_failover"
    assert response.headers["Retry-After"] == str(failover_guard.RETRY_AFTER_SECONDS)


@pytest.mark.parametrize("path", ["/api/v1/auth/login", "/api/v1/calculators/landed-cost"])
def test_read_only_posts_still_work(failover_on, path):
    assert _client().post(path, json={}).status_code == 200


def test_writes_pass_when_not_failed_over(monkeypatch):
    monkeypatch.setattr(failover_guard, "_failover_active", lambda: False)
    assert _client().post("/api/v1/alerts", json={}).status_code == 200


def test_kill_switch(monkeypatch, failover_on):
    monkeypatch.setenv("FAILOVER_WRITE_GUARD", "false")
    assert _client().post("/api/v1/alerts", json={}).status_code == 200


def test_auth_writes_allowed_only_with_dedicated_store(monkeypatch):
    monkeypatch.setattr(failover_guard, "_dedicated_auth_store", lambda: False)
    assert is_write_allowed_during_failover("POST", "/api/v1/auth/signup") is False
    monkeypatch.setattr(failover_guard, "_dedicated_auth_store", lambda: True)
    assert is_write_allowed_during_failover("POST", "/api/v1/auth/signup") is True


@pytest.mark.parametrize(
    "method,path",
    [
        ("DELETE", "/api/v1/alerts/5"),
        ("PUT", "/api/v1/alerts/5"),
        ("PATCH", "/api/v1/listings/mine/3"),
        ("POST", "/api/v1/billing/play/rtdn"),
        ("POST", "/api/v1/leads"),
        ("POST", "/api/v1/dealer/claim"),
        ("POST", "/api/v1/calculatorsX"),
    ],
)
def test_predicate_blocks_state_changes(monkeypatch, method, path):
    monkeypatch.setattr(failover_guard, "_dedicated_auth_store", lambda: False)
    assert is_write_allowed_during_failover(method, path) is False
