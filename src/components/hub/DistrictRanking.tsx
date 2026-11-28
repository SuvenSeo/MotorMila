import { useMemo } from "react";
import { Link } from "react-router-dom";
import { useAppPreferences } from "@/lib/appPreferences";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { slugifyHubSegment } from "@/lib/makeNormalization";
import type { MakeModelDistrictEntry } from "@/types/car";
import "@/styles/trends.css";

/** A district needs this many ads before its average counts as "lowest". */
const MIN_ADS_FOR_LOWEST = 5;

/**
 * Districts ranked by ads, with a bar for each one's share of the busiest
 * district, its average asking price, and a tag on the lowest average (only
 * among districts with enough ads to mean something). `current` marks the
 * district a listing sits in. Shared by the make, model and listing pages.
 */
export function DistrictRanking({
  rows,
  current,
  label,
  limit = 8,
}: {
  rows: MakeModelDistrictEntry[];
  current?: string | null;
  label: string;
  limit?: number;
}) {
  const { t } = useAppPreferences();
  const view = useMemo(() => {
    const list = rows
      .filter((d) => d.district && d.count > 0)
      .sort((a, b) => b.count - a.count)
      .slice(0, limit);
    const max = Math.max(1, ...list.map((d) => d.count));
    const eligible = list.filter((d) => d.count >= MIN_ADS_FOR_LOWEST && d.avg_price_lkr);
    const lowest =
      eligible.length > 1 ? eligible.reduce((a, b) => (Number(b.avg_price_lkr) < Number(a.avg_price_lkr) ? b : a)) : null;
    return { list, max, lowest: lowest?.district ?? null };
  }, [rows, limit]);

  if (!view.list.length) return null;
  const isCurrent = (d: string) => Boolean(current) && d.toLowerCase() === String(current).toLowerCase();

  return (
    <ol className="tr-districts" aria-label={label}>
      {view.list.map((d, i) => (
        <li key={d.district}>
          <Link
            to={`/locations/${encodeURIComponent(slugifyHubSegment(d.district))}`}
            className="tr-district"
            aria-current={isCurrent(d.district) ? "true" : undefined}
          >
            <span className="tr-district__rank num">{i + 1}</span>
            <span className="tr-district__name">
              {d.district}
              {isCurrent(d.district) ? <span className="tr-district__here">{t("trends.districts.here", "This ad")}</span> : null}
              {view.lowest === d.district ? <span className="tr-district__tag">{t("trends.districts.lowest", "Lowest average")}</span> : null}
            </span>
            <span className="tr-district__bar" aria-hidden>
              <span style={{ inlineSize: `${Math.max(4, (d.count / view.max) * 100)}%` }} />
            </span>
            <span className="tr-district__ads num">{t("trends.districts.ads", "{n} ads", { n: d.count.toLocaleString("en-US") })}</span>
            <span className="tr-district__price num">{d.avg_price_lkr ? formatPriceLkrMillions(d.avg_price_lkr) : "—"}</span>
          </Link>
        </li>
      ))}
    </ol>
  );
}
