import { useRef, type ReactNode } from "react";
import { m, useReducedMotion, useScroll, useTransform } from "motion/react";
import heroAvif from "../../../../assets/showroom/hero-night.avif";
import heroAvifSm from "../../../../assets/showroom/hero-night-sm.avif";
import heroWebp from "../../../../assets/showroom/hero-night.webp";
import heroWebpSm from "../../../../assets/showroom/hero-night-sm.webp";
import { cn } from "@/lib/utils";
import { SplitWords } from "@/components/motion/SplitWords";

export type HeroReadoutItem = { label: string; value: ReactNode; unit?: string };

/**
 * The showroom hero: one night plate, a giant editorial headline, and the live
 * market printed along the floor like an instrument readout.
 *
 * Motion is scroll-linked only on the stage (image drifts and grows, copy
 * lifts and fades), so the copy is never hidden behind an entrance animation
 * that a slow device might not reach. Everything is still without JS.
 */
export function ShowroomHero({
  eyebrow,
  lines,
  lede,
  readout,
  caption,
  children,
  className,
}: {
  eyebrow: ReactNode;
  /** Headline lines; `muted` sets the second half in the softer tone. */
  lines: { text: string; muted?: boolean }[];
  lede: ReactNode;
  readout: HeroReadoutItem[];
  caption?: ReactNode;
  children?: ReactNode;
  className?: string;
}) {
  const ref = useRef<HTMLElement>(null);
  const reduced = useReducedMotion();
  const { scrollYProgress } = useScroll({ target: ref, offset: ["start start", "end start"] });
  const imgY = useTransform(scrollYProgress, [0, 1], ["0%", "14%"]);
  const imgScale = useTransform(scrollYProgress, [0, 1], [1, 1.14]);
  const copyY = useTransform(scrollYProgress, [0, 1], [0, -90]);
  const copyOpacity = useTransform(scrollYProgress, [0, 0.72], [1, 0]);

  return (
    <section
      ref={ref}
      id="overview"
      data-nav-stage="photo"
      className={cn("sr-hero -mt-[var(--nav-offset)]", className)}
    >
      <div aria-hidden className="sr-hero__stage">
        <m.div
          className="sr-hero__media"
          style={reduced ? undefined : { y: imgY, scale: imgScale }}
        >
          <picture>
            <source type="image/avif" srcSet={`${heroAvifSm} 1280w, ${heroAvif} 2560w`} sizes="100vw" />
            <source type="image/webp" srcSet={`${heroWebpSm} 1280w, ${heroWebp} 2560w`} sizes="100vw" />
            <img
              src={heroWebp}
              alt=""
              width={2560}
              height={1440}
              {...{ fetchpriority: "high" }}
              decoding="async"
              className="sr-hero__img"
            />
          </picture>
        </m.div>
        <div className="sr-hero__veil" />
        <div className="sr-hero__grain" />
      </div>

      <div aria-hidden className="sr-hero__frame">
        <span className="sr-hero__tick sr-hero__tick--tl" />
        <span className="sr-hero__tick sr-hero__tick--tr" />
        <span className="sr-hero__tick sr-hero__tick--bl" />
        <span className="sr-hero__tick sr-hero__tick--br" />
      </div>

      <div className="sr-hero__inner">
        <div className="sr-hero__copy">
          <m.div className="sr-hero__head" style={reduced ? undefined : { y: copyY, opacity: copyOpacity }}>
            <p className="sr-eyebrow sr-hero__eyebrow">
              <span className="sr-pulse" aria-hidden />
              {eyebrow}
            </p>

            <h1 className="sr-hero__title">
              {lines.map((line, i) => (
                <span key={line.text} className={cn("sr-hero__line", line.muted && "sr-hero__line--muted")}>
                  <SplitWords
                    text={line.text}
                    play="mount"
                    delay={0.18 + i * 0.16}
                    stagger={0.055}
                    className="sr-hero__line-split"
                  />
                </span>
              ))}
            </h1>

            <p className="sr-hero__lede">{lede}</p>
          </m.div>

          <div className="sr-hero__finder">{children}</div>
        </div>
      </div>

      <div className="sr-hero__floor">
        <dl className="sr-readout">
          {readout.map((item) => (
            <div key={item.label} className="sr-readout__cell">
              <dt>{item.label}</dt>
              <dd>
                {item.value}
                {item.unit ? <span className="sr-readout__unit">{item.unit}</span> : null}
              </dd>
            </div>
          ))}
        </dl>
        <span className="sr-hero__feeds">{caption}</span>
      </div>
    </section>
  );
}
