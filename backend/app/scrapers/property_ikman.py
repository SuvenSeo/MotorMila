"""ikman.lk property scraper — api.ikman.lk ``/v1/serp`` + ``/v1/ads/{id}``.

Ported from ``scraper/ikman_api.py`` in
ardenostudio/sri-lanka-property-price-intelligence-platform. The marketplace
shape is unchanged: nine property category ids, 24-char hex ad ids, and a
pagination window that dies around page 400–500 island-wide, which is why
:meth:`PropertyIkmanScraper.resolve_location_shards` can slice a category by
district (``IKMAN_PROPERTY_LOCATION_SHARD=1``) instead of walking one flat
list.

Only property categories are requested, and the short-term (``936``) category
is never requested: nightly lets must not reach monthly rent medians.
"""

from __future__ import annotations

import asyncio
import json
import os
import re
from typing import Any, Optional
from urllib.parse import urlparse

import httpx
import structlog
from sqlalchemy.orm import Session

from app.scrapers.net import httpx_client_kwargs, response_blocked_reason
from app.scrapers.page_budget import page_budget_for_category, start_page_from_env
from app.scrapers.property_clean import (
    normalize_property_payload,
    parse_bedrooms,
    parse_count,
    parse_size,
    size_hint_from_text,
)
from app.utils.property_upsert import flush_property_upsert_buffer
from app.utils.time import utc_now

log = structlog.get_logger()

SOURCE = "ikman_property"
API_BASE = "https://api.ikman.lk"

# Short-term rentals (936) are excluded on purpose — nightly rates are not rent.
PROPERTY_CATEGORY_IDS = (415, 942, 937, 416, 938, 939, 940, 413, 943)
SHORT_TERM_CATEGORY_ID = 936

CATEGORY_PROPERTY_TYPE = {
    415: "house",  # houses for sale
    942: "land",  # land for sale
    937: "apartment",  # apartments for sale
    416: "house",  # house rentals
    938: "apartment",  # apartment rentals
    939: "commercial",  # commercial property sale
    940: "commercial",  # commercial property rentals
    413: "house",  # rooms & annex
    943: "land",  # land rentals
}

CATEGORY_LISTING_TYPE = {
    415: "sale",
    942: "sale",
    937: "sale",
    416: "rent",
    938: "rent",
    939: "sale",
    940: "rent",
    413: "rent",
    943: "rent",
}

# District walks are capped by the API around page 450–500; past this many
# pages a shard is split into its child cities before the wall is reached.
PAGE_SOFT_LIMIT = int(os.getenv("IKMAN_PROPERTY_PAGE_SOFT_LIMIT", "350"))
IMAGE_URL_CAP = int(os.getenv("IKMAN_PROPERTY_IMAGE_CAP", "10"))

DEFAULT_HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
        "AppleWebKit/537.36 (KHTML, like Gecko) "
        "Chrome/124.0.0.0 Safari/537.36"
    ),
    "Accept": "application/json",
    "Accept-Language": "en-US,en;q=0.9",
    "Application": "web",
}

_BEDROOMS_DETAIL_RE = re.compile(r"(?i)beds?(?:rooms?)?\s*:\s*(\d+)")
_BATHROOMS_DETAIL_RE = re.compile(r"(?i)baths?(?:rooms?)?\s*:\s*(\d+)")

# Contact-card fields that are safe to persist; phone/email are dropped.
_SAFE_CONTACT_KEYS = ("account_type", "chat_enabled", "delivery_methods", "opt_out")


class IkmanPropertyUnavailable(RuntimeError):
    """Raised when the property SERP cannot serve listings (wall or empty)."""


def _truthy_env(name: str, default: str = "0") -> bool:
    return str(os.getenv(name, default)).strip().lower() in {"1", "true", "yes", "on"}


def slug_from_url(url: str | None) -> Optional[str]:
    if not url:
        return None
    path = urlparse(url).path.rstrip("/")
    if "/ad/" in path:
        return path.split("/ad/")[-1] or None
    return path.split("/")[-1] or None


def normalize_ad_url(url: str | None, slug: str | None) -> str:
    if url:
        if url.startswith("http://"):
            return "https://" + url[len("http://") :]
        if url.startswith("/"):
            return f"https://ikman.lk{url}"
        return url
    if slug:
        return f"https://ikman.lk/en/ad/{slug}"
    return "https://ikman.lk/"


def _sanitize_raw_json(value: Any) -> Any:
    """Drop the PII-bearing contact block before anything is persisted."""
    if isinstance(value, dict):
        cleaned: dict[str, Any] = {}
        for key, item in value.items():
            if key == "contact_card":
                if isinstance(item, dict):
                    safe = {k: item[k] for k in _SAFE_CONTACT_KEYS if item.get(k) not in (None, "", [], {})}
                    if safe:
                        cleaned[key] = safe
                continue
            cleaned[key] = _sanitize_raw_json(item)
        return cleaned
    if isinstance(value, list):
        return [_sanitize_raw_json(item) for item in value]
    return value


def properties_to_dict(properties: Any) -> dict[str, str]:
    out: dict[str, str] = {}
    for prop in properties or []:
        if not isinstance(prop, dict):
            continue
        key = prop.get("key") or prop.get("label")
        if key and prop.get("value") is not None:
            out[str(key)] = str(prop.get("value"))
    return out


def build_raw_location(result: dict[str, Any]) -> Optional[str]:
    """Town first, district second — the order ``parse_location`` expects."""
    town = (result.get("location") or {}).get("name")
    district = (result.get("area") or {}).get("name")
    parts = [part for part in (town, district) if part]
    return ", ".join(parts) if parts else None


def build_raw_price(result: dict[str, Any]) -> Optional[str]:
    money = result.get("money") if isinstance(result.get("money"), dict) else {}
    amount = money.get("amount")
    if amount:
        return str(amount).strip()
    info = result.get("info")
    return str(info).strip() if info else None


def image_urls_from_result(
    result: dict[str, Any],
    *,
    slug: str | None = None,
    cap: int = IMAGE_URL_CAP,
) -> list[str]:
    """Rebuild the CDN gallery from ``images.ids`` + ``base_uri`` + slug."""
    images = result.get("images")
    if not isinstance(images, dict):
        return []
    base = str(images.get("base_uri") or "").rstrip("/")
    ids = images.get("ids") or []
    slug = slug or result.get("slug") or slug_from_url(result.get("url"))
    if not base or not slug or not ids:
        return []
    return [
        f"{base}/{slug}/{image_id}/640/480/fitted.jpg"
        for image_id in ids[: max(0, cap)]
    ]


def _counts_from_details(details: Any) -> tuple[Optional[int], Optional[int]]:
    bedrooms = bathrooms = None
    for item in details or []:
        text = str(item)
        if bedrooms is None:
            match = _BEDROOMS_DETAIL_RE.search(text)
            if match:
                bedrooms = parse_count(match.group(1))
        if bathrooms is None:
            match = _BATHROOMS_DETAIL_RE.search(text)
            if match:
                bathrooms = parse_count(match.group(1))
    return bedrooms, bathrooms


def _size_from_details(details: Any) -> Optional[str]:
    for item in details or []:
        hint = size_hint_from_text(item)
        if hint:
            return hint
    return None


def _size_fields(props: dict[str, str], raw_size: str | None) -> tuple:
    """Split structured ikman sizes into (land perches, floor sqft)."""
    land_size = props.get("land_size")
    house_size = props.get("house_size") or props.get("house_sqft")
    generic = props.get("size")

    perches = sqft = None
    for value in (land_size, generic):
        if value:
            value_perches, value_sqft = parse_size(value)
            perches = perches if perches is not None else value_perches
            sqft = sqft if sqft is not None else value_sqft
    if house_size:
        _, house_sqft = parse_size(house_size)
        sqft = sqft if sqft is not None else house_sqft
    if perches is None and sqft is None and raw_size:
        perches, sqft = parse_size(raw_size)
    return perches, sqft


def map_ikman_property_ad(
    result: dict[str, Any],
    *,
    default_property_type: str = "house",
    default_listing_type: str = "sale",
) -> Optional[dict[str, Any]]:
    """Map one ``/v1/serp`` result to a payload for normalize_property_payload.

    Pure: no I/O, no database, no logging side effects.
    """
    if not isinstance(result, dict):
        return None

    source_id = str(result.get("id") or "").strip()
    if len(source_id) < 8:
        return None

    title = str(result.get("title") or "").strip()
    if not title:
        return None

    category = result.get("category") if isinstance(result.get("category"), dict) else {}
    try:
        category_id = int(category.get("id")) if category.get("id") is not None else None
    except (TypeError, ValueError):
        category_id = None

    property_type = (
        CATEGORY_PROPERTY_TYPE.get(category_id) if category_id is not None else None
    ) or default_property_type
    listing_type = (
        CATEGORY_LISTING_TYPE.get(category_id) if category_id is not None else None
    ) or default_listing_type
    if str(result.get("type") or "").lower() in {"for_rent", "to_rent"}:
        listing_type = "rent"

    slug = result.get("slug") or slug_from_url(result.get("url"))
    props = properties_to_dict(result.get("properties"))
    details = result.get("details") if isinstance(result.get("details"), list) else []

    detail_bedrooms, detail_bathrooms = _counts_from_details(details)
    bedrooms = parse_count(props.get("bedrooms")) or detail_bedrooms
    bathrooms = parse_count(props.get("bathrooms")) or detail_bathrooms
    if bedrooms is None:
        bedrooms = parse_bedrooms(title)

    raw_size = (
        props.get("land_size")
        or props.get("house_size")
        or props.get("size")
        or _size_from_details(details)
    )
    land_size_perches, floor_area_sqft = _size_fields(props, raw_size)

    raw_price = build_raw_price(result)
    is_short_term = category_id == SHORT_TERM_CATEGORY_ID or "/night" in (
        raw_price or ""
    ).lower()

    image_urls = image_urls_from_result(result, slug=slug)
    images = result.get("images") if isinstance(result.get("images"), dict) else {}
    raw_json = _sanitize_raw_json(
        {
            "ingest": "ikman_property_serp",
            "hex_id": source_id,
            "slug": slug,
            "category_id": category_id,
            "category_name": category.get("name"),
            "type": result.get("type"),
            "date": result.get("date"),
            "deactivates": result.get("deactivates"),
            "last_bump_up_date": result.get("last_bump_up_date"),
            "status": result.get("status"),
            "properties": result.get("properties"),
            "details": details,
            "address": props.get("address"),
            "image_ids": (images.get("ids") or [])[:IMAGE_URL_CAP],
            "image_base_uri": images.get("base_uri"),
            "image_urls": image_urls,
            "contact_card": result.get("contact_card"),
        }
    )

    return {
        "source": SOURCE,
        "source_id": source_id,
        "url": normalize_ad_url(result.get("url"), slug),
        "title": title,
        "raw_price": raw_price,
        "raw_location": build_raw_location(result),
        "raw_size": raw_size,
        "property_type": property_type,
        "listing_type": listing_type,
        "land_size_perches": land_size_perches,
        "floor_area_sqft": floor_area_sqft,
        "bedrooms": bedrooms,
        "bathrooms": bathrooms,
        "thumbnail_url": image_urls[0] if image_urls else None,
        "images": image_urls,
        "description": result.get("description"),
        "is_short_term": is_short_term,
        "raw_json": raw_json,
        "scraped_at": utc_now(),
    }


def map_ikman_property_detail(payload: dict[str, Any]) -> dict[str, Any]:
    """Extract enrichment fields from ``GET /v1/ads/{id}``.

    ikman's API returns no coordinates for property ads, so this only fills in
    size, bedroom/bathroom counts, description and the full gallery.
    """
    ad = payload.get("ad") if isinstance(payload.get("ad"), dict) else payload
    props = properties_to_dict(ad.get("properties"))
    details = ad.get("details") if isinstance(ad.get("details"), list) else []

    detail_bedrooms, detail_bathrooms = _counts_from_details(details)
    bedrooms = parse_count(props.get("bedrooms")) or detail_bedrooms
    bathrooms = parse_count(props.get("bathrooms")) or detail_bathrooms

    raw_size = props.get("land_size") or props.get("house_size") or props.get("size")
    if not raw_size:
        raw_size = _size_from_details(details)
    land_size_perches, floor_area_sqft = _size_fields(props, raw_size)

    slug = ad.get("slug") or slug_from_url(ad.get("url"))
    image_urls = image_urls_from_result(ad, slug=slug)

    return {
        "source_id": str(ad.get("id") or "").strip(),
        "slug": slug,
        "description": ad.get("description"),
        "raw_price": build_raw_price(ad),
        "raw_size": raw_size,
        "land_size_perches": land_size_perches,
        "floor_area_sqft": floor_area_sqft,
        "bedrooms": bedrooms,
        "bathrooms": bathrooms,
        "thumbnail_url": image_urls[0] if image_urls else None,
        "images": image_urls,
        "raw_json": _sanitize_raw_json(
            {
                "ingest": "ikman_property_detail",
                "hex_id": ad.get("id"),
                "slug": slug,
                "properties": ad.get("properties"),
                "details": details,
                "statistics": ad.get("statistics"),
                "image_ids": (ad.get("images") or {}).get("ids") if isinstance(ad.get("images"), dict) else None,
                "image_base_uri": (ad.get("images") or {}).get("base_uri") if isinstance(ad.get("images"), dict) else None,
            }
        ),
        "scraped_at": utc_now(),
    }


class PropertyIkmanScraper:
    SOURCE = SOURCE

    def __init__(self, db: Session):
        self.db = db
        self.delay = float(os.getenv("IKMAN_PROPERTY_DELAY_SECONDS", "0.4"))
        self.max_pages = int(os.getenv("IKMAN_PROPERTY_MAX_PAGES", "0"))  # 0 = to the end
        self.stop_after_dup_pages = int(
            os.getenv("IKMAN_PROPERTY_STOP_AFTER_DUP_PAGES", "3")
        )
        self.detail_concurrency = int(
            os.getenv("IKMAN_PROPERTY_DETAIL_CONCURRENCY", "3")
        )
        self.enrich_details = _truthy_env("IKMAN_PROPERTY_DETAIL_ENRICH", "1")
        self.shard_locations = _truthy_env("IKMAN_PROPERTY_LOCATION_SHARD", "0")
        self._seen_source_ids: set[str] = set()

    @staticmethod
    def _headers() -> dict[str, str]:
        return dict(DEFAULT_HEADERS)

    async def _get_json(
        self,
        client: httpx.AsyncClient,
        path: str,
        *,
        params: dict[str, Any] | None = None,
        timeout: float = 45.0,
    ) -> dict[str, Any]:
        response = await client.get(f"{API_BASE}{path}", params=params, timeout=timeout)
        blocked = response_blocked_reason(response)
        if blocked:
            raise IkmanPropertyUnavailable(f"ikman property wall: {blocked}")
        response.raise_for_status()
        payload = response.json() if response.content else {}
        if not isinstance(payload, dict):
            raise IkmanPropertyUnavailable("ikman property payload is not an object")
        return payload

    async def fetch_serp_page(
        self,
        client: httpx.AsyncClient,
        *,
        category: int,
        page: int,
        next_page_token: str | None = None,
        location: int | None = None,
    ) -> dict[str, Any]:
        params: dict[str, Any] = {"category": int(category), "page": page}
        if next_page_token:
            params["next_page_token"] = next_page_token
        if location is not None:
            params["location"] = location
        return await self._get_json(client, "/v1/serp", params=params)

    async def fetch_ad_detail(
        self, client: httpx.AsyncClient, ad_id: str
    ) -> dict[str, Any] | None:
        if not ad_id:
            return None
        try:
            return await self._get_json(client, f"/v1/ads/{ad_id}", timeout=20.0)
        except Exception as exc:
            log.warning("ikman_property_detail_failed", ad_id=ad_id, error=str(exc))
            return None

    async def fetch_locations(self, client: httpx.AsyncClient) -> dict[int, dict[str, Any]]:
        try:
            payload = await self._get_json(client, "/v1/locations")
        except Exception as exc:
            log.warning("ikman_property_locations_failed", error=str(exc))
            return {}
        rows = payload.get("locations") if isinstance(payload.get("locations"), list) else []
        out: dict[int, dict[str, Any]] = {}
        for row in rows:
            if isinstance(row, dict) and row.get("id") is not None:
                out[int(row["id"])] = row
        return out

    async def resolve_location_shards(
        self,
        client: httpx.AsyncClient,
        *,
        category: int,
        locations_by_id: dict[int, dict[str, Any]],
    ) -> list[tuple[int | None, str]]:
        """Return (location_id, label) shards that each stay under the API wall."""
        try:
            first = await self.fetch_serp_page(client, category=category, page=1)
        except Exception as exc:
            log.warning("ikman_property_shard_probe_failed", category=category, error=str(exc))
            return [(None, "island-wide")]

        entries = (first.get("serp") or {}).get("locations") or []
        shards: list[tuple[int | None, str]] = []
        for entry in entries:
            if not isinstance(entry, dict) or entry.get("id") is None:
                continue
            location_id = int(entry["id"])
            name = str(entry.get("name") or location_id)
            try:
                probe = await self.fetch_serp_page(
                    client, category=category, page=1, location=location_id
                )
                pages = int((probe.get("pagination") or {}).get("pages") or 0)
            except Exception as exc:
                log.warning(
                    "ikman_property_shard_pages_failed",
                    category=category,
                    location=location_id,
                    error=str(exc),
                )
                pages = 0
            await asyncio.sleep(self.delay)

            if pages > PAGE_SOFT_LIMIT:
                children = (locations_by_id.get(location_id) or {}).get("children") or []
                expanded = [(int(child), str(child)) for child in children]
                if expanded:
                    for child_id, _ in expanded:
                        child = locations_by_id.get(child_id) or {}
                        shards.append((child_id, f"{name}/{child.get('name') or child_id}"))
                    continue
            if entry.get("count") or pages:
                shards.append((location_id, name))

        return shards or [(None, "island-wide")]

    def _upsert(self, payload: dict) -> bool:
        from app.utils.property_upsert import buffered_upsert_property_listing

        return buffered_upsert_property_listing(self, payload)

    async def _enrich_missing(
        self, client: httpx.AsyncClient, payloads: list[dict]
    ) -> list[dict]:
        """Fill size/beds/description for rows the SERP left thin."""
        if not self.enrich_details or not payloads:
            return payloads

        needs = [
            index
            for index, payload in enumerate(payloads)
            if payload.get("land_size_perches") is None
            and payload.get("floor_area_sqft") is None
        ]
        if not needs:
            return payloads

        semaphore = asyncio.Semaphore(max(1, self.detail_concurrency))

        async def _one(index: int) -> tuple[int, dict | None]:
            async with semaphore:
                detail = await self.fetch_ad_detail(
                    client, payloads[index]["source_id"]
                )
            return index, detail

        results = await asyncio.gather(
            *(_one(index) for index in needs), return_exceptions=True
        )
        for outcome in results:
            if isinstance(outcome, BaseException):
                if not isinstance(outcome, Exception):
                    raise outcome
                continue
            index, detail = outcome
            if not detail:
                continue
            enriched = map_ikman_property_detail(detail)
            merged = dict(payloads[index])
            for key in (
                "land_size_perches",
                "floor_area_sqft",
                "bedrooms",
                "bathrooms",
            ):
                if merged.get(key) is None and enriched.get(key) is not None:
                    merged[key] = enriched[key]
            if enriched.get("raw_size") and not merged.get("raw_size"):
                merged["raw_size"] = enriched["raw_size"]
            if enriched.get("description") and not merged.get("description"):
                merged["description"] = enriched["description"]
            if enriched.get("images") and len(enriched["images"]) > len(
                merged.get("images") or []
            ):
                merged["images"] = enriched["images"]
                merged["thumbnail_url"] = enriched["thumbnail_url"]
            # Re-run normalisation so derived rates and outlier bands reflect
            # the sizes this detail call just supplied.
            merged.pop("scraped_at", None)
            normalized = normalize_property_payload(merged)
            if normalized is not None:
                normalized["scraped_at"] = utc_now()
                payloads[index] = normalized
        return payloads

    async def _scrape_shard(
        self,
        client: httpx.AsyncClient,
        *,
        category: int,
        location: int | None,
        label: str,
        page_cap: int,
        start_page: int,
    ) -> tuple[int, int]:
        found = new = 0
        page = start_page
        token: str | None = None
        dup_pages = 0
        error_streak = 0
        pages_crawled = 0

        while page_cap <= 0 or pages_crawled < page_cap:
            try:
                data = await self.fetch_serp_page(
                    client,
                    category=category,
                    page=page,
                    next_page_token=token,
                    location=location,
                )
                error_streak = 0
            except IkmanPropertyUnavailable:
                raise
            except (httpx.HTTPError, json.JSONDecodeError) as exc:
                error_streak += 1
                log.warning(
                    "ikman_property_page_error",
                    category=category,
                    location=location,
                    page=page,
                    error=str(exc),
                    error_streak=error_streak,
                )
                if error_streak >= 3:
                    break
                await asyncio.sleep(self.delay * 2)
                page += 1
                continue

            results = (data.get("serp") or {}).get("results") or []
            if not results:
                break

            payloads: list[dict] = []
            for result in results:
                mapped = map_ikman_property_ad(
                    result,
                    default_property_type=CATEGORY_PROPERTY_TYPE.get(category, "house"),
                    default_listing_type=CATEGORY_LISTING_TYPE.get(category, "sale"),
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

            payloads = await self._enrich_missing(client, payloads)

            page_new = 0
            if payloads:
                for payload in payloads:
                    if self._upsert(payload):
                        page_new += 1
                flush_property_upsert_buffer(self)
            new += page_new

            log.info(
                "ikman_property_page",
                category=category,
                location=location,
                label=label,
                page=page,
                results=len(results),
                new=page_new,
            )

            dup_pages = dup_pages + 1 if page_new == 0 else 0
            if dup_pages >= self.stop_after_dup_pages:
                break

            pagination = data.get("pagination") or {}
            token = str(pagination.get("next_page_token") or "").strip() or None
            pages_total = int(pagination.get("pages") or 0)
            pages_crawled += 1
            if not token and pages_total and page >= pages_total:
                break
            page += 1
            await asyncio.sleep(self.delay)

        return found, new

    async def scrape(self, max_pages: int | None = None) -> tuple[int, int]:
        """Crawl every property category; returns ``(found, new)``."""
        page_cap = self.max_pages if max_pages is None else int(max_pages)
        start_page = start_page_from_env(self.SOURCE)
        total_found = total_new = 0
        failures = 0

        async with httpx.AsyncClient(
            follow_redirects=True, **httpx_client_kwargs(self._headers())
        ) as client:
            locations_by_id: dict[int, dict[str, Any]] = {}
            if self.shard_locations:
                locations_by_id = await self.fetch_locations(client)

            for category in PROPERTY_CATEGORY_IDS:
                # 0 means "until the catalogue ends"; otherwise the primary
                # category gets the whole budget and the rest a rationed share.
                category_cap = (
                    0
                    if page_cap <= 0
                    else page_budget_for_category(
                        is_primary=category == PROPERTY_CATEGORY_IDS[0],
                        max_pages=page_cap,
                    )
                )

                shards: list[tuple[int | None, str]]
                if self.shard_locations:
                    shards = await self.resolve_location_shards(
                        client, category=category, locations_by_id=locations_by_id
                    )
                else:
                    shards = [(None, "island-wide")]

                try:
                    for location, label in shards:
                        found, new = await self._scrape_shard(
                            client,
                            category=category,
                            location=location,
                            label=label,
                            page_cap=category_cap,
                            start_page=start_page,
                        )
                        total_found += found
                        total_new += new
                except IkmanPropertyUnavailable as exc:
                    failures += 1
                    log.error(
                        "ikman_property_category_unavailable",
                        category=category,
                        error=str(exc),
                    )
                    if category == PROPERTY_CATEGORY_IDS[0]:
                        raise
                    continue

                log.info(
                    "ikman_property_category_complete",
                    category=category,
                    upserted=total_new,
                )

        if total_new == 0 and failures:
            raise IkmanPropertyUnavailable(
                "ikman property api returned no listings across categories"
            )

        log.info(
            "ikman_property_done", found=total_found, new=total_new, sharded=self.shard_locations
        )
        return total_found, total_new


async def scrape_ikman_property(
    db: Session, max_pages: int | None = None
) -> tuple[int, int]:
    return await PropertyIkmanScraper(db).scrape(max_pages=max_pages)


__all__ = [
    "CATEGORY_LISTING_TYPE",
    "CATEGORY_PROPERTY_TYPE",
    "IkmanPropertyUnavailable",
    "PROPERTY_CATEGORY_IDS",
    "PropertyIkmanScraper",
    "map_ikman_property_ad",
    "map_ikman_property_detail",
    "scrape_ikman_property",
]
