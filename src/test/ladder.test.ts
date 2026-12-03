import { describe, expect, it } from "vitest";
import { buildLadder, MAX_LADDER_ROWS, MIN_LADDER_ROWS, type LadderRow } from "@/lib/ladder";

const row = (year: number, value: number, extra: Partial<LadderRow> = {}): LadderRow => ({
  key: String(year),
  label: String(year),
  value,
  ...extra,
});

describe("the year ladder", () => {
  it("states what a year of age is worth from the two ends of the ladder", () => {
    const ladder = buildLadder([row(2016, 7_000_000), row(2018, 9_000_000), row(2020, 11_000_000)]);
    expect(ladder).not.toBeNull();
    // Rs 4 Mn from 2020 back to 2016 is Rs 1 Mn a year.
    expect(ladder?.perYear).toBe(1_000_000);
    expect(ladder?.span).toBe(4);
    expect(ladder?.newestYear).toBe("2020");
    expect(ladder?.oldestYear).toBe("2016");
  });

  it("orders the rungs newest first and scales them to the widest", () => {
    const ladder = buildLadder([row(2016, 5_000_000), row(2020, 10_000_000), row(2018, 7_500_000)]);
    expect(ladder?.rungs.map((r) => Number(r.year))).toEqual([2020, 2018, 2016]);
    expect(ladder?.rungs[0].share).toBe(1);
    expect(ladder?.rungs[2].share).toBeCloseTo(0.5, 5);
  });

  it("says nothing when the sample cannot carry a trend", () => {
    expect(buildLadder([row(2019, 8_000_000)])).toBeNull();
    expect(buildLadder([row(2019, 8_000_000), row(2020, 9_000_000)])).toBeNull();
    expect(buildLadder([row(2019, 0), row(2020, 9_000_000), row(2018, 7_000_000)])).toBeNull();
    expect(buildLadder([])).toBeNull();
  });

  it("keeps the newest years and caps the rungs a pinned screen holds", () => {
    const rows = Array.from({ length: 15 }, (_, i) => row(2027 - i, 12_000_000 - i * 500_000));
    const ladder = buildLadder(rows);
    expect(ladder?.rungs).toHaveLength(MAX_LADDER_ROWS);
    expect(ladder?.rungs[0].year).toBe("2027");
    expect(ladder?.rungs[MAX_LADDER_ROWS - 1].year).toBe(String(2027 - (MAX_LADDER_ROWS - 1)));
  });

  it("marks a year with no ads as a gap rather than letting the years jump silently", () => {
    const ladder = buildLadder([row(2023, 12_000_000), row(2017, 7_000_000), row(2016, 6_500_000)]);
    expect(ladder?.contiguous).toBe(false);
    expect(ladder?.span).toBe(7);

    const tight = buildLadder([row(2020, 12_000_000), row(2019, 11_000_000), row(2018, 10_000_000)]);
    expect(tight?.contiguous).toBe(true);
  });

  it("handles a ladder shorter than the minimum without pretending", () => {
    const rows = [row(2020, 12_000_000), row(2019, 11_000_000), row(2018, 10_000_000)];
    expect(rows.length).toBe(MIN_LADDER_ROWS);
    expect(buildLadder(rows)?.rungs).toHaveLength(3);
  });
});
