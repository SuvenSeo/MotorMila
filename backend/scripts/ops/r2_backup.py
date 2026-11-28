"""Dated, verifiable backups of the merged catalog DB in Cloudflare R2.

The system of record for the public catalog is the ``merged-db`` GitHub
release (``merged-motormila.db.gz``), which manus-to-live.yml overwrites in
place on every merge: there was no history and no restore test. This tool
gives nightly-db-backup.yml and weekly-restore-drill.yml one place to:

  upload   FILE                -> backups/merged-db/YYYY-MM-DD/<name> + .sha256,
                                  then backups/merged-db/LATEST (pointer)
  download --out FILE          -> fetch the object LATEST points to, verify sha256
  prune                        -> keep the last N daily folders + the first
                                  backup of each month for M months (S3 mode)

Credentials (same two modes as backend/upload_snapshots_r2.py):
  1. S3 API:  R2_ACCOUNT_ID + R2_ACCESS_KEY_ID + R2_SECRET_ACCESS_KEY
  2. CF API:  CLOUDFLARE_API_TOKEN + CLOUDFLARE_ACCOUNT_ID
Bucket: R2_BACKUP_BUCKET (required). Use a PRIVATE bucket (no r2.dev / custom
public domain): backups must not be downloadable by the public.
Prefix: R2_BACKUP_PREFIX (default "backups/merged-db").

Missing credentials or bucket exit non-zero: a silent skip is how the old
backup stopped running without anyone noticing.
"""

from __future__ import annotations

import argparse
import hashlib
import os
import sys
import time
import urllib.error
import urllib.request
from datetime import date, datetime, timedelta, timezone
from pathlib import Path
from urllib.parse import quote

TRANSIENT = {429, 500, 502, 503, 504}
POINTER = "LATEST"


def _env(name: str) -> str:
    return os.getenv(name, "").strip()


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


class Store:
    def put(self, key: str, data: bytes | Path, content_type: str) -> None:  # pragma: no cover
        raise NotImplementedError

    def get(self, key: str, dest: Path | None = None) -> bytes | None:  # pragma: no cover
        raise NotImplementedError

    def list_keys(self, prefix: str) -> list[str] | None:
        return None

    def delete(self, key: str) -> None:  # pragma: no cover
        raise NotImplementedError


class S3Store(Store):
    def __init__(self, bucket: str, account: str, key_id: str, secret: str):
        import boto3

        self.bucket = bucket
        self.client = boto3.client(
            "s3",
            endpoint_url=f"https://{account}.r2.cloudflarestorage.com",
            aws_access_key_id=key_id,
            aws_secret_access_key=secret,
            region_name="auto",
        )

    def put(self, key, data, content_type):
        extra = {"ContentType": content_type, "CacheControl": "no-store"}
        if isinstance(data, Path):
            self.client.upload_file(str(data), self.bucket, key, ExtraArgs=extra)
        else:
            self.client.put_object(Bucket=self.bucket, Key=key, Body=data, **extra)

    def get(self, key, dest=None):
        if dest is not None:
            self.client.download_file(self.bucket, key, str(dest))
            return None
        return self.client.get_object(Bucket=self.bucket, Key=key)["Body"].read()

    def list_keys(self, prefix):
        keys: list[str] = []
        token = None
        while True:
            kwargs = {"Bucket": self.bucket, "Prefix": prefix}
            if token:
                kwargs["ContinuationToken"] = token
            page = self.client.list_objects_v2(**kwargs)
            keys.extend(obj["Key"] for obj in page.get("Contents", []))
            if not page.get("IsTruncated"):
                return keys
            token = page.get("NextContinuationToken")

    def delete(self, key):
        self.client.delete_object(Bucket=self.bucket, Key=key)


class CloudflareApiStore(Store):
    def __init__(self, bucket: str, account: str, token: str):
        self.bucket = bucket
        self.base = f"https://api.cloudflare.com/client/v4/accounts/{account}/r2/buckets/{bucket}/objects/"
        self.token = token

    def _request(self, method: str, key: str, data: bytes | None = None, content_type: str | None = None):
        headers = {"Authorization": f"Bearer {self.token}"}
        if content_type:
            headers["Content-Type"] = content_type
        req = urllib.request.Request(self.base + quote(key, safe=""), data=data, method=method, headers=headers)
        for attempt in range(1, 6):
            try:
                return urllib.request.urlopen(req, timeout=600)
            except urllib.error.HTTPError as exc:
                if exc.code in TRANSIENT and attempt < 5:
                    time.sleep(min(2 ** attempt, 60))
                    continue
                raise SystemExit(f"R2 {method} {key} failed: HTTP {exc.code} {exc.reason}") from exc
        raise SystemExit(f"R2 {method} {key} failed after retries")

    def put(self, key, data, content_type):
        body = data.read_bytes() if isinstance(data, Path) else data
        with self._request("PUT", key, body, content_type) as resp:
            if resp.status not in (200, 201):
                raise SystemExit(f"R2 PUT {key} failed: HTTP {resp.status}")

    def get(self, key, dest=None):
        with self._request("GET", key) as resp:
            if dest is None:
                return resp.read()
            with dest.open("wb") as out:
                while True:
                    chunk = resp.read(1024 * 1024)
                    if not chunk:
                        break
                    out.write(chunk)
        return None

    def delete(self, key):
        with self._request("DELETE", key):
            pass


def open_store() -> Store:
    bucket = _env("R2_BACKUP_BUCKET")
    if not bucket:
        raise SystemExit(
            "R2_BACKUP_BUCKET is not set. Create a PRIVATE R2 bucket (e.g. motormila-backups) "
            "and set it as a repo variable."
        )
    account, key_id, secret = _env("R2_ACCOUNT_ID"), _env("R2_ACCESS_KEY_ID"), _env("R2_SECRET_ACCESS_KEY")
    if account and key_id and secret:
        return S3Store(bucket, account, key_id, secret)
    token = _env("CLOUDFLARE_API_TOKEN")
    cf_account = _env("CLOUDFLARE_ACCOUNT_ID") or account
    if token and cf_account:
        return CloudflareApiStore(bucket, cf_account, token)
    raise SystemExit(
        "R2 credentials missing: set R2_ACCOUNT_ID/R2_ACCESS_KEY_ID/R2_SECRET_ACCESS_KEY "
        "or CLOUDFLARE_API_TOKEN/CLOUDFLARE_ACCOUNT_ID."
    )


def _prefix() -> str:
    return (_env("R2_BACKUP_PREFIX") or "backups/merged-db").strip("/")


def cmd_upload(args) -> int:
    src = Path(args.file)
    if not src.is_file() or src.stat().st_size < 1_000:
        raise SystemExit(f"backup source missing or empty: {src}")
    store = open_store()
    day = args.date or datetime.now(timezone.utc).date().isoformat()
    key = f"{_prefix()}/{day}/{src.name}"
    digest = sha256_file(src)
    store.put(key, src, "application/gzip")
    store.put(f"{key}.sha256", f"{digest}  {src.name}\n".encode(), "text/plain")
    # Pointer last: a half-finished upload never becomes "latest".
    store.put(f"{_prefix()}/{POINTER}", f"{key}\n".encode(), "text/plain")
    print(f"backup uploaded: {key} ({src.stat().st_size} bytes, sha256 {digest})")
    return 0


def cmd_download(args) -> int:
    store = open_store()
    key = args.key or (store.get(f"{_prefix()}/{POINTER}") or b"").decode().strip()
    if not key:
        raise SystemExit("no LATEST backup pointer found")
    dest = Path(args.out)
    dest.parent.mkdir(parents=True, exist_ok=True)
    store.get(key, dest)
    expected = (store.get(f"{key}.sha256") or b"").decode().split()[0:1]
    actual = sha256_file(dest)
    if not expected or expected[0] != actual:
        raise SystemExit(f"sha256 mismatch for {key}: expected {expected}, got {actual}")
    day = key.rstrip("/").split("/")[-2]
    print(f"downloaded {key} -> {dest} (sha256 ok)")
    gh_out = os.getenv("GITHUB_OUTPUT")
    if gh_out:
        with open(gh_out, "a", encoding="utf-8") as fh:
            fh.write(f"key={key}\nbackup_date={day}\n")
    return 0


def select_for_deletion(days: list[date], today: date, keep_daily: int, keep_monthly: int) -> list[date]:
    """Days to delete: keep the newest *keep_daily* days and the first backup
    of each of the last *keep_monthly* months."""
    days = sorted(set(days))
    keep = set(days[-keep_daily:]) if keep_daily > 0 else set()
    cutoff = (today.replace(day=1) - timedelta(days=31 * max(keep_monthly - 1, 0))).replace(day=1)
    firsts: dict[tuple[int, int], date] = {}
    for d in days:
        firsts.setdefault((d.year, d.month), d)
    keep.update(d for d in firsts.values() if d >= cutoff)
    return [d for d in days if d not in keep]


def cmd_prune(args) -> int:
    store = open_store()
    keys = store.list_keys(_prefix() + "/")
    if keys is None:
        print("::warning::prune needs S3-style R2 credentials; skipped. Add an R2 lifecycle rule instead.")
        return 0
    by_day: dict[date, list[str]] = {}
    for key in keys:
        parts = key[len(_prefix()) + 1 :].split("/")
        if len(parts) < 2:
            continue
        try:
            day = date.fromisoformat(parts[0])
        except ValueError:
            continue
        by_day.setdefault(day, []).append(key)
    doomed = select_for_deletion(list(by_day), datetime.now(timezone.utc).date(), args.keep_daily, args.keep_monthly)
    for day in doomed:
        for key in by_day[day]:
            store.delete(key)
            print(f"pruned {key}")
    print(f"prune done: {len(doomed)} day(s) removed, {len(by_day) - len(doomed)} kept")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    sub = parser.add_subparsers(dest="cmd", required=True)
    up = sub.add_parser("upload")
    up.add_argument("file")
    up.add_argument("--date", help="YYYY-MM-DD folder (default: today UTC)")
    down = sub.add_parser("download")
    down.add_argument("--out", required=True)
    down.add_argument("--key", help="explicit object key (default: LATEST pointer)")
    pr = sub.add_parser("prune")
    pr.add_argument("--keep-daily", type=int, default=30)
    pr.add_argument("--keep-monthly", type=int, default=12)
    args = parser.parse_args(argv)
    return {"upload": cmd_upload, "download": cmd_download, "prune": cmd_prune}[args.cmd](args)


if __name__ == "__main__":
    sys.exit(main())
