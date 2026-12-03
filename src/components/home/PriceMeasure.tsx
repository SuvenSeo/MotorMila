import { memo, useEffect, useMemo, useRef, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { ArrowRight, ArrowUpRight } from "lucide-react";
import { Link } from "react-router-dom";
import { formatPrice, getListingPriceSample, getListings } from "@/services/api";
import { QUERY_STALE } from "@/lib/queryPolicy";
import { useAppPreferences } from "@/lib/appPreferences";
import { useReducedMotionOrLowData } from "@/lib/motion";
import { summarizeFmv } from "@/lib/fmv";
import { getListingImageList } from "@/lib/listingImage";
import { slugifyHubSegment } from "@/lib/makeNormalization";
import { formatSourceName } from "@/lib/sourceAttribution";
import type { CarListing, FilterState } from "@/types/car";
import "@/styles/price-measure.css";

/**
 * The price check, performed by the scroll.
 *
 * The page's one scroll moment: a pinned stage where one real asking price is
 * placed inside the live distribution of the ads that compete with it. The
 * columns are the actual asking prices sampled for that make and model; the
 * band is the middle half of them; the needle is the ad you can open. Every
 * number is computed from the same sample the plot draws, so the arithmetic is
 * visible rather than asserted.
 *
 * Stages are driven by a single rAF loop that only runs while the section is
 * on screen (see patterns/engine.md in the Scrolltide skill). The needle is the
 * only property written per frame; the beats are discrete data-step switches
 * so the rest is timed CSS. Reduced motion / low data renders the final state
 * with no scroll mapping.
 */

const MAX_BUCKETS = 28;
const MIN_BUCKETS = 14;
/** How much scroll the pin holds: one screen of travel on desktop. */
const PIN_VH_DESKTOP = 200;

const quantile = (sorted: number[], q: number): number => {
  if (!sorted.length) return 0;
  const pos = (sorted.length - 1) * q;
  const base = Math.floor(pos);
  const rest = pos - base;
  return sorted[base + 1] !== undefined ? sorted[base] + rest * (sorted[base + 1] - sorted[base]) : sorted[base];
};

const clamp01 = (v: number) => Math.min(1, Math.max(0, v));
const rangeOf = (v: number, a: number, b: number) => clamp01((v - a) / (b - a));
const easeOutCubic = (t: number) => 1 - (1 - t) ** 3;

type MeasureView = {
  subject: CarListing;
  count: number;
  total: number;
  columns: { h: number }[];
  lo: number;
  hi: number;
  median: number;
  ask: number;
  xAsk: number;
  xMedian: number;
  xBandStart: number;
  xBandWidth: number;
  delta: number;
  verdictLabel: string | null;
  band: "below" | "fair" | "above" | null;
};

function buildView(subject: CarListing, prices: number[], total: number): MeasureView | null {
  const ask = Number(subject.price_lkr);
  if (!Number.isFinite(ask) || ask <= 0) return null;
  const clean = prices.filter((p) => Number.isFinite(p) && p >= 100_000).sort((a, b) => a - b);
  if (clean.length < 8) return null;

  const all = [...clean, ask].sort((a, b) => a - b);
  const low = quantile(all, 0.02);
  const high = quantile(all, 0.98);
  const pad = Math.max((high - low) * 0.04, 50_000);
  const lo = Math.max(0, low - pad);
  const hi = high + pad;
  const span = hi - lo || 1;

  // Fewer bins when the sample is small, so 20 ads still read as a distribution.
  const buckets = Math.max(MIN_BUCKETS, Math.min(MAX_BUCKETS, Math.round(clean.length * 0.7)));
  const counts = new Array(buckets).fill(0);
  clean.forEach((p) => {
    const idx = Math.min(buckets - 1, Math.floor(((p - lo) / span) * buckets));
    if (idx >= 0) counts[idx] += 1;
  });
  const peak = Math.max(...counts, 1);
  const columns = counts.map((n) => ({ h: n === 0 ? 0 : 0.14 + 0.86 * Math.sqrt(n / peak) }));

  const median = quantile(clean, 0.5);
  const p25 = quantile(clean, 0.25);
  const p75 = quantile(clean, 0.75);
  const summary = summarizeFmv(ask, median);
  const x = (v: number) => clamp01((v - lo) / span);

  return {
    subject,
    count: clean.length,
    total: Math.max(total, clean.length),
    columns,
    lo,
    hi,
    median,
    ask,
    xAsk: clamp01(x(ask)),
    xMedian: x(median),
    xBandStart: x(p25),
    xBandWidth: Math.max(0.02, x(p75) - x(p25)),
    delta: ask - median,
    verdictLabel: summary?.shortLabel ?? null,
    band: summary?.band ?? null,
  };
}

export const PriceMeasure = memo(function PriceMeasure() {
  const { t } = useAppPreferences();
  const still = useReducedMotionOrLowData();
  const sectionRef = useRef<HTMLElement>(null);
  const needleRef = useRef<HTMLDivElement>(null);
  const [step, setStep] = useState(still ? 3 : 0);

  const subjectQuery = useQuery({
    queryKey: ["price-measure-subject"],
    queryFn: async () => {
      const { listings } = await getListings({ sort: "best_match", page: 1, vehicle_category: "cars" });
      return listings.find((l) => Number(l.price_lkr) > 0 && getListingImageList(l).length > 0) ?? null;
    },
    staleTime: QUERY_STALE.hub,
    retry: 0,
  });

  const subject = subjectQuery.data ?? null;
  const make = subject?.make ?? "";
  const model = subject?.model ?? "";

  const sampleQuery = useQuery({
    queryKey: ["price-measure-sample", make, model],
    enabled: Boolean(make && model),
    queryFn: () =>
      getListingPriceSample(
        {
          make,
          model,
          sort: "newest",
          page: 1,
          vehicle_category: (subject?.vehicle_category || "cars") as FilterState["vehicle_category"],
        },
        100,
      ),
    staleTime: QUERY_STALE.hub,
    retry: 0,
  });

  const view = useMemo(
    () => (subject && sampleQuery.data ? buildView(subject, sampleQuery.data.prices, sampleQuery.data.total) : null),
    [subject, sampleQuery.data],
  );

  useEffect(() => {
    const el = sectionRef.current;
    const needle = needleRef.current;
    if (!el || !needle || !view || still) return;

    let raf = 0;
    let onScreen = false;
    let last = -1;
    let stepNow = -1;

    const frame = () => {
      raf = 0;
      if (!onScreen) return;
      const rect = el.getBoundingClientRect();
      const travel = Math.max(1, rect.height - window.innerHeight);
      const p = clamp01(-rect.top / travel);

      // 0.16 the band and the median · 0.52 the verdict. The columns draw in
      // on arrival (a timed entrance), so the stage never opens on an empty plot.
      const next = p >= 0.52 ? 3 : p >= 0.16 ? 2 : p >= 0.08 ? 1 : 0;
      if (next !== stepNow) {
        stepNow = next;
        setStep(next);
      }

      if (Math.abs(p - last) > 0.0005) {
        last = p;
        // The needle starts on the typical price and travels to this ad's
        // asking price: the distance it covers is the gap the verdict names.
        const travelIn = easeOutCubic(rangeOf(p, 0.12, 0.46));
        const x = view.xMedian + (view.xAsk - view.xMedian) * travelIn;
        needle.style.setProperty("--x", String(x));
        needle.style.opacity = String(rangeOf(p, 0.04, 0.12));
      }
      raf = requestAnimationFrame(frame);
    };

    const kick = () => {
      if (!raf && onScreen) raf = requestAnimationFrame(frame);
    };

    const io = new IntersectionObserver(
      ([entry]) => {
        onScreen = entry.isIntersecting;
        if (onScreen) kick();
      },
      { rootMargin: "10% 0px" },
    );
    io.observe(el);
    window.addEventListener("scroll", kick, { passive: true });
    window.addEventListener("resize", kick);
    kick();

    return () => {
      io.disconnect();
      window.removeEventListener("scroll", kick);
      window.removeEventListener("resize", kick);
      if (raf) cancelAnimationFrame(raf);
    };
  }, [view, still]);

  if (!view) return null;

  const { subject: ad, count, total, columns, median, ask, delta, verdictLabel, band } = view;
  const modelPath = `/cars/${encodeURIComponent(slugifyHubSegment(ad.make))}/${encodeURIComponent(slugifyHubSegment(ad.model))}`;
  const photo = getListingImageList(ad)[0];
  const below = delta < 0;
  const verdictTone = band === "below" ? "good" : band === "above" ? "high" : "fair";

  return (
    <section
      ref={sectionRef}
      className="measure"
      data-step={still ? 3 : step}
      data-still={still ? "true" : undefined}
      aria-labelledby="measure-title"
      style={{ ["--measure-pin" as string]: `${PIN_VH_DESKTOP}svh` }}
    >
      <div className="measure__pin">
        <div className="measure__inner">
          <header className="measure__head">
            <p className="measure__eyebrow">{t("home.measure.eyebrow", "The price check")}</p>
            <h2 id="measure-title" className="measure__title">
              {t("home.measure.titleLead", "One asking price,")}{" "}
              <span className="measure__title-accent">{t("home.measure.titleAccent", "against the market.")}</span>
            </h2>
            <p className="measure__readout num">
              {ad.make} {ad.model}
              <span aria-hidden> · </span>
              {t("home.measure.readoutModel", "{n} live ads of this model", { n: total.toLocaleString() })}
            </p>
          </header>

          <div className="measure__body">
            <article className="measure__ad">
              {photo ? (
                <img
                  className="measure__ad-photo"
                  src={photo}
                  alt={`${ad.make} ${ad.model} ${ad.year ?? ""}`.trim()}
                  loading="lazy"
                  decoding="async"
                />
              ) : null}
              <div className="measure__ad-body">
                <p className="measure__ad-name">
                  {ad.make} {ad.model}
                  {ad.year ? <span className="measure__ad-year num"> {ad.year}</span> : null}
                </p>
                <p className="measure__ad-meta">
                  {[ad.district, formatSourceName(ad.source)].filter(Boolean).join(" · ")}
                </p>
                <p className="measure__ad-price num">{formatPrice(ask)}</p>
                <p className="measure__ad-label">{t("home.measure.asking", "Asking price")}</p>
              </div>
            </article>

            <figure className="measure__plot">
              <div className="measure__cols" aria-hidden>
                {columns.map((col, i) => (
                  <span
                    key={i}
                    className="measure__col"
                    style={{ height: `${col.h * 100}%`, animationDelay: `${Math.min(i * 14, 260)}ms` }}
                  />
                ))}
              </div>
              <div className="measure__band" aria-hidden style={{ left: `${view.xBandStart * 100}%`, width: `${view.xBandWidth * 100}%` }} />
              <div className="measure__median" aria-hidden style={{ left: `${view.xMedian * 100}%` }} />
              <span className="measure__median-label num" style={{ left: `${view.xMedian * 100}%` }}>
                {t("home.measure.typical", "typical {price}", { price: formatPrice(median) })}
              </span>
              <div ref={needleRef} className="measure__needle" aria-hidden style={{ ["--x" as string]: view.xAsk }}>
                <span className="measure__needle-dot" />
                <span className="measure__needle-price num">{formatPrice(ask)}</span>
              </div>

              <div className="measure__axis num" aria-hidden>
                <span>{formatPrice(view.lo)}</span>
                <span>{formatPrice(view.hi)}</span>
              </div>

              <figcaption className="measure__caption">
                <span className="measure__legend measure__legend--col">
                  {count < total
                    ? t("home.measure.legendCompsSampled", "{n} of {total} ads, by asking price", { n: count, total: total.toLocaleString() })
                    : t("home.measure.legendComps", "{n} ads, by asking price", { n: count })}
                </span>
                <span className="measure__legend measure__legend--band">
                  {t("home.measure.legendBand", "middle half of the market")}
                </span>
              </figcaption>
            </figure>
          </div>

          <div className="measure__foot">
            <p className="measure__verdict" data-tone={verdictTone}>
              {verdictLabel ? (
                <>
                  <strong>{verdictLabel}</strong>
                  <span className="measure__verdict-delta num">
                    {t("home.measure.delta", "{price} {side} the typical asking price", {
                      price: formatPrice(Math.abs(delta)),
                      side: below ? t("home.measure.below", "below") : t("home.measure.above", "above"),
                    })}
                  </span>
                </>
              ) : (
                <>
                  {t("home.measure.gap", "This ad asks {price} {side} the typical asking price.", {
                    price: formatPrice(Math.abs(delta)),
                    side: below ? t("home.measure.below", "below") : t("home.measure.above", "above"),
                  })}
                </>
              )}
            </p>
            <div className="measure__actions">
              <Link className="measure__cta" to={`/listing/${ad.id}`}>
                {t("home.measure.open", "Open this ad")}
                <ArrowUpRight aria-hidden className="h-4 w-4" />
              </Link>
              <Link className="measure__cta measure__cta--quiet" to={modelPath}>
                {t("home.measure.allModel", "All {make} {model} ads", { make: ad.make, model: ad.model })}
                <ArrowRight aria-hidden className="h-4 w-4" />
              </Link>
            </div>
            <div className="measure__progress" aria-hidden>
              {[0, 1, 2, 3].map((i) => (
                <span key={i} data-on={i <= (still ? 3 : step) ? "true" : undefined} />
              ))}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
});
