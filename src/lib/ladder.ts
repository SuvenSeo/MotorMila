import { clamp01 } from "@/lib/scrollStage";

/**
 * The year ladder's arithmetic, kept pure so it can be asserted (src/test/ladder.test.ts)
 * and so the component only renders what the numbers say.
 *
 * Input is the hub's own by-year cross-section: one row per year of manufacture
 * with its median asking price. Output is what the pinned stage draws — rungs
 * scaled to the widest one, and the single figure the stage exists to state:
 * what a year of age is worth on this model.
 */

export type LadderRow = {
  key: string;
  label: string;
  value: number;
  note?: string;
  to?: string;
  highlight?: boolean;
  /** Ads behind this year's median, when the caller knows it. */
  ads?: number | null;
};

export type LadderRung = {
  year: string;
  value: number;
  /** Share of the widest rung, 0–1. */
  share: number;
  count: string | null;
  ads: number | null;
  to?: string;
  highlight: boolean;
};

export type Ladder = {
  rungs: LadderRung[];
  /** Average price drop per year of age, in LKR. Positive when older years ask less. */
  perYear: number;
  /** Years between the newest and oldest rung, which may exceed rungs.length − 1 when a year has no ads. */
  span: number;
  newestYear: string;
  oldestYear: string;
  /** The thinnest and fattest rung, so a phone can still say how much data there is. */
  adRange: { min: number; max: number } | null;
  /** Whether every year in the span has a rung. */
  contiguous: boolean;
};

/** Fewest years the ladder can state a trend from. Below this it renders nothing. */
export const MIN_LADDER_ROWS = 3;
/** Most rungs a pinned screen holds: about nine on a phone. */
export const MAX_LADDER_ROWS = 9;

export function buildLadder(rows: LadderRow[], maxRows: number = MAX_LADDER_ROWS): Ladder | null {
  const clean = rows
    .map((r) => ({ ...r, value: Number(r.value) }))
    .filter((r) => Number.isFinite(r.value) && r.value > 0)
    .sort((a, b) => Number(b.label) - Number(a.label))
    .slice(0, Math.max(MIN_LADDER_ROWS, maxRows));
  if (clean.length < MIN_LADDER_ROWS) return null;

  const newest = clean[0];
  const oldest = clean[clean.length - 1];
  const span = Number(newest.label) - Number(oldest.label);
  if (!Number.isFinite(span) || span <= 0) return null;

  const max = Math.max(...clean.map((r) => r.value));

  return {
    rungs: clean.map((r) => ({
      year: r.label,
      value: r.value,
      share: clamp01(r.value / max),
      count: r.note ?? null,
      ads: Number.isFinite(Number(r.ads)) ? Number(r.ads) : null,
      to: r.to,
      highlight: Boolean(r.highlight),
    })),
    perYear: (newest.value - oldest.value) / span,
    span,
    newestYear: newest.label,
    oldestYear: oldest.label,
    contiguous: clean.length === span + 1,
    adRange: (() => {
      const counts = clean
        .map((r) => Number(r.ads))
        .filter((n) => Number.isFinite(n) && n > 0);
      return counts.length ? { min: Math.min(...counts), max: Math.max(...counts) } : null;
    })(),
  };
}
