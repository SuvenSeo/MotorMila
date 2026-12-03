import { useMemo, useRef } from "react";
import { useQuery } from "@tanstack/react-query";
import { m, useReducedMotion, useScroll, useSpring, useTransform } from "motion/react";
import { Link } from "react-router-dom";
import { ArrowUpRight } from "lucide-react";
import { getListings, formatPrice } from "@/services/api";
import { QUERY_STALE } from "@/lib/queryPolicy";
import { getListingImageList } from "@/lib/listingImage";
import { silhouetteFor } from "@/lib/vehicleSilhouette";
import { VehicleThumbnail } from "@/components/VehicleThumbnail";
import { formatSourceName } from "@/lib/sourceAttribution";
import { useAppPreferences } from "@/lib/appPreferences";
import type { CarListing } from "@/types/car";
import { cn } from "@/lib/utils";

const percentile = (sorted: number[], p: number) => {
  if (!sorted.length) return 0;
  const idx = (sorted.length - 1) * p;
  const lo = Math.floor(idx);
  const hi = Math.ceil(idx);
  return sorted[lo] + (sorted[hi] - sorted[lo]) * (idx - lo);
};

type Band = { min: number; max: number; p10: number; median: number; p90: number; count: number };

/**
 * One real ad, read against the market it belongs to.
 *
 * The band comes from actual comparable ads — same make and model, priced —
 * not from a modelled range, so every number on screen can be checked by
 * opening the ads themselves. When there is nothing to compare, the section
 * does not render at all.
 */
export function VerdictStage({ seed, enabled }: { seed: CarListing | null; enabled: boolean }) {
  const { t } = useAppPreferences();
  const reduced = useReducedMotion();
  const trackRef = useRef<HTMLDivElement>(null);
  const sceneRef = useRef<HTMLElement>(null);
  /* The section is taller than the viewport on desktop, so the price check is
     pinned while you scroll and the comparison draws itself as you go: the
     photograph unmasks, the band grows, the sample asks fade in, then the
     asking price lands on the axis. */
  const { scrollYProgress } = useScroll({ target: sceneRef, offset: ["start start", "end end"] });
  const draw = useSpring(scrollYProgress, { stiffness: 120, damping: 26, mass: 0.4 });
  const photoClip = useTransform(draw, [0.0, 0.3], ["inset(0 0 58% 0)", "inset(0 0 0% 0)"]);
  const bandScale = useTransform(draw, [0.12, 0.5], [0, 1]);
  const dotsOpacity = useTransform(draw, [0.3, 0.62], [0, 1]);
  const readOpacity = useTransform(draw, [0.52, 0.7], [0, 1]);

  const comparablesQuery = useQuery({
    queryKey: ["verdict-comparables", seed?.make, seed?.model],
    enabled: Boolean(enabled && seed?.make && seed?.model),
    staleTime: QUERY_STALE.hub,
    retry: 0,
    queryFn: async () => {
      const { listings } = await getListings({
        make: seed!.make,
        model: seed!.model,
        sort: "best_match",
        page: 1,
      } as never);
      return listings;
    },
  });

  const band: Band | null = useMemo(() => {
    const priced = (comparablesQuery.data ?? [])
      .map((l) => Number(l.price_lkr))
      .filter((p) => Number.isFinite(p) && p > 250_000)
      .sort((a, b) => a - b);
    if (priced.length < 4) return null;
    return {
      min: priced[0],
      max: priced[priced.length - 1],
      p10: percentile(priced, 0.1),
      median: percentile(priced, 0.5),
      p90: percentile(priced, 0.9),
      count: priced.length,
    };
  }, [comparablesQuery.data]);

  const price = Number(seed?.price_lkr ?? 0);
  const pct = (value: number) => Math.min(100, Math.max(0, value));
  const pos = band ? pct(((price - band.min) / Math.max(1, band.max - band.min)) * 100) : 50;

  // Hooks stay above the early return; `pos` is safe because it falls back to
  // the middle of the axis when there is nothing to plot yet.
  // The asking price never travels across the axis (that would show a false
  // price); it arrives where it belongs and settles 8px into place.
  const markerOpacity = useTransform(draw, [0.44, 0.6], [0, 1]);
  const markerY = useTransform(draw, [0.44, 0.62], [10, 0]);

  // The section itself always renders, so the scroll target is attached from
  // the first mount; only the panel waits for a listing to plot.
  const ready = Boolean(enabled && seed && Number.isFinite(price) && price > 0);
  const photo = seed && ready ? getListingImageList(seed)[0] : undefined;
  const medianPos = band ? pct(((band.median - band.min) / Math.max(1, band.max - band.min)) * 100) : 50;
  const p10Pos = band ? pct(((band.p10 - band.min) / Math.max(1, band.max - band.min)) * 100) : 25;
  const p90Pos = band ? pct(((band.p90 - band.min) / Math.max(1, band.max - band.min)) * 100) : 75;
  const deltaPct = band ? ((price - band.median) / band.median) * 100 : 0;
  const stance = deltaPct <= -4 ? "below" : deltaPct >= 4 ? "above" : "within";

  return (
    <section ref={sceneRef} className="sr-section sr-verdict sr-verdict--scene" aria-labelledby="sr-verdict-title">
      <div className="sr-verdict__sticky">
      <div className="sr-shell">
        {ready && seed ? (
        <div className="sr-verdict__grid">
          <div className="sr-verdict__media">
            {photo ? (
            <m.div className="sr-verdict__frame" style={reduced ? undefined : { clipPath: photoClip }}>
              <VehicleThumbnail
                src={photo ?? null}
                listingId={seed.id}
                alt={`${seed.make} ${seed.model} listed on ${formatSourceName(seed.source)}`}
                source={seed.source}
                silhouette={silhouetteFor({ vehicle_category: seed.vehicle_category, body_type: seed.body_type })}
                className="sr-verdict__img"
                placeholderClassName="sr-verdict__img"
              />
              <span className="sr-verdict__chip">
                <span className="sr-pulse" aria-hidden />
                {t("showroom.verdict.liveAd", "Live ad")}
              </span>
              <span className="sr-verdict__source">
                {formatSourceName(seed.source)} · {seed.district || "Sri Lanka"}
              </span>
            </m.div>
            ) : (
              /* No photo in our copy of the ad: say where the photos live
                 instead of dressing a stand-in silhouette as this car. */
              <div className="sr-verdict__rail">
                <p className="sr-eyebrow sr-verdict__rail-eyebrow">
                  {t("showroom.verdict.specEyebrow", "The ad")}
                </p>
                <dl>
                  <div>
                    <dt>{t("showroom.verdict.source", "Source")}</dt>
                    <dd>{formatSourceName(seed.source)}</dd>
                  </div>
                  <div>
                    <dt>{t("showroom.verdict.district", "District")}</dt>
                    <dd>{seed.district || "Sri Lanka"}</dd>
                  </div>
                  <div>
                    <dt>{t("showroom.verdict.photos", "Photos")}</dt>
                    <dd>{t("showroom.verdict.onSource", "On the original ad")}</dd>
                  </div>
                </dl>
                {seed.url || seed.external_url || seed.detail_url ? (
                  <a
                    className="sr-link-arrow"
                    href={seed.external_url || seed.url || seed.detail_url}
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                    {t("showroom.verdict.seeOnSource", "See it on {source}", { source: formatSourceName(seed.source) })}
                    <ArrowUpRight aria-hidden className="h-3.5 w-3.5" />
                  </a>
                ) : null}
              </div>
            )}
            <dl className="sr-verdict__facts">
              <div>
                <dt>{t("showroom.verdict.asking", "Asking")}</dt>
                <dd>{formatPrice(price)}</dd>
              </div>
              <div>
                <dt>{t("showroom.verdict.year", "Year")}</dt>
                <dd>{seed.year || "—"}</dd>
              </div>
              <div>
                <dt>{t("showroom.verdict.mileage", "Mileage")}</dt>
                <dd>{seed.mileage_km ? `${Math.round(seed.mileage_km).toLocaleString()} km` : "—"}</dd>
              </div>
            </dl>
          </div>

          <div className="sr-verdict__panel">
            <p className="sr-eyebrow sr-verdict__eyebrow">
              <span className="sr-section-head__num">01</span>
              {t("showroom.verdict.eyebrow", "The price check")}
            </p>
            <h2 id="sr-verdict-title" className="sr-verdict__title">
              {seed.year ? `${seed.year} ` : ""}{seed.make} {seed.model}
              <span className="sr-verdict__title-sub">
                {t("showroom.verdict.comparedWith", "against {n} priced ads of the same model", {
                  n: band ? band.count : "comparable",
                })}
              </span>
            </h2>

            <div className="sr-gauge" ref={trackRef} data-stance={stance}>
              <div className="sr-gauge__row">
                <m.span
                  className="sr-gauge__band"
                  style={{
                    left: `${p10Pos}%`,
                    width: `${Math.max(2, p90Pos - p10Pos)}%`,
                    ...(reduced ? {} : { scaleX: bandScale }),
                  }}
                />
                <m.span style={reduced ? undefined : { opacity: dotsOpacity }} className="sr-gauge__samples">
                {(comparablesQuery.data ?? [])
                  .filter((l) => Number(l.price_lkr) > 0 && band)
                  .slice(0, 60)
                  .map((l) => (
                    <span
                      key={l.id}
                      className="sr-gauge__sample"
                      style={{ left: `${pct(((Number(l.price_lkr) - band!.min) / Math.max(1, band!.max - band!.min)) * 100)}%` }}
                    />
                  ))}
                </m.span>
                <span className="sr-gauge__median" style={{ left: `${medianPos}%` }} />
                <m.span
                  className="sr-gauge__marker"
                  style={
                    reduced
                      ? { left: `${pos}%` }
                      : { left: `${pos}%`, opacity: markerOpacity, y: markerY }
                  }
                >
                  <span className="sr-gauge__marker-cap">{formatPrice(price)}</span>
                  <span className="sr-gauge__marker-stem" />
                  <span className="sr-gauge__marker-dot" />
                </m.span>
                <span className="sr-gauge__axis-label sr-gauge__axis-label--min">
                  {band ? formatPrice(band.min) : ""}
                </span>
                <span className="sr-gauge__axis-label sr-gauge__axis-label--median" style={{ left: `${medianPos}%` }}>
                  {t("showroom.verdict.median", "Median")} {band ? formatPrice(band.median) : ""}
                </span>
                <span className="sr-gauge__axis-label sr-gauge__axis-label--max">
                  {band ? formatPrice(band.max) : ""}
                </span>
              </div>
            </div>

            <m.div className="sr-verdict__read" style={reduced ? undefined : { opacity: readOpacity }}>
              <div className="sr-verdict__read-item">
                <span className="sr-verdict__read-label">{t("showroom.verdict.position", "Position")} · {t("showroom.verdict.scaleMid", "Comparable asking prices")}</span>
                <span className={cn("sr-verdict__read-value", `is-${stance}`)}>
                  {band
                    ? stance === "below"
                      ? t("showroom.verdict.below", "{p}% under the median", { p: Math.abs(deltaPct).toFixed(0) })
                      : stance === "above"
                        ? t("showroom.verdict.above", "{p}% over the median", { p: deltaPct.toFixed(0) })
                        : t("showroom.verdict.inline", "In line with the median")
                    : t("showroom.verdict.awaiting", "Gathering comparables")}
                </span>
              </div>
              {photo ? (
                <Link to={`/listing/${seed.id}`} className="sr-link-arrow">
                  {t("showroom.verdict.open", "Open the ad")}
                  <ArrowUpRight aria-hidden className="h-3.5 w-3.5" />
                </Link>
              ) : null}
            </m.div>
          </div>
        </div>
        ) : null}
      </div>
      </div>
    </section>
  );
}
