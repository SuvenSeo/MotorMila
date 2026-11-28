import { useEffect, useMemo, useState } from "react";
import { getPriceIndex } from "@/services/api";
import type { PriceIndex, PriceIndexPoint } from "@/types/car";
import { Skeleton } from "@/components/ui/skeleton";
import { useAppPreferences } from "@/lib/appPreferences";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { cn } from "@/lib/utils";
import "@/styles/trends.css";

function monthName(period: string | null | undefined): string {
  const [y, m] = String(period ?? "").split("-").map(Number);
  if (!Number.isFinite(y) || !(m >= 1 && m <= 12)) return String(period ?? "");
  return new Date(y, m - 1, 1).toLocaleDateString("en-GB", { month: "short", year: "numeric" });
}

/** Tiny index line (SVG path, no chart library), scaled to its own range. */
function IndexLine({ points }: { points: PriceIndexPoint[] }) {
  const d = useMemo(() => {
    const vals = points.map((p) => p.index_value);
    if (vals.length < 2) return null;
    const lo = Math.min(...vals);
    const hi = Math.max(...vals);
    const span = hi - lo || 1;
    return vals
      .map((v, i) => `${i ? "L" : "M"}${((i / (vals.length - 1)) * 100).toFixed(2)},${(4 + (1 - (v - lo) / span) * 32).toFixed(2)}`)
      .join(" ");
  }, [points]);
  if (!d) return null;
  return (
    <svg aria-hidden viewBox="0 0 100 40" preserveAspectRatio="none" className="tr-index__line">
      <path d={d} fill="none" vectorEffect="non-scaling-stroke" />
    </svg>
  );
}

function Change({ pct }: { pct: number | null | undefined }) {
  if (pct == null || !Number.isFinite(pct)) return <span className="tr-change" data-tone="flat">—</span>;
  const tone = Math.abs(pct) < 0.05 ? "flat" : pct > 0 ? "up" : "down";
  return (
    <span className="tr-change num" data-tone={tone}>
      {pct > 0 ? "+" : ""}
      {pct.toFixed(1)}%
    </span>
  );
}

/**
 * The whole-market view: MotorMila's price index (median asking price of
 * every car, base month = 100) and the same index for each major make, with
 * the make on screen picked out.
 */
export function MarketIndex({ make }: { make: string }) {
  const { t } = useAppPreferences();
  const [data, setData] = useState<PriceIndex | null>(null);
  const [state, setState] = useState<"loading" | "ready" | "error">("loading");

  useEffect(() => {
    let cancelled = false;
    getPriceIndex()
      .then((d) => {
        if (cancelled) return;
        setData(d);
        setState(d?.points?.length ? "ready" : "error");
      })
      .catch(() => {
        if (!cancelled) setState("error");
      });
    return () => {
      cancelled = true;
    };
  }, []);

  if (state === "loading") return <Skeleton shape="chart" className="h-56" />;
  if (state === "error" || !data) {
    return <p className="tr-note">{t("trends.market.unavailable", "The market index isn't available right now.")}</p>;
  }

  const latest = data.points[data.points.length - 1];
  const segments = Object.entries(data.segments ?? {})
    .filter(([, pts]) => pts?.length)
    .sort(([a], [b]) => (a === make ? -1 : b === make ? 1 : a.localeCompare(b)));

  return (
    <div className="tr-index">
      <div className="tr-index__lead">
        <p className="tr-index__label">{t("trends.market.index", "MotorMila price index")}</p>
        <p className="tr-index__value num">{latest.index_value.toFixed(1)}</p>
        <p className="tr-index__meta">
          <Change pct={latest.mom_change_pct} /> {t("trends.market.vsLast", "vs last month")}
          {latest.median_price_lkr ? (
            <>
              {" · "}
              {t("trends.market.median", "median {price}", { price: formatPriceLkrMillions(latest.median_price_lkr) })}
            </>
          ) : null}
        </p>
        <IndexLine points={data.points} />
        <p className="tr-index__base">
          {t("trends.market.base", "Base {base} = 100. Latest month: {latest}.", { base: monthName(data.base_period), latest: monthName(latest.period) })}
        </p>
      </div>
      {segments.length ? (
        <ul className="tr-index__makes" aria-label={t("trends.market.byMake", "Index by make")}>
          {segments.map(([name, pts]) => {
            const last = pts[pts.length - 1];
            return (
              <li key={name} className={cn("tr-index__make", name === make && "is-current")}>
                <span className="tr-index__make-name">{name}</span>
                <span className="tr-index__make-value num">{last.index_value.toFixed(1)}</span>
                <Change pct={last.mom_change_pct} />
                <IndexLine points={pts} />
              </li>
            );
          })}
        </ul>
      ) : null}
    </div>
  );
}
