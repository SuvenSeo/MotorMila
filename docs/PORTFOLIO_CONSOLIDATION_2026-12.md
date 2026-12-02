# Portfolio consolidation, December 2026

Audit date: 2026-12-02. Read-only audit of four repositories plus HTTP probes of
every live surface. Findings first, then the plan.

## 1. What is actually running

| Surface | Status | Data age |
|---|---|---|
| Motormila web (`motormila.pages.dev`) | Up | Snapshot rebuilt 2026-12-02 08:16Z, 227,051 listings |
| Motormila API (HF Space) | Degraded | `/listings`, `/listings/{id}`, `/search-suggestions`, `/stats/insights` return 500; aggregates answer |
| Lankawa (all pages and `/api/v1/*`) | Down | HTTP 402 `DEPLOYMENT_DISABLED` on the Vercel project |
| Octane web and API | Frozen | Prices dated 2026-06-30; AWS backend deleted |
| PropertyLK API and dashboards | Down | 503 after 37s; dashboard wired to a suspended AWS account |
| `motormila.lk`, `lankawa.lk`, `octane.lk` | Do not resolve | No custom domain exists |

Three of four platforms are offline or frozen while still rendering pages that
claim to be current. None of the three custom domains resolve, so all collected
search equity sits on vendor subdomains.

### The Motormila API 500s

Reproduced locally against today's official failover dump
(`merged-motormila.db.gz`, 523,219 `car_listings` rows) with current `main`:

```
/api/v1/listings?limit=1  -> 200
/api/v1/stats/insights    -> 200
```

The dump has all 42 model columns. Code and data are sound, so the production
500s are environmental: either the Space is serving a corrupt or truncated
failover file, or the hot engine is pointed at a Neon project whose transfer
quota is exhausted (the health probe `SELECT 1` succeeds while real queries do
not, which is exactly the quota signature already documented in
`db/sqlite_failover.py`).

## 2. Strategic conclusion

Do not build a fifth platform, and do not build on Lankawa's runtime.

- The all-in-one data portal is already occupied: harimila (vehicles and
  property, 192k listings), terminal.lk (macro, fuel, vehicles), pricemart
  (162k listings, CC BY 4.0 dataset, ~2.6k visits/month), priceindex,
  propertylens, wahanaya. Eight or more sites already aggregate asking prices.
- Lankawa cannot host a marketplace without being rebuilt: no user table, no
  listings table, no search index, no pagination, no write path, and a rendering
  model built for 1-hour to 1-day snapshots.
- Motormila is the only surface with current data and the only one with
  velocity: valuation engine, collector fleet, snapshot read tier, auth,
  billing, alerts, Android.

What is genuinely unowned is **realised (sold) prices** and **defensible
valuation for lending**. Neither can be scraped.

## 3. Target shape

Two artifacts, not one and not four.

1. **One surface**: Motormila web and Android, extended with property, fuel and
   the provenance contract.
2. **One data plane**: this FastAPI backend plus a single Postgres and the R2
   snapshot tier, serving the app and the public API.

Lankawa's shell does not survive as an application. Its source registry, its
freshness vocabulary and its trilingual strings do.

## 4. Per-asset disposition

| Asset | Call | Notes |
|---|---|---|
| `app/utils/fmv.py`, `deal_scores.py`, `price_verdict.py` | Keep | Ridge OLS, robust-median fallback, MIN_COMPS=5, ±25% agreement guard |
| `app/scrapers/*` plus circuit breaker and lifecycle | Keep | The expensive part to rebuild |
| Snapshot export plus R2 read tier | Keep | 227k listings served without database egress |
| Fuel revision history 1990 to 2026 (504 events, 5 fuels) | Keep | Exported 2026-12-02 to `~/.capy/work/octane-rescue/` |
| Octane `cpc.py` and news-consensus engine | Absorb | Move into the collector fleet |
| Lankawa source registry and freshness tiers | Absorb | Port the contract, not the app |
| PropertyLK `ikman_api.py`, `lpw_api.py`, `cleaner.py` | Absorb | Share the existing ikman rate limiter |
| Lankawa Next.js runtime | Retire | Redirect; do not port |
| Octane frontend, PropertyLK dashboard | Retire | Redirect from retained paths |
| PropertyLK orchestration (3 competing systems) | Retire | One path requires a human at a laptop for captchas |
| Octane alerts and digest | Retire | Dispatch has failed since August and has no export path |

## 5. Ninety-day plan

**Week 1, restore trust.** Restart the HF Space cleanly and force a fresh
failover download; confirm the Neon quota. Add a startup integrity check
(`PRAGMA quick_check` plus a `car_listings` count) so a bad dump fails loudly
instead of 500-ing per endpoint. Re-enable the Lankawa Vercel project only to
serve redirects.

**Weeks 2 to 4, absorb the dead verticals.** Move the CPC scraper and the
rescued history into the shared database (about one day). Port PropertyLK's
ikman and LankaPropertyWeb parsers into the collector fleet (about three weeks).
Publish district property price bands as a versioned file so no page depends on
a live property service.

**Weeks 4 to 8, carry the contract forward.** Port the source registry,
freshness tiers and methodology copy. Finish Sinhala and Tamil for vehicles and
property, where translation is currently near zero. Fix per-listing SEO: listing
pages ship the home page's title and description today.

**Weeks 8 to 13, start the moat.** Sign three to five dealer groups and two
licensed finance companies to feed closed prices. Publish a monthly used-vehicle
index with a methodology page. Sell the same numbers as a valuation feed.

## 6. Why lending is the commercial channel

CBSL Directions No. 03 of 2026 (issued 9 November 2026, effective 10 November)
require invoice-price based valuation for new and unregistered vehicles and warn
licensed finance companies about inflated invoices and loan-to-value breaches.
There are 32 licensed finance companies holding roughly LKR 1,838bn in assets,
with leasing at 44 percent of sector loans, served by about 105 authorised
valuers. A monthly model output that a valuer can sign, with drift alerts when a
book's collateral moves against the market, is a product with a compliance
deadline attached.

## 7. Open items that need a decision, not a commit

1. Pay or re-enable the Vercel project behind Lankawa and FoodLK.
2. Confirm whether the Neon transfer quota is exhausted, which determines
   whether the API 500s are a restart or a billing fix.
3. Choose one brand for the consolidated platform and redirect the others.
4. Decide on PropertyLK `docs/phase0/rti_letters_ready.md`, which contains a
   real identity number, home address, phone and email in a public repository.
   Removing the file does not remove it from history.
