"""LankaPropertyWeb scraper — ``GET /api/v3/search2``.

Ported from ``scraper/lpw_api.py`` in
ardenostudio/sri-lanka-property-price-intelligence-platform.
The public site's own frontend calls ``/api/v3/search2`` with a short-lived
JWT plus a ``secure_key`` that both appear in the public HTML; the scraper
bootstraps them from ``/sale/index.php`` and refreshes on a 401.

Unlike ikman, this feed carries beds, baths, floor area, land size *and*
lat/lon on nearly every ad, so no detail request is needed.
"""

from __future__ import annotations

import asyncio
import os
import re
from typing import Any, Optional
from urllib.parse import urljoin

import httpx
import structlog
from sqlalchemy.orm import Session

from app.scrapers.net import httpx_client_kwargs, response_blocked_reason
from app.scrapers.page_budget import start_page_from_env
from app.scrapers.property_clean import (
    ACRE_IN_PERCHES,
    normalize_property_payload,
    parse_count,
    parse_size,
    to_decimal,
)
from app.utils.property_upsert import flush_property_upsert_buffer
from app.utils.time import utc_now

log = structlog.get_logger()

SOURCE = "lpw_property"
BASE = "https://www.lankapropertyweb.com"
SEARCH_URL = f"{BASE}/api/v3/search2"
BOOTSTRAP_URL = f"{BASE}/sale/index.php"

# (search2 type, default property type, listing type)
SEARCH_TYPES = (
    ("sales", "house", "sale"),
    ("rentals", "house", "rent"),
    ("land", "land", "sale"),
)

DEFAULT_HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
        "AppleWebKit/537.36 (KHTML, like Gecko) "
        "Chrome/124.0.0.0 Safari/537.36"
    ),
    "Accept": "application/json, text/html;q=0.9",
    "Accept-Language": "en-US,en;q=0.9",
}

TOKEN_RE = re.compile(
    r"""(?:token["'\s:=]+|token=)([A-Za-z0-9_\-]+=*\.[A-Za-z0-9_\-]+=*\.[A-Za-z0-9_\-+=]*)""",
    re.I,
)
SECURE_KEY_RE = re.compile(r"""secure_key["'\s:=]+([A-Za-z0-9]+)""", re.I)


class LpwPropertyUnavailable(RuntimeError):
    """Raised when LankaPropertyWeb refuses the API (wall, bad token, no ads)."""


def extract_bootstrap_credentials(html: str) -> tuple[Optional[str], Optional[str]]:
    """Pull (token, secure_key) out of the public search HTML."""
    token_match = TOKEN_RE.search(html or "")
    key_match = SECURE_KEY_RE.search(html or "")
    token = token_match.group(1) if token_match else None
    secure_key = key_match.group(1) if key_match else None
    return token, secure_key


def build_raw_location(ad: dict[str, Any]) -> Optional[str]:
    parts: list[str] = []
    for key in ("city", "main_city", "area", "region"):
        value = str(ad.get(key) or "").strip()
        if value and value not in parts:
            parts.append(value)
    return ", ".join(parts) if parts else None


def build_raw_price(ad: dict[str, Any]) -> Optional[str]:
    price_str = str(ad.get("price_str") or "").strip()
    if price_str:
        return price_str
    price = ad.get("price")
    if price not in (None, "", "0", 0):
        return f"Rs {price}"
    month = str(ad.get("price_month") or "").strip()
    return month or None


def build_raw_size(ad: dict[str, Any]) -> Optional[str]:
    floor = str(ad.get("floor_area") or "").strip()
    if floor:
        return floor
    land_size = str(ad.get("land_size") or "").strip()
    if land_size:
        return f"{land_size} {str(ad.get('land_units') or '').strip()}".strip()
    return None


def _size_fields(ad: dict[str, Any]) -> tuple[Optional[Any], Optional[Any]]:
    """Return (land_size_perches, floor_area_sqft) from LPW's split size fields."""
    land = to_decimal(ad.get("land_size"))
    units = str(ad.get("land_units") or "").strip().lower()
    perches = None
    if land is not None:
        if units.startswith("acre"):
            perches = land * ACRE_IN_PERCHES
        elif units.startswith("perch") or not units:
            perches = land

    floor_sqft = None
    floor_area = str(ad.get("floor_area") or "").strip()
    if floor_area:
        _, floor_sqft = parse_size(floor_area)
    if floor_sqft is None and land is not None and units.startswith("sq"):
        floor_sqft = land
    return perches, floor_sqft


def map_lpw_property_ad(
    ad: dict[str, Any],
    *,
    default_property_type: str = "house",
    default_listing_type: str = "sale",
) -> Optional[dict[str, Any]]:
    """Map one ``search2`` ad to the payload shape the normalizer expects.

    Pure: no I/O, no database.
    """
    if not isinstance(ad, dict):
        return None

    ad_id = str(ad.get("ad_id") or "").strip()
    if not ad_id:
        return None

    link = str(ad.get("link") or "").strip()
    if link and not link.startswith("http"):
        link = urljoin(BASE + "/", link.lstrip("/"))
    if not link:
        link = f"{BASE}/sale/property_details-{ad_id}.html"

    title = (
        str(
            ad.get("heading_main")
            or ad.get("seo_heading")
            or ad.get("heading")
            or ""
        ).strip()
        or f"LPW listing {ad_id}"
    )

    raw_json: dict[str, Any] = {
        "ingest": "lpw_search2",
        "ad_id": ad_id,
        "rooms": ad.get("rooms"),
        "bathrooms": ad.get("bathrooms"),
        "lat": ad.get("lat"),
        "lon": ad.get("lon"),
        "floor_area": ad.get("floor_area"),
        "land_size": ad.get("land_size"),
        "land_units": ad.get("land_units"),
        "price": ad.get("price"),
        "price_type": ad.get("price_type"),
        "price_sqft": ad.get("price_sqft"),
        "region": ad.get("region"),
        "city": ad.get("city"),
        "main_city": ad.get("main_city"),
        "area": ad.get("area"),
        "verified": ad.get("verified"),
    }
    lat = to_decimal(ad.get("lat"))
    lon = to_decimal(ad.get("lon"))
    if lat is not None and lon is not None:
        raw_json["lat"], raw_json["lng"] = float(lat), float(lon)

    land_size_perches, floor_area_sqft = _size_fields(ad)

    return {
        "source": SOURCE,
        "source_id": ad_id,
        "url": link,
        "title": title,
        "raw_price": build_raw_price(ad),
        "raw_location": build_raw_location(ad),
        "raw_size": build_raw_size(ad),
        "property_type": str(ad.get("property_type") or default_property_type),
        "listing_type": str(ad.get("type") or default_listing_type),
        "land_size_perches": land_size_perches,
        "floor_area_sqft": floor_area_sqft,
        "bedrooms": parse_count(ad.get("rooms")),
        "bathrooms": parse_count(ad.get("bathrooms")),
        "description": ad.get("description"),
        "is_short_term": False,
        "raw_json": raw_json,
        "scraped_at": utc_now(),
    }


class PropertyLpwScraper:
    SOURCE = SOURCE

    def __init__(self, db: Session):
        self.db = db
        self.limit = int(os.getenv("LPW_PROPERTY_PAGE_LIMIT", "30"))
        self.delay = float(os.getenv("LPW_PROPERTY_DELAY_SECONDS", "0.35"))
        self.max_pages = int(os.getenv("LPW_PROPERTY_MAX_PAGES", "0"))
        self.secure_key_fallback = os.getenv("LPW_SECURE_KEY", "2JIOMXS")
        self._seen_source_ids: set[str] = set()

    async def _fetch_credentials(self, client: httpx.AsyncClient) -> tuple[str, str]:
        response = await client.get(BOOTSTRAP_URL, timeout=45.0)
        blocked = response_blocked_reason(response)
        if blocked:
            raise LpwPropertyUnavailable(f"lpw bootstrap wall: {blocked}")
        response.raise_for_status()
        token, secure_key = extract_bootstrap_credentials(response.text)
        if not token:
            raise LpwPropertyUnavailable("lpw api token not found in bootstrap html")
        return token, secure_key or self.secure_key_fallback

    async def _fetch_page(
        self,
        client: httpx.AsyncClient,
        *,
        token: str,
        secure_key: str,
        api_type: str,
        start_point: int,
    ) -> dict[str, Any]:
        params = {
            "token": token,
            "site": "LPW",
            "secure_key": secure_key,
            "lang": "en",
            "type": api_type,
            "start_point": str(start_point),
            "limit": str(self.limit),
            "is_results_page": "Y",
            "pic_limit": "Y",
        }
        response = await client.get(SEARCH_URL, params=params, timeout=45.0)
        blocked = response_blocked_reason(response)
        if blocked:
            raise LpwPropertyUnavailable(f"lpw api wall: {blocked}")
        response.raise_for_status()
        payload = response.json() if response.content else {}
        if not isinstance(payload, dict):
            raise LpwPropertyUnavailable("lpw search2 payload is not an object")
        return payload

    def _upsert(self, payload: dict) -> bool:
        from app.utils.property_upsert import buffered_upsert_property_listing

        return buffered_upsert_property_listing(self, payload)

    async def _scrape_type(
        self,
        client: httpx.AsyncClient,
        *,
        token: str,
        secure_key: str,
        api_type: str,
        default_property_type: str,
        default_listing_type: str,
        page_cap: int,
        start_page: int,
    ) -> tuple[int, int, str, str]:
        found = new = 0
        start = max(0, (start_page - 1) * self.limit)
        pages = 0

        while page_cap <= 0 or pages < page_cap:
            try:
                data = await self._fetch_page(
                    client,
                    token=token,
                    secure_key=secure_key,
                    api_type=api_type,
                    start_point=start,
                )
            except httpx.HTTPStatusError as exc:
                if exc.response.status_code in {401, 403}:
                    token, secure_key = await self._fetch_credentials(client)
                    data = await self._fetch_page(
                        client,
                        token=token,
                        secure_key=secure_key,
                        api_type=api_type,
                        start_point=start,
                    )
                else:
                    log.warning(
                        "lpw_property_page_error",
                        type=api_type,
                        start=start,
                        status=exc.response.status_code,
                    )
                    break

            ads = data.get("ads") or []
            if not ads:
                break

            payloads: list[dict] = []
            for ad in ads:
                mapped = map_lpw_property_ad(
                    ad,
                    default_property_type=default_property_type,
                    default_listing_type=default_listing_type,
                )
                if not mapped:
                    continue
                normalized = normalize_property_payload(mapped)
                if normalized is None:
                    continue
                found += 1
                if normalized["source_id"] in self._seen_source_ids:
                    continue
                self._seen_source_ids.add(normalized["source_id"])
                normalized["scraped_at"] = mapped["scraped_at"]
                payloads.append(normalized)

            page_new = 0
            if payloads:
                for payload in payloads:
                    if self._upsert(payload):
                        page_new += 1
                flush_property_upsert_buffer(self)
            new += page_new

            pages += 1
            result_count = int(data.get("result_count") or 0)
            log.info(
                "lpw_property_page",
                type=api_type,
                start=start,
                ads=len(ads),
                new=page_new,
                result_count=result_count,
            )

            start += self.limit
            if result_count and start >= result_count:
                break
            await asyncio.sleep(self.delay)

        return found, new, token, secure_key

    async def scrape(self, max_pages: int | None = None) -> tuple[int, int]:
        """Crawl sales/rentals/land; returns ``(found, new)``."""
        page_cap = self.max_pages if max_pages is None else int(max_pages)
        start_page = start_page_from_env(self.SOURCE)
        total_found = total_new = 0

        async with httpx.AsyncClient(
            follow_redirects=True, **httpx_client_kwargs(dict(DEFAULT_HEADERS))
        ) as client:
            token, secure_key = await self._fetch_credentials(client)
            log.info("lpw_property_credentials_ok")

            for api_type, default_property_type, default_listing_type in SEARCH_TYPES:
                found, new, token, secure_key = await self._scrape_type(
                    client,
                    token=token,
                    secure_key=secure_key,
                    api_type=api_type,
                    default_property_type=default_property_type,
                    default_listing_type=default_listing_type,
                    page_cap=page_cap,
                    start_page=start_page,
                )
                total_found += found
                total_new += new

        log.info("lpw_property_done", found=total_found, new=total_new)
        return total_found, total_new


async def scrape_lpw_property(
    db: Session, max_pages: int | None = None
) -> tuple[int, int]:
    return await PropertyLpwScraper(db).scrape(max_pages=max_pages)


__all__ = [
    "LpwPropertyUnavailable",
    "PropertyLpwScraper",
    "SEARCH_TYPES",
    "extract_bootstrap_credentials",
    "map_lpw_property_ad",
    "scrape_lpw_property",
]
