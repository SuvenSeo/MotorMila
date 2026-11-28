"""Refuse writes while the API is serving from the SQLite failover dump.

During a Neon outage ``db.sqlite_failover`` rebinds every session onto a
downloaded, public SQLite copy of the catalog. Anything written there
(alerts, leads, PayHere/Play grants, dealer claims, listings, feedback...)
is silently thrown away when the API fails back to Neon or the Space
restarts. Before this guard only account writes were blocked (auth.py
``_ensure_account_writes_allowed``); every other write was accepted and lost.

This middleware answers ``503 + Retry-After`` for every state-changing
request while failover is active, so clients (and PayHere/Google, which
retry webhooks on 5xx) try again once Neon is back. A short allowlist keeps
genuinely read-only POST endpoints working: sign-in/out, price estimates,
calculators and chat.

Kill switch: ``FAILOVER_WRITE_GUARD=false``.
"""

from __future__ import annotations

import os

import structlog
from starlette.responses import JSONResponse

logger = structlog.get_logger()

SAFE_METHODS = frozenset({"GET", "HEAD", "OPTIONS"})

# POST endpoints that do not persist anything we would lose on failback.
READ_ONLY_POST_PATHS = frozenset(
    {
        "/api/v1/auth/login",
        "/api/v1/auth/logout",
        "/api/v1/listings/custom-estimate",
        "/api/v1/chat",
        "/api/v1/dealer/benchmark-urls",
    }
)
READ_ONLY_POST_PREFIXES = ("/api/v1/calculators/",)

# Only safe when accounts live in a dedicated store (AUTH_DATABASE_URL) that
# the catalog failover does not rebind.
AUTH_PREFIX = "/api/v1/auth/"

RETRY_AFTER_SECONDS = 300


def guard_enabled() -> bool:
    raw = os.getenv("FAILOVER_WRITE_GUARD", "true").strip().lower()
    return raw not in {"0", "false", "no", "off"}


def _failover_active() -> bool:
    try:
        from db import sqlite_failover

        return bool(sqlite_failover.failover_active())
    except Exception:  # noqa: BLE001 - never take the API down over the guard
        return False


def _dedicated_auth_store() -> bool:
    try:
        from db import session as db_session

        return bool(db_session.has_dedicated_auth_store())
    except Exception:  # noqa: BLE001
        return False


def is_write_allowed_during_failover(method: str, path: str) -> bool:
    """True when *method* + *path* is safe to serve from the failover dump."""
    method = (method or "").upper()
    if method in SAFE_METHODS:
        return True
    normalized = "/" + (path or "").strip("/")
    if method == "POST":
        if normalized in READ_ONLY_POST_PATHS:
            return True
        if any(normalized.startswith(prefix.rstrip("/") + "/") for prefix in READ_ONLY_POST_PREFIXES):
            return True
    if normalized.startswith(AUTH_PREFIX) and _dedicated_auth_store():
        return True
    return False


def read_only_response() -> JSONResponse:
    return JSONResponse(
        status_code=503,
        content={
            "detail": (
                "MotorMila is temporarily read-only while the main database recovers. "
                "Nothing was saved. Please try again in a few minutes."
            ),
            "code": "read_only_failover",
            "retry_after": RETRY_AFTER_SECONDS,
        },
        headers={"Retry-After": str(RETRY_AFTER_SECONDS), "Cache-Control": "no-store"},
    )


class FailoverWriteGuardMiddleware:
    """Pure ASGI middleware (no BaseHTTPMiddleware body buffering)."""

    def __init__(self, app) -> None:
        self.app = app

    async def __call__(self, scope, receive, send) -> None:
        if scope.get("type") == "http" and guard_enabled() and _failover_active():
            method = scope.get("method", "GET")
            path = scope.get("path", "/")
            if not is_write_allowed_during_failover(method, path):
                logger.warning("failover_write_refused", method=method, path=path)
                await read_only_response()(scope, receive, send)
                return
        await self.app(scope, receive, send)
