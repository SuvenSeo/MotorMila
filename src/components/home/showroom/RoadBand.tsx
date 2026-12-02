import { useRef } from "react";
import { m, useReducedMotion, useScroll, useTransform } from "motion/react";
import roadAvif from "../../../../assets/showroom/road-dusk.avif";
import roadAvifSm from "../../../../assets/showroom/road-dusk-sm.avif";
import roadWebp from "../../../../assets/showroom/road-dusk.webp";
import roadWebpSm from "../../../../assets/showroom/road-dusk-sm.webp";
import { useAppPreferences } from "@/lib/appPreferences";
import { MaskLine } from "@/components/home/showroom/SrReveal";

/**
 * Editorial break: the local reality an import-led market creates. One
 * photograph (a road at blue hour, palms, a sedan heading away), one
 * statement, three facts that each have a page behind them.
 */
export function RoadBand() {
  const { t } = useAppPreferences();
  const reduced = useReducedMotion();
  const ref = useRef<HTMLElement>(null);
  const { scrollYProgress } = useScroll({ target: ref, offset: ["start end", "end start"] });
  const y = useTransform(scrollYProgress, [0, 1], ["-6%", "6%"]);

  const facts = [
    {
      k: t("showroom.road.fact1Key", "Duty"),
      v: t("showroom.road.fact1", "Import duty, surcharge and VAT often decide more of the price than the car does."),
    },
    {
      k: t("showroom.road.fact2Key", "Distance"),
      v: t("showroom.road.fact2", "The same model can ask more in one district than the next. The atlas shows where."),
    },
    {
      k: t("showroom.road.fact3Key", "Language"),
      v: t("showroom.road.fact3", "Ads arrive in Sinhala, Tamil and English. One search reads all three."),
    },
  ];

  return (
    <section ref={ref} className="sr-road" aria-labelledby="sr-road-title">
      <div aria-hidden className="sr-road__media">
        <m.picture style={reduced ? undefined : { y }}>
          <source type="image/avif" srcSet={`${roadAvifSm} 1200w, ${roadAvif} 2400w`} sizes="100vw" />
          <source type="image/webp" srcSet={`${roadWebpSm} 1200w, ${roadWebp} 2400w`} sizes="100vw" />
          <img src={roadWebp} alt="" width={2400} height={1350} loading="lazy" decoding="async" />
        </m.picture>
        <div className="sr-road__veil" />
        <div className="sr-section__grain" />
      </div>

      <div className="sr-shell sr-road__inner">
        <p className="sr-eyebrow sr-road__eyebrow">
          <span className="sr-pulse" aria-hidden />
          {t("showroom.road.eyebrow", "The local market")}
        </p>
        <h2 id="sr-road-title" className="sr-road__title">
          <MaskLine>{t("showroom.road.line1", "A car here is priced")}</MaskLine>
          <MaskLine className="sr-road__title-muted" delay={90}>
            {t("showroom.road.line2", "by the country, not the car.")}
          </MaskLine>
        </h2>

        <ul className="sr-road__facts">
          {facts.map((fact) => (
            <li key={fact.k}>
              <span className="sr-road__fact-key">{fact.k}</span>
              <span className="sr-road__fact-body">{fact.v}</span>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
}
