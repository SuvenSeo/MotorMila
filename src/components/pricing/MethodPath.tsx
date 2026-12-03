import { useCallback, useLayoutEffect, useMemo, useRef, useState, type CSSProperties } from "react";
import { useAppPreferences } from "@/lib/appPreferences";
import { useDockExtra } from "@/lib/dock";
import { methodPathCopy } from "@/lib/howWePrice";
import { useReducedMotionOrLowData } from "@/lib/motion";
import { pinProgress, rangeOf, smoothstep, useScrollStage } from "@/lib/scrollStage";
import "@/styles/method-path.css";

const LEGS = [
  { path: "M20 12 C20 43 48 62.5 100 62.5", start: 0.02, end: 0.30 },
  { path: "M100 62.5 C18 62.5 8 94 8 125 S30 187.5 100 187.5", start: 0.32, end: 0.60 },
  { path: "M100 187.5 C18 187.5 8 219 8 250 S30 312.5 100 312.5", start: 0.62, end: 0.90 },
] as const;

export function MethodPath({ total, sample }: { total: number | null; sample: number | null }) {
  const { t, localeTag } = useAppPreferences();
  const reduced = useReducedMotionOrLowData();
  const dockExtra = useDockExtra();
  const section = useRef<HTMLElement>(null);
  const viewportSpace = useRef<HTMLSpanElement>(null);
  const content = useRef<HTMLDivElement>(null);
  const [fits, setFits] = useState(true);
  const still = reduced || !fits;
  const marker = useRef<HTMLSpanElement>(null);
  const paths = useRef<SVGPathElement[]>([]);
  const lengths = useRef<number[]>([]);
  const captions = useRef<HTMLDivElement[]>([]);
  const counters = useRef<HTMLSpanElement[]>([]);
  const formatter = useMemo(() => new Intl.NumberFormat(localeTag), [localeTag]);
  const steps = methodPathCopy(t);
  const targets = [total ?? sample, sample, sample];

  useLayoutEffect(() => {
    if (reduced || !viewportSpace.current || !content.current) return;
    const space = viewportSpace.current;
    const inner = content.current;
    const measure = () => setFits(inner.offsetHeight <= space.offsetHeight);
    measure();
    const observer = typeof ResizeObserver === "undefined" ? null : new ResizeObserver(measure);
    observer?.observe(space);
    observer?.observe(inner);
    return () => observer?.disconnect();
  }, [reduced]);

  const render = useCallback((p: number) => {
    const values = [total ?? sample, sample, sample];
    const active = p >= LEGS[2].start ? 2 : p >= LEGS[1].start ? 1 : 0;

    LEGS.forEach(({ start, end }, i) => {
      const elapsed = rangeOf(p, start, end);
      const drawn = smoothstep(elapsed);
      const path = paths.current[i];
      if (!path) return;
      path.style.strokeDashoffset = String(1 - drawn);
      captions.current[i].style.opacity = String(smoothstep(rangeOf(elapsed, 0.48, 1)));

      const target = values[i];
      const counter = counters.current[i];
      const text = target === null || p < start ? "—" : formatter.format(Math.round(target * drawn));
      if (counter.textContent !== text) counter.textContent = text;

      if (i === active && marker.current) {
        const length = lengths.current[i] ?? (lengths.current[i] = path.getTotalLength());
        const point = path.getPointAtLength(length * drawn);
        marker.current.style.left = `${(point.x / 120) * 100}%`;
        marker.current.style.top = `${(point.y / 375) * 100}%`;
      }
    });
  }, [formatter, total, sample]);

  useLayoutEffect(() => {
    if (section.current) render(still ? 1 : pinProgress(section.current));
  }, [render, still]);
  useScrollStage(section, render, !still);

  return (
    <section
      ref={section}
      className="method-path"
      data-still={still || undefined}
      aria-labelledby="method-path-title"
      style={{ "--dock-extra": `${dockExtra}px` } as CSSProperties}
    >
      <span ref={viewportSpace} className="method-path__viewport-space" aria-hidden="true" />
      <div className="method-path__pin">
        <div ref={content} className="method-path__inner">
          <header className="min-w-0">
            <p className="pg-eyebrow">{t("hwp.eyebrow", "The method")}</p>
            <h2 id="method-path-title" className="pg-section__title mt-3 [text-wrap:balance]">
              {t("hwp.title", "How an ad becomes a price estimate")}
            </h2>
          </header>

          <div className="method-path__diagram">
            <div className="method-path__route" aria-hidden="true">
              <svg viewBox="0 0 120 375" preserveAspectRatio="none">
                <g className="method-path__ghost">
                  {LEGS.map(({ path }) => <path key={path} d={path} vectorEffect="non-scaling-stroke" />)}
                </g>
                <g className="method-path__ink">
                  {LEGS.map(({ path }, i) => (
                    <path
                      key={path}
                      ref={(el) => { if (el) paths.current[i] = el; }}
                      d={path}
                      pathLength="1"
                      strokeDasharray="1 1"
                    />
                  ))}
                </g>
              </svg>
              <span className="method-path__marker" ref={marker} />
            </div>

            <ol className="method-path__steps">
              {steps.map((step, i) => (
                <li key={i} className="method-path__step">
                  <div ref={(el) => { if (el) captions.current[i] = el; }}>
                    <h3 className="font-display text-title3 font-medium">{step.title}</h3>
                    <p className="mt-1 text-footnote leading-relaxed text-muted-foreground">{step.body}</p>
                  </div>
                  <p className="method-path__readout">
                    <span ref={(el) => { if (el) counters.current[i] = el; }} aria-hidden="true" className="num">
                      {targets[i] === null ? "—" : formatter.format(targets[i])}
                    </span>
                    <span className="sr-only">
                      {targets[i] === null ? t("hwp.countUnavailable", "Count unavailable") : formatter.format(targets[i])}
                    </span>
                    <span>{i === 0 && total === null && sample !== null ? t("hwp.collectFallbackCount", "Ads in the example") : step.label}</span>
                  </p>
                </li>
              ))}
            </ol>
          </div>
        </div>
      </div>
    </section>
  );
}
