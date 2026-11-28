import { describe, expect, it } from "vitest";
import type { CarListing } from "@/types/car";
import { MIN_COMPS, buildPriceSpread, closestComps, isLikelyRepost, percentile, usableComps } from "@/lib/priceCheck";

const ad = (id: number, price: number | null, extra: Record<string, unknown> = {}): CarListing =>
  ({ id, price_lkr: price, ...extra } as unknown as CarListing);

describe("percentile", () => {
  it("interpolates between neighbours", () => {
    expect(percentile([10, 20, 30, 40], 0.5)).toBe(25);
    expect(percentile([10, 20, 30, 40], 0)).toBe(10);
    expect(percentile([10, 20, 30, 40], 1)).toBe(40);
  });
  it("handles one value and none", () => {
    expect(percentile([7], 0.25)).toBe(7);
    expect(percentile([], 0.5)).toBeNaN();
  });
});

describe("usableComps", () => {
  it("drops the ad itself and unpriced or implausible rows", () => {
    const rows = [ad(1, 8_000_000), ad(2, null), ad(3, 12), ad(4, 9_000_000)];
    expect(usableComps(rows, { id: 1 }).map((c) => c.id)).toEqual([4]);
  });
});

describe("buildPriceSpread", () => {
  const comps = [ad(1, 7_000_000), ad(2, 7_500_000), ad(3, 8_000_000), ad(4, 8_500_000), ad(5, 9_000_000)];

  it("refuses to draw a range from too few ads", () => {
    expect(MIN_COMPS).toBe(3);
    expect(buildPriceSpread({ askingLkr: 8_000_000, fairLkr: 8_000_000, comps: comps.slice(0, 2) })).toBeNull();
  });

  it("refuses without a usable asking price", () => {
    expect(buildPriceSpread({ askingLkr: 0, fairLkr: null, comps })).toBeNull();
  });

  it("uses the middle half as the typical range, not min-max", () => {
    const spread = buildPriceSpread({ askingLkr: 8_000_000, fairLkr: 8_000_000, comps })!;
    expect(spread.typicalLo).toBe(7_500_000);
    expect(spread.typicalHi).toBe(8_500_000);
  });

  it("keeps every position on the bar and orders them by price", () => {
    const spread = buildPriceSpread({ askingLkr: 6_000_000, fairLkr: 8_000_000, comps })!;
    for (const p of [spread.askingPos, spread.fairPos!, spread.typicalLoPos, spread.typicalHiPos, ...spread.comps.map((c) => c.pos)]) {
      expect(p).toBeGreaterThanOrEqual(0);
      expect(p).toBeLessThanOrEqual(100);
    }
    expect(spread.askingPos).toBeLessThan(spread.fairPos!);
    expect(spread.typicalLoPos).toBeLessThan(spread.typicalHiPos);
  });

  it("widens the bar to hold an ad far outside its comparables", () => {
    const spread = buildPriceSpread({ askingLkr: 20_000_000, fairLkr: 8_000_000, comps })!;
    expect(spread.hi).toBeGreaterThan(20_000_000);
    expect(spread.askingPos).toBeGreaterThan(90);
  });

  it("copes with identical prices", () => {
    const flat = [ad(1, 5_000_000), ad(2, 5_000_000), ad(3, 5_000_000)];
    const spread = buildPriceSpread({ askingLkr: 5_000_000, fairLkr: null, comps: flat })!;
    expect(spread.fairPos).toBeNull();
    expect(spread.askingPos).toBeCloseTo(50, 0);
  });

  it("excludes the ad itself from its own comparables", () => {
    const withSelf = [...comps, ad(99, 8_000_000)];
    const spread = buildPriceSpread({ askingLkr: 8_000_000, fairLkr: null, comps: withSelf, self: { id: 99 } })!;
    expect(spread.comps.map((c) => c.id)).not.toContain(99);
  });
});

describe("isLikelyRepost", () => {
  const self = { price: 8_250_000, year: 2019, mileage: 91_000, district: "Colombo" };

  it("catches the same car posted again on another site", () => {
    expect(isLikelyRepost(self, ad(7, 8_250_000, { year: 2019, mileage_km: 91_000, district: "Colombo" }))).toBe(true);
    expect(isLikelyRepost(self, ad(7, 8_270_000, { year: 2019, mileage_km: 90_500, district: "Kandy" }))).toBe(true);
  });

  it("keeps a same-price car with clearly different mileage", () => {
    expect(isLikelyRepost(self, ad(7, 8_250_000, { year: 2019, mileage_km: 60_000, district: "Colombo" }))).toBe(false);
  });

  it("keeps a different year or a different price", () => {
    expect(isLikelyRepost(self, ad(7, 8_250_000, { year: 2018, mileage_km: 91_000 }))).toBe(false);
    expect(isLikelyRepost(self, ad(7, 8_500_000, { year: 2019, mileage_km: 91_000 }))).toBe(false);
  });

  it("falls back to the district when mileage is missing, and stays when it can't tell", () => {
    expect(isLikelyRepost({ ...self, mileage: null }, ad(7, 8_250_000, { year: 2019, mileage_km: null, district: "colombo" }))).toBe(true);
    expect(isLikelyRepost({ ...self, mileage: null, district: null }, ad(7, 8_250_000, { year: 2019, mileage_km: null }))).toBe(false);
  });

  it("is dropped from the spread so it can't pull the range toward the ad", () => {
    const repost = ad(50, 8_250_000, { year: 2019, mileage_km: 91_000, district: "Colombo" });
    const others = [ad(1, 7_000_000, { year: 2019 }), ad(2, 7_500_000, { year: 2019 }), ad(3, 9_000_000, { year: 2019 })];
    const spread = buildPriceSpread({ askingLkr: 8_250_000, fairLkr: null, comps: [...others, repost], self: { year: 2019, mileage: 91_000, district: "Colombo" } })!;
    expect(spread.comps.map((c) => c.id)).toEqual([1, 2, 3]);
  });
});

describe("closestComps", () => {
  it("returns the nearest prices first with the signed gap", () => {
    const rows = [ad(1, 7_000_000), ad(2, 8_100_000), ad(3, 9_000_000)];
    const out = closestComps(8_000_000, rows, 2);
    expect(out.map((r) => r.listing.id)).toEqual([2, 1]);
    expect(out[0].diffLkr).toBe(100_000);
    expect(out[1].diffLkr).toBe(-1_000_000);
  });
});
