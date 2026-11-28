/**
 * Price check geometry for the listing page: where this ad's asking price sits
 * among the real ads it was compared with.
 *
 * Pure numbers in, positions out (no React), so the maths is unit-tested and
 * the bar can never imply more than the data supports:
 *   - fewer than MIN_COMPS comparable ads  -> no spread (the page says so);
 *   - the typical range is the middle half (25th to 75th percentile) of the
 *     comparable asking prices, never min-max, so one mistyped ad can't widen it.
 */
import type { CarListing } from "@/types/car";
import { isReasonableListingPrice } from "@/lib/formatting";

/** A range drawn from fewer ads than this would be decoration, not evidence. */
export const MIN_COMPS = 3;

export type CompPoint = {
  id: number;
  price: number;
  /** Position on the bar, 0–100. */
  pos: number;
  listing: CarListing;
};

export type PriceSpread = {
  /** Bar ends (comparable prices, the ad and the fair price, plus a little air). */
  lo: number;
  hi: number;
  /** Middle half of the comparable asking prices. */
  typicalLo: number;
  typicalHi: number;
  askingPos: number;
  fairPos: number | null;
  typicalLoPos: number;
  typicalHiPos: number;
  comps: CompPoint[];
};

/** Linear-interpolated percentile of an ascending array (p in 0–1). */
export function percentile(sorted: readonly number[], p: number): number {
  if (!sorted.length) return NaN;
  if (sorted.length === 1) return sorted[0];
  const rank = Math.min(1, Math.max(0, p)) * (sorted.length - 1);
  const lower = Math.floor(rank);
  const upper = Math.ceil(rank);
  return sorted[lower] + (sorted[upper] - sorted[lower]) * (rank - lower);
}

/** What we know about the ad being checked, so it is never compared with itself. */
export type SelfRef = {
  id?: number | string | null;
  price?: number | null;
  year?: number | null;
  mileage?: number | null;
  district?: string | null;
};

/**
 * The same car posted on another site shows up in the "similar" set with a new
 * id. Counting it as an independent comparable pulls the range toward this
 * ad's own price, so a conservative match drops it: same year, price within
 * 0.5 %, and either mileage within 2 % or (when mileage is missing) the same
 * district. Anything less certain stays in: a wrong drop costs a data point,
 * a wrong keep costs honesty.
 */
export function isLikelyRepost(self: SelfRef, comp: CarListing): boolean {
  const price = Number(comp.price_lkr);
  const own = Number(self.price);
  if (!(own > 0) || !Number.isFinite(price)) return false;
  if (!self.year || Number(comp.year) !== Number(self.year)) return false;
  if (Math.abs(price - own) / own > 0.005) return false;
  const a = Number(self.mileage);
  const b = Number(comp.mileage_km);
  if (a > 0 && b > 0) return Math.abs(a - b) / Math.max(a, b) <= 0.02;
  const d1 = String(self.district ?? "").trim().toLowerCase();
  const d2 = String(comp.district ?? "").trim().toLowerCase();
  return d1 !== "" && d1 === d2;
}

/** Comparable ads that can honestly be drawn: a real price, not the ad itself, not its repost. */
export function usableComps(comps: readonly CarListing[], self?: SelfRef): CarListing[] {
  return comps.filter((c) => {
    if (self?.id != null && String(c.id) === String(self.id)) return false;
    if (!isReasonableListingPrice(Number(c.price_lkr))) return false;
    return !(self && isLikelyRepost(self, c));
  });
}

export function buildPriceSpread(input: {
  askingLkr: number;
  fairLkr: number | null;
  comps: readonly CarListing[];
  self?: SelfRef;
}): PriceSpread | null {
  const { askingLkr, fairLkr } = input;
  if (!Number.isFinite(askingLkr) || askingLkr <= 0) return null;
  const usable = usableComps(input.comps, input.self ? { price: askingLkr, ...input.self } : undefined);
  if (usable.length < MIN_COMPS) return null;

  const prices = usable.map((c) => Number(c.price_lkr)).sort((a, b) => a - b);
  const typicalLo = percentile(prices, 0.25);
  const typicalHi = percentile(prices, 0.75);

  const all = [...prices, askingLkr, ...(fairLkr && fairLkr > 0 ? [fairLkr] : [])];
  const min = Math.min(...all);
  const max = Math.max(...all);
  // A little air so the end dots don't sit on the bar's edge; a flat set gets ±5 %.
  const pad = (max - min) * 0.06 || max * 0.05;
  const lo = min - pad;
  const hi = max + pad;
  const span = hi - lo;
  const pos = (value: number) => Math.round(Math.min(100, Math.max(0, ((value - lo) / span) * 100)) * 10) / 10;

  return {
    lo,
    hi,
    typicalLo,
    typicalHi,
    askingPos: pos(askingLkr),
    fairPos: fairLkr && fairLkr > 0 ? pos(fairLkr) : null,
    typicalLoPos: pos(typicalLo),
    typicalHiPos: pos(typicalHi),
    comps: usable.map((c) => ({ id: Number(c.id), price: Number(c.price_lkr), pos: pos(Number(c.price_lkr)), listing: c })),
  };
}

/** The `n` comparable ads closest in price to this one (what a buyer would cross-shop). */
export function closestComps(
  askingLkr: number,
  comps: readonly CarListing[],
  n = 5,
  self?: SelfRef,
): Array<{ listing: CarListing; price: number; diffLkr: number }> {
  return usableComps(comps, self ? { price: askingLkr, ...self } : undefined)
    .map((listing) => {
      const price = Number(listing.price_lkr);
      return { listing, price, diffLkr: price - askingLkr };
    })
    .sort((a, b) => Math.abs(a.diffLkr) - Math.abs(b.diffLkr))
    .slice(0, n);
}
