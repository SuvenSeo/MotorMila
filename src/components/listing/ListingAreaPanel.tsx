import { useEffect, useMemo, useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { ArrowUpRight } from "lucide-react";
import { LaneDistricts } from "@/components/trends/LaneDistricts";
import { useAppPreferences } from "@/lib/appPreferences";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { computeModelSellSpeed, type ModelSellSpeed } from "@/lib/modelSellSpeed";
import { getSnapshotModelComps } from "@/services/api";
import type { MakeModelInsight } from "@/types/car";

/** A district's average only means something with at least this many ads. */
const MIN_ADS = 5;
/** Ad-age figures need enough dated ads to mean anything. */
const MIN_AGE_SAMPLE_MODEL = 8;
const MIN_AGE_SAMPLE_DISTRICT = 5;

/**
 * Area: how this model is priced where this ad is, against the whole country,
 * then every district it is listed in with this ad's district marked.
 *
 * The comparison is for this make and model only; a district's all-vehicle
 * median would mix in motorbikes and vans and say nothing about this car.
 */
export function ListingAreaPanel({
  make,
  model,
  district,
  children,
}: {
  make: string;
  model: string;
  district: string | null;
  /** Extra cards that belong with the area (the listing's map). */
  children?: ReactNode;
}) {
  const { t } = useAppPreferences();
  const [insight, setInsight] = useState<MakeModelInsight | null>(null);
  const lane = `${make} ${model}`;

  // How fast the model turns over: the median age of its live ads, nationally and
  // in this district. Ad age, not confirmed sales: asking-price ads only leave
  // when sold or withdrawn, so a young median means quick turnover.
  const [speed, setSpeed] = useState<{ all: ModelSellSpeed | null; local: ModelSellSpeed | null } | null>(null);
  useEffect(() => {
    let alive = true;
    getSnapshotModelComps(make, model, { allowFullCatalog: false })
      .then((rows) => {
        if (!alive) return;
        const inDistrict = district ? rows.filter((r) => String(r.district ?? "").toLowerCase() === district.toLowerCase()) : [];
        setSpeed({
          all: computeModelSellSpeed(rows, { minSample: MIN_AGE_SAMPLE_MODEL }),
          local: district ? computeModelSellSpeed(inDistrict, { minSample: MIN_AGE_SAMPLE_DISTRICT }) : null,
        });
      })
      .catch(() => alive && setSpeed(null));
    return () => {
      alive = false;
    };
  }, [make, model, district]);

  const local = useMemo(() => {
    if (!insight || !district) return null;
    const row = insight.top_districts.find((d) => d.district.toLowerCase() === district.toLowerCase());
    const overall = Number(insight.avg_price_lkr);
    const avg = Number(row?.avg_price_lkr);
    if (!row || row.count < MIN_ADS || !(overall > 0) || !(avg > 0)) return null;
    return { count: row.count, avg, overall, pct: ((avg - overall) / overall) * 100 };
  }, [insight, district]);

  const pct = local ? Math.round(Math.abs(local.pct)) : 0;
  const sentence = !local
    ? null
    : pct < 1
      ? t("listing.area.same", "In {district}, {lane} asking prices average {avg}, in line with the Sri Lanka average of {overall}.", {
          district,
          lane,
          avg: formatPriceLkrMillions(local.avg),
          overall: formatPriceLkrMillions(local.overall),
        })
      : local.pct < 0
        ? t("listing.area.below", "In {district}, {lane} asking prices average {avg}, {pct}% below the Sri Lanka average of {overall}.", {
            district,
            lane,
            avg: formatPriceLkrMillions(local.avg),
            pct,
            overall: formatPriceLkrMillions(local.overall),
          })
        : t("listing.area.above", "In {district}, {lane} asking prices average {avg}, {pct}% above the Sri Lanka average of {overall}.", {
            district,
            lane,
            avg: formatPriceLkrMillions(local.avg),
            pct,
            overall: formatPriceLkrMillions(local.overall),
          });

  return (
    <div className="space-y-5">
      {sentence ? (
        <p className="lp-check__headline lp-area__sentence">{sentence}</p>
      ) : district ? (
        <p className="text-footnote leading-relaxed text-muted-foreground">
          {t("listing.area.thin", "Fewer than {n} {lane} ads in {district}, too few for a fair local average.", { n: MIN_ADS, lane, district })}
        </p>
      ) : (
        <p className="text-footnote leading-relaxed text-muted-foreground">
          {t("listing.area.noDistrict", "This ad doesn't say which district the car is in.")}
        </p>
      )}

      {speed && (speed.all || speed.local) ? (
        <div className="lp-card p-5">
          <h3 className="lp-subhead">{t("listing.area.speed", "How quickly it turns over")}</h3>
          <dl className="lp-facts !mt-3 !border-t-0 !pt-0">
            {speed.local && district ? (
              <div>
                <dt>{t("listing.area.speedLocal", "In {district}", { district })}</dt>
                <dd className="num">{t("listing.area.speedDays", "Half posted in the last {days} days", { days: Math.max(1, speed.local.medianAgeDays) })}</dd>
              </div>
            ) : null}
            {speed.all ? (
              <div>
                <dt>{t("listing.area.speedAll", "Across Sri Lanka")}</dt>
                <dd className="num">{t("listing.area.speedDays", "Half posted in the last {days} days", { days: Math.max(1, speed.all.medianAgeDays) })}</dd>
              </div>
            ) : null}
          </dl>
          <p className="mt-3 text-caption leading-relaxed text-muted-foreground">
            {t("listing.area.speedNote", "Based on the age of live ads for this model, not confirmed sales. A young median usually means cars are selling quickly.")}
          </p>
        </div>
      ) : null}

      <div className="lp-card p-3 sm:p-4">
        <LaneDistricts make={make} model={model} current={district} onLoaded={setInsight} />
      </div>

      {district ? (
        <Link to={`/locations/${encodeURIComponent(district.toLowerCase())}`} className="lp-inline-link">
          {t("listing.area.open", "See cars for sale in {district}", { district })} <ArrowUpRight aria-hidden className="h-3.5 w-3.5" />
        </Link>
      ) : null}

      {children}
    </div>
  );
}
