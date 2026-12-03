"""Route-level guard for /api/v1/stats/district-prices.

The unit tests for `merge_district_price_rows` passed while the endpoint itself
was broken: the helper was inserted between the decorator and the function it
was meant to sit above, so the route was bound to the helper and the endpoint
answered 422 asking for a `results` query parameter. Calling a function directly
cannot catch that, so this test goes through the router.
"""

from __future__ import annotations

import sys
from datetime import datetime, timezone
from pathlib import Path

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker
from sqlalchemy.pool import StaticPool

sys.path.append(str(Path(__file__).resolve().parents[1]))

from app.main import app
from db.models import Base, CarListing
from db.session import get_db


def _listing(source_id: str, *, district: str, price: int) -> CarListing:
    now = datetime.now(timezone.utc)
    return CarListing(
        source="ikman",
        source_id=source_id,
        scraped_at=now,
        first_seen_at=now,
        last_seen_at=now,
        make="Toyota",
        model="Aqua",
        year=2018,
        price_lkr=price,
        district=district,
        title=source_id,
        url=f"https://example.com/{source_id}",
        is_outlier=False,
        is_duplicate=False,
        is_active=True,
        user_listing_status="scraped",
    )


@pytest.fixture()
def client(monkeypatch):
    monkeypatch.setattr("app.main.SKIP_DB_INIT", True)
    engine = create_engine(
        "sqlite://",
        connect_args={"check_same_thread": False},
        poolclass=StaticPool,
    )
    Base.metadata.create_all(bind=engine)
    TestingSession = sessionmaker(bind=engine)

    db = TestingSession()
    db.add(_listing("c1", district="Colombo", price=7_000_000))
    db.add(_listing("c2", district="Colombo", price=7_500_000))
    db.add(_listing("n1", district="Nuwara Eliya", price=2_100_000))
    db.add(_listing("n2", district="Nuwara-Eliya", price=1_600_000))
    db.add(_listing("g1", district="Gampaha", price=2_600_000))
    db.commit()
    db.close()

    def _override():
        session = TestingSession()
        try:
            yield session
        finally:
            session.close()

    app.dependency_overrides[get_db] = _override
    try:
        yield TestClient(app)
    finally:
        app.dependency_overrides.pop(get_db, None)


def test_district_prices_route_answers_and_is_bound_to_the_endpoint(client):
    response = client.get("/api/v1/stats/district-prices")

    # A 422 here means the route is bound to the wrong function, which is the
    # exact regression this test exists for.
    assert response.status_code == 200, response.text
    assert "points" in response.json()


def test_district_prices_route_returns_one_row_per_district(client):
    payload = client.get("/api/v1/stats/district-prices").json()
    points = payload["points"]

    districts = [point["district"] for point in points]
    assert len(districts) == len(set(districts)), f"duplicate districts: {districts}"

    nuwara = next(point for point in points if point["district"] == "Nuwara Eliya")
    assert nuwara["count"] == 2

    colombo = next(point for point in points if point["district"] == "Colombo")
    assert colombo["count"] == 2
