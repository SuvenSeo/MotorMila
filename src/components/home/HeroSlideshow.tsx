import { memo, useEffect, useRef, useState } from "react";
import { ArrowRight } from "lucide-react";
import type { DistrictPrice } from "@/types/car";
import { formatPrice } from "@/services/api";
import { useAppPreferences } from "@/lib/appPreferences";
import { useReducedMotionOrLowData } from "@/lib/motion";
import { cn } from "@/lib/utils";
import colombo from "../../../assets/hero/hero-colombo.webp";
import colomboSm from "../../../assets/hero/hero-colombo-sm.webp";
import kandy from "../../../assets/hero/hero-kandy.webp";
import kandySm from "../../../assets/hero/hero-kandy-sm.webp";
import galle from "../../../assets/hero/hero-galle.webp";
import galleSm from "../../../assets/hero/hero-galle-sm.webp";
import gampaha from "../../../assets/hero/hero-gampaha.webp";
import gampahaSm from "../../../assets/hero/hero-gampaha-sm.webp";

/**
 * The home hero's photographs: one scene per district, in the order the
 * market is biggest. Replace a photo by overwriting its file in
 * assets/hero/ (same name, plus the -sm copy) — see docs/design/IMAGE_PROMPTS.md.
 */
const SLIDES = [
  { key: "colombo", district: "Colombo", src: colombo, srcSm: colomboSm, position: "62% 60%" },
  { key: "kandy", district: "Kandy", src: kandy, srcSm: kandySm, position: "68% 55%" },
  { key: "galle", district: "Galle", src: galle, srcSm: galleSm, position: "70% 55%" },
  { key: "gampaha", district: "Gampaha", src: gampaha, srcSm: gampahaSm, position: "74% 60%" },
] as const;

const SLIDE_MS = 7000;
/** Later slides start loading this long after the first photo has painted. */
const DEFER_REST_MS = 1200;

function usePageVisible(): boolean {
  const [visible, setVisible] = useState(() => typeof document === "undefined" || document.visibilityState !== "hidden");
  useEffect(() => {
    const on = () => setVisible(document.visibilityState !== "hidden");
    document.addEventListener("visibilitychange", on);
    return () => document.removeEventListener("visibilitychange", on);
  }, []);
  return visible;
}

/**
 * Full-bleed photo slideshow behind the home hero, captioned with each
 * district's live market (ads, median asking price, most-listed model).
 * Crossfades every 7 s with a slow push-in; pauses off screen, in a hidden
 * tab, and stays on the first photo under reduced motion / low data.
 * Only the first photo loads up front (it is the LCP image); the rest load
 * a moment after it paints.
 */
export const HeroSlideshow = memo(function HeroSlideshow({
  districts,
  onPickDistrict,
}: {
  districts: DistrictPrice[];
  onPickDistrict: (district: string) => void;
}) {
  const { t } = useAppPreferences();
  const still = useReducedMotionOrLowData();
  const visible = usePageVisible();
  const rootRef = useRef<HTMLDivElement>(null);
  const [inView, setInView] = useState(true);
  const [index, setIndex] = useState(0);
  const [restReady, setRestReady] = useState(false);
  const [firstPainted, setFirstPainted] = useState(false);

  useEffect(() => {
    const el = rootRef.current;
    if (!el || typeof IntersectionObserver === "undefined") return;
    const io = new IntersectionObserver(([e]) => setInView(e.isIntersecting), { threshold: 0.15 });
    io.observe(el);
    return () => io.disconnect();
  }, []);

  useEffect(() => {
    if (!firstPainted || still) return;
    const id = window.setTimeout(() => setRestReady(true), DEFER_REST_MS);
    return () => window.clearTimeout(id);
  }, [firstPainted, still]);

  const running = restReady && !still && visible && inView;
  useEffect(() => {
    if (!running) return;
    const id = window.setTimeout(() => setIndex((i) => (i + 1) % SLIDES.length), SLIDE_MS);
    return () => window.clearTimeout(id);
  }, [running, index]);

  const slide = SLIDES[index];
  const stats = districts.find((d) => d.district.toLowerCase() === slide.district.toLowerCase());
  const median = Number(stats?.median_price ?? 0);

  return (
    <div ref={rootRef} className="hero-show" data-running={running ? "true" : undefined}>
      <div aria-hidden className="hero-show__frames">
        {SLIDES.map((s, i) =>
          i === 0 || restReady ? (
            <img
              key={s.key}
              src={s.src}
              srcSet={`${s.srcSm} 960w, ${s.src} 1600w`}
              sizes="100vw"
              alt=""
              decoding="async"
              {...{ fetchpriority: i === 0 ? "high" : "low" }}
              loading={i === 0 ? "eager" : "lazy"}
              onLoad={i === 0 ? () => setFirstPainted(true) : undefined}
              className={cn("hero-show__img", i === index && "hero-show__img--on")}
              style={{ objectPosition: s.position }}
            />
          ) : null,
        )}
      </div>
      <div aria-hidden className="hero-show__scrim" />

      <div className="hero-show__caption">
        <button type="button" className="hero-show__place" onClick={() => onPickDistrict(slide.district)} key={slide.key}>
          <span className="hero-show__district">{slide.district}</span>
          {stats ? (
            <span className="hero-show__stats num">
              {t("home.slide.ads", "{n} vehicles", { n: Number(stats.listing_count).toLocaleString() })}
              {median > 0 ? ` · ${t("home.slide.median", "median {price}", { price: formatPrice(median) })}` : ""}
              {stats.top_model ? ` · ${t("home.slide.top", "most listed: {model}", { model: `${stats.top_make ?? ""} ${stats.top_model}`.trim() })}` : ""}
            </span>
          ) : null}
          <span className="hero-show__cta">
            {t("home.slide.cta", "See vehicles in {district}", { district: slide.district })}
            <ArrowRight aria-hidden className="h-3.5 w-3.5" />
          </span>
        </button>
        {!still ? (
          <div className="hero-show__dots" role="group" aria-label={t("home.slide.choose", "Choose a district photo")}>
            {SLIDES.map((s, i) => (
              <button
                key={s.key}
                type="button"
                className="hero-show__dot"
                data-on={i === index ? "true" : undefined}
                aria-pressed={i === index}
                aria-label={s.district}
                onClick={() => {
                  setRestReady(true);
                  setIndex(i);
                }}
              >
                <span className="hero-show__dot-fill" />
              </button>
            ))}
          </div>
        ) : null}
      </div>
    </div>
  );
});
