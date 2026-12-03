import { afterEach, describe, expect, it, vi } from "vitest";

// Regression test for the Dec 3 detail-page swap: the live API and the
// snapshot index are built from different databases whose numeric ids
// overlap, so the same id can name two different vehicles.
// Live 598938 = Toyota Taisor (ikman, Rs 10,300,000); snapshot 598938 =
// Micro Panda (riyasewana, Rs 3,995,000). The detail page painted the card's
// Taisor and then overwrote it with the snapshot Panda.
const taisor = {
  id: 598938,
  source: "ikman",
  source_id: "/en/ad/toyota-taisor-2026-for-sale-kandy-3",
  url: "https://ikman.lk/en/ad/toyota-taisor-2026-for-sale-kandy-3",
  detail_url: "https://ikman.lk/en/ad/toyota-taisor-2026-for-sale-kandy-3",
  title: "Toyota Taisor 2026",
  make: "Toyota",
  model: "Taisor",
  year: 2026,
  price_lkr: 10300000,
  district: "Kandy",
  first_seen_at: "2026-12-03T04:19:00Z",
};
const panda = {
  id: 598938,
  source: "riyasewana",
  source_id: "/buy/micro-panda-cross-sale-kurunegala-12418625",
  url: "https://riyasewana.com/buy/micro-panda-cross-sale-kurunegala-12418625",
  title: "Micro PANDA CROSS LC 1.0 Car",
  make: "Micro",
  model: "Panda",
  year: 2018,
  price_lkr: 3995000,
  district: "Kurunegala",
  first_seen_at: "2026-10-01T09:25:33Z",
};

function stubFetch({ liveStatus = 200 }: { liveStatus?: number } = {}) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input);
    const ok = (body: unknown) =>
      ({ ok: true, status: 200, statusText: "OK", json: async () => body, text: async () => JSON.stringify(body) }) as Response;
    const notFound = () =>
      ({ ok: false, status: 404, statusText: "Not Found", json: async () => ({}), text: async () => "" }) as unknown as Response;
    if (url.includes("/snapshots/latest/idx/manifest.json")) {
      return ok({ version: 1, shard_size: 250, listing_count: 2 });
    }
    if (url.includes("/snapshots/latest/idx/listings/2395.json")) {
      return ok({ items: [panda] });
    }
    if (url.includes("/snapshots/latest/price-sparklines.json")) {
      return ok({ sparklines: { "598938": [[3995000, "2026-10-01T09:25:33Z"]] } });
    }
    if (url.includes("/api/v1/listings/598938/similar")) {
      return ok([{ id: 7, make: "Toyota", model: "Taisor" }]);
    }
    if (url.includes("/api/v1/listings/598938/price-history")) {
      return ok({
        listing_id: 598938,
        points: [{ price_lkr: 10300000, scraped_at: "2026-12-03T04:19:00Z" }],
        first_price_lkr: 10300000,
        current_price_lkr: 10300000,
      });
    }
    if (url.includes("/api/v1/listings/598938")) {
      return liveStatus === 200 ? ok(taisor) : notFound();
    }
    return notFound();
  });
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

describe("listing detail identity (live vs snapshot id collision)", () => {
  afterEach(() => {
    vi.unstubAllEnvs();
    vi.unstubAllGlobals();
    vi.resetModules();
  });

  it("loads the detail from the live API, never the snapshot row under the same id", async () => {
    vi.stubEnv("VITE_SNAPSHOT_BASE_URL", "/snapshots/latest");
    vi.stubEnv("VITE_SNAPSHOT_ONLY", "false");
    const fetchMock = stubFetch();
    const api = await import("@/services/api");

    const listing = await api.getListing(598938);
    expect(listing).toMatchObject({ id: 598938, make: "Toyota", model: "Taisor", source: "ikman" });

    const urls = fetchMock.mock.calls.map((call) => String(call[0]));
    expect(urls.some((u) => u.includes("idx/listings/2395.json"))).toBe(false);
  });

  it("does not fall back to the snapshot row when live says 404", async () => {
    vi.stubEnv("VITE_SNAPSHOT_BASE_URL", "/snapshots/latest");
    vi.stubEnv("VITE_SNAPSHOT_ONLY", "false");
    const fetchMock = stubFetch({ liveStatus: 404 });
    const api = await import("@/services/api");

    await expect(api.getListing(598938)).rejects.toMatchObject({ status: 404 });

    const urls = fetchMock.mock.calls.map((call) => String(call[0]));
    expect(urls.some((u) => u.includes("idx/listings/2395.json"))).toBe(false);
  });

  it("treats the same numeric id on another source as a different ad", async () => {
    const api = await import("@/services/api");
    expect(api.isSameListingAd(taisor as never, panda as never)).toBe(false);
    expect(api.isSameListingAd(taisor as never, taisor as never)).toBe(true);
    expect(api.isSameListingAd(taisor as never, { ...taisor, source_id: "/en/ad/other" } as never)).toBe(false);
  });

  it("loads similar listings from the live API, not the snapshot model index", async () => {
    vi.stubEnv("VITE_SNAPSHOT_BASE_URL", "/snapshots/latest");
    vi.stubEnv("VITE_SNAPSHOT_ONLY", "false");
    stubFetch();
    const api = await import("@/services/api");

    const similar = await api.getSimilarListings(598938);
    expect(similar.map((row) => row.id)).toEqual([7]);
  });

  it("loads price history from the live API, not the snapshot sparkline", async () => {
    vi.stubEnv("VITE_SNAPSHOT_BASE_URL", "/snapshots/latest");
    vi.stubEnv("VITE_SNAPSHOT_ONLY", "false");
    stubFetch();
    const api = await import("@/services/api");

    const history = await api.getListingPriceHistory(598938);
    expect(history.first_price_lkr).toBe(10300000);
    expect(history.current_price_lkr).toBe(10300000);
  });
});
