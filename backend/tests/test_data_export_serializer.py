from datetime import datetime, timezone
from decimal import Decimal

from sqlalchemy import Column, DateTime, Integer, Numeric, String
from sqlalchemy.orm import declarative_base

from app.api.v1.endpoints import auth

_Base = declarative_base()


class _Row(_Base):
    __tablename__ = "export_probe"
    id = Column(Integer, primary_key=True)
    email = Column(String)
    password_hash = Column(String)
    user_token = Column(String)
    amount = Column(Numeric)
    created_at = Column(DateTime)


def test_export_row_drops_credentials_and_serializes_values():
    row = _Row(
        id=1,
        email="a@example.com",
        password_hash="$2b$12$secret",
        user_token="mm:a@example.com",
        amount=Decimal("1990.00"),
        created_at=datetime(2026, 11, 1, tzinfo=timezone.utc),
    )
    out = auth._export_row(row)
    assert out["email"] == "a@example.com"
    assert out["amount"] == 1990.0
    assert out["created_at"].startswith("2026-11-01")
    assert "password_hash" not in out
    assert "user_token" not in out
