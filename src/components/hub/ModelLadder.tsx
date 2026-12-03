import { Fragment, memo, useEffect, useMemo, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { ArrowRight } from "lucide-react";
import { easeOutCubic, insetVar, rangeOf, useBottomOverlayInset, useScrollStage } from "@/lib/scrollStage";
import { buildLadder, type LadderRow } from "@/lib/ladder";
import { formatPrice } from "@/services/api";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { useMediaQuery } from "@/hooks/useMediaQuery";
import { useAppPreferences } from "@/lib/appPreferences";
import { useReducedMotionOrLowData } from "@/lib/motion";
import { HOW_WE_PRICE_PATH } from "@/lib/howWePrice";
import { cn } from "@/lib/utils";
import "@/styles/model-ladder.css";

/** How much scroll the pin holds: one screen of travel. */
const PIN_VH = 200;

/**
 * The year ladder — a model hub's one scroll moment.
 *
 * The hub's real question is not "what does a Prius cost" but "which year of
 * Prius should I buy", so the scroll walks down the years of manufacture: each
 * rung is a year's median asking price from the same cross-section the page's
 * By year section draws, the rail inks down the list, and the foot turns the
 * rungs into the one number that answers the question — what a year of age
 * costs on this model. Every figure is a median of real ads; with fewer than
 * three years on the ladder the stage renders nothing at all.
 *
 * One rAF loop runs while the stage is on screen and writes one property per
 * frame (the rail). The rungs and the answer are discrete data-step beats, so
 * everything else is timed CSS. Reduced motion renders the final state.
 */

export const ModelLadder = memo(function ModelLadder({
  make,
  model,
  rows,
  median,
  updatedLabel,
}: {
  make: string;
  model: string;
  rows: LadderRow[];
  median?: number | null;
  updatedLabel?: string | null;
}) {
  const { t } = useAppPreferences();
  const still = useReducedMotionOrLowData();
  const sectionRef = useRef<HTMLElement>(null);
  const railRef = useRef<HTMLSpanElement>(null);
  // A phone's pinned screen, minus the header, the section tabs and the dock,
  // holds six rungs. Nine fit from a tablet up.
  const isPhone = useMediaQuery("(max-width: 639px)");
  const built = useMemo(() => buildLadder(rows, isPhone ? 6 : undefined), [rows, isPhone]);
  const [step, setStep] = useState(still ? 3 : 0);
  const bottomInset = useBottomOverlayInset();

  // Report pages pin their section tabs under the nav; the stage has to start
  // below them or the tabs float over the heading. Measure, don't guess.
  const [tabsHeight, setTabsHeight] = useState(0);
  useEffect(() => {
    const tabs = document.querySelector<HTMLElement>(".pg-tabs-wrap");
    if (!tabs) return;
    const read = () => setTabsHeight(tabs.offsetHeight);
    read();
    const ro = typeof ResizeObserver === "undefined" ? null : new ResizeObserver(read);
    ro?.observe(tabs);
    return () => ro?.disconnect();
  }, []);

  useScrollStage(
    sectionRef,
    (p) => {
      const rail = railRef.current;
      if (rail) rail.style.transform = `scaleY(${easeOutCubic(rangeOf(p, 0.1, 0.66))})`;
      const next = p >= 0.62 ? 3 : p >= 0.34 ? 2 : p >= 0.06 ? 1 : 0;
      setStep((current) => (current === next ? current : next));
    },
    Boolean(built) && !still,
  );

  if (!built) return null;
  const { rungs, perYear, span, adRange } = built;
  const newest = rungs[0];
  const medianValue = Number(median);
  const headline = Number.isFinite(medianValue) && medianValue > 0 ? medianValue : newest.value;

  return (
    <section
      ref={sectionRef}
      className="ladder"
      data-step={still ? 3 : step}
      data-still={still ? "true" : undefined}
      aria-labelledby="ladder-title"
      style={{
        ["--ladder-pin" as string]: `${PIN_VH}svh`,
        ["--ladder-top" as string]: `${tabsHeight}px`,
        ["--stage-bottom" as string]: insetVar(bottomInset),
      }}
    >
      <div className="ladder__pin">
        <div className="ladder__inner">
          <header className="ladder__head">
            <p className="ladder__eyebrow">{t("hub.ladder.eyebrow", "The year ladder")}</p>
            <h2 id="ladder-title" className="ladder__title">
              {t("hub.ladder.titleLead", "What a year of age costs")}
              <span className="ladder__title-accent"> {t("hub.ladder.titleAccent", "on a {model}.", { model })}</span>
            </h2>
            <p className="ladder__readout num">
              {make} {model}
              {span > 0 ? (
                <>
                  <span aria-hidden className="ladder__sep">{" · "}</span>
                  {t("hub.ladder.readoutSpan", "{n} years apart", { n: span })}
                </>
              ) : null}
              <span aria-hidden className="ladder__sep">{" · "}</span>
              {t("hub.ladder.readoutMedian", "median {price}", { price: formatPrice(headline) })}
              {adRange ? (
                <>
                  <span aria-hidden className="ladder__sep">{" · "}</span>
                  {adRange.min === adRange.max
                    ? t("hub.ladder.readoutAdsOne", "{n} ads a year", { n: adRange.min.toLocaleString("en-US") })
                    : t("hub.ladder.readoutAds", "{min}–{max} ads a year", {
                        min: adRange.min.toLocaleString("en-US"),
                        max: adRange.max.toLocaleString("en-US"),
                      })}
                </>
              ) : null}
              {updatedLabel ? (
                <>
                  <span aria-hidden className="ladder__sep">{" · "}</span>
                  {updatedLabel}
                </>
              ) : null}
            </p>
          </header>

          <div className="ladder__body">
            <span aria-hidden className="ladder__rail">
              <span ref={railRef} className="ladder__rail-fill" />
            </span>

            <ol className="ladder__rungs">
              {rungs.map((rung, i) => {
                const previous = i > 0 ? Number(rungs[i - 1].year) : null;
                const skipped =
                  previous !== null && previous - Number(rung.year) > 1
                    ? `${Number(rung.year) + 1}\u2013${previous - 1}`
                    : null;
                const body = (
                  <>
                    <span className="ladder__year num">{rung.year}</span>
                    <span className="ladder__track" aria-hidden>
                      <span className="ladder__bar" style={{ ["--share" as string]: rung.share }} />
                    </span>
                    <span className="ladder__price num">{formatPriceLkrMillions(rung.value)}</span>
                    {rung.count ? <span className="ladder__count num">{rung.count}</span> : null}
                  </>
                );
                return (
                  <Fragment key={rung.year}>
                    {skipped ? (
                      <li className="ladder__gap" aria-label={t("hub.ladder.noAds", "no ads {range}", { range: skipped })}>
                        <span className="ladder__gap-year num">{skipped}</span>
                        <span className="ladder__gap-rule" aria-hidden />
                        <span className="ladder__gap-note">{t("hub.ladder.noAdsShort", "no ads")}</span>
                      </li>
                    ) : null}
                  <li
                    key={rung.year}
                    className={cn("ladder__rung", rung.highlight && "ladder__rung--on")}
                    style={{ ["--i" as string]: i }}
                    aria-current={rung.highlight ? "true" : undefined}
                  >
                    {rung.to ? (
                      <Link to={rung.to} className="ladder__link">
                        {body}
                      </Link>
                    ) : (
                      <span className="ladder__link">{body}</span>
                    )}
                  </li>
                  </Fragment>
                );
              })}
            </ol>
          </div>

          <div className="ladder__foot">
            <p className="ladder__answer">
              {t("hub.ladder.answer", "A year of age is worth about")}{" "}
              <strong className="num">{formatPrice(perYear)}</strong>{" "}
              {t("hub.ladder.answerTail", "on this model between {oldest} and {newest}.", {
                newest: rungs[0].year,
                oldest: rungs[rungs.length - 1].year,
              })}
            </p>
            <div className="ladder__actions">
              <Link className="ladder__cta" to={rungs[0].to ?? "#years"}>
                {t("hub.ladder.seeYear", "See {year} ads", { year: rungs[0].year })}
                <ArrowRight aria-hidden className="h-4 w-4" />
              </Link>
              <Link className="ladder__cta ladder__cta--quiet" to={HOW_WE_PRICE_PATH}>
                {t("hub.ladder.method", "How we price")}
              </Link>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
});
