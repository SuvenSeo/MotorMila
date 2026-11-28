import { useMemo, type CSSProperties } from "react";
import { Link } from "react-router-dom";
import { ArrowRight } from "lucide-react";
import type { CarListing } from "@/types/car";
import type { ListingFmvDetail } from "@/services/api";
import { formatPrice } from "@/services/api";
import { FmvExplainer } from "@/components/FmvExplainer";
import { useAppPreferences } from "@/lib/appPreferences";
import { DEAL_TEXT_CLASSES, formatLkrShort } from "@/lib/dealBadge";
import type { FmvSummary } from "@/lib/fmv";
import { canonicalizeModel } from "@/lib/makeNormalization";
import { buildPriceSpread, closestComps, usableComps, type PriceSpread } from "@/lib/priceCheck";
import { withheldVerdictDetail, withheldVerdictHeadline, type PriceVerdict } from "@/lib/priceVerdict";
import { cn } from "@/lib/utils";

type Band = "below" | "fair" | "above" | "verify";

/** One bar: the typical range, the comparable ads, the fair price, and this ad. */
function RangeBar({ spread, askingLkr, fairLkr, band }: { spread: PriceSpread; askingLkr: number; fairLkr: number | null; band: Band }) {
  const { t } = useAppPreferences();
  const aria = t(
    "listing.check.rangeAria",
    "This ad asks {ask}. The typical range for {n} comparable ads is {from} to {to}.",
    {
      ask: formatLkrShort(askingLkr),
      n: spread.comps.length,
      from: formatLkrShort(spread.typicalLo),
      to: formatLkrShort(spread.typicalHi),
    },
  );
  return (
    <figure className="lp-range" data-band={band}>
      <div className="lp-range__track" role="img" aria-label={aria}>
        <span
          className="lp-range__typical"
          style={{ left: `${spread.typicalLoPos}%`, width: `${Math.max(1, spread.typicalHiPos - spread.typicalLoPos)}%` }}
        />
        {spread.comps.map((c) => (
          <span key={c.id} className="lp-range__comp" style={{ left: `${c.pos}%` }} />
        ))}
        {spread.fairPos !== null ? <span className="lp-range__fair" style={{ left: `${spread.fairPos}%` }} /> : null}
        <span className="lp-range__carrier" style={{ "--x": spread.askingPos } as CSSProperties}>
          <span className="lp-range__ask" />
        </span>
      </div>
      <div className="lp-range__ends num" aria-hidden>
        <span>{formatLkrShort(spread.lo)}</span>
        <span>{formatLkrShort(spread.hi)}</span>
      </div>
      <figcaption className="lp-range__legend">
        <span className="lp-range__key" data-kind="ask">
          {t("listing.check.legend.ad", "This ad")} <b className="num">{formatLkrShort(askingLkr)}</b>
        </span>
        {fairLkr ? (
          <span className="lp-range__key" data-kind="fair">
            {t("listing.check.legend.fair", "Fair price")} <b className="num">{formatLkrShort(fairLkr)}</b>
          </span>
        ) : null}
        <span className="lp-range__key" data-kind="typical">
          {t("listing.check.legend.typical", "Typical range")}{" "}
          <b className="num">
            {formatLkrShort(spread.typicalLo)}–{formatLkrShort(spread.typicalHi)}
          </b>
        </span>
      </figcaption>
    </figure>
  );
}

/**
 * Price check: where this ad's asking price sits against the ads it was
 * compared with, how sure we are, and the closest comparables themselves.
 *
 * It reads the page's one verdict (lib/priceVerdict), so it can never
 * contradict the price panel, the badge or the sticky bar. Every state is
 * designed: lease takeover, withheld (with the reason), not enough comparables
 * (the fair price is still shown, the bar is not drawn), and the full view.
 */
export function PriceCheck({
  askingLkr,
  listing,
  verdict,
  summary,
  fmv,
  comps,
  rowComps,
  isLeaseTakeover,
}: {
  askingLkr: number | null;
  /** The ad being checked: it is never compared with itself or its repost. */
  listing: Pick<CarListing, "id" | "year" | "mileage_km" | "district">;
  verdict: PriceVerdict;
  summary: FmvSummary | null;
  fmv: ListingFmvDetail | null;
  /** Every comparable ad, for the bar. */
  comps: CarListing[];
  /** The comparable ads this plan may list as rows. */
  rowComps: CarListing[];
  isLeaseTakeover: boolean;
}) {
  const { t, language } = useAppPreferences();
  const band: Band = summary?.verify_first ? "verify" : summary?.band === "below" ? "below" : summary?.band === "above" ? "above" : "fair";

  const self = useMemo(
    () => ({ id: listing.id, year: listing.year, mileage: listing.mileage_km, district: listing.district }),
    [listing.id, listing.year, listing.mileage_km, listing.district],
  );
  const spread = useMemo(
    () => (askingLkr && summary ? buildPriceSpread({ askingLkr, fairLkr: summary.fmv_lkr, comps, self }) : null),
    [askingLkr, summary, comps, self],
  );
  const rows = useMemo(() => (askingLkr ? closestComps(askingLkr, rowComps, 5, self) : []), [askingLkr, rowComps, self]);
  const compCount = usableComps(comps, askingLkr ? { ...self, price: askingLkr } : self).length;

  if (isLeaseTakeover) {
    return (
      <p className="text-footnote leading-relaxed text-muted-foreground">
        {t(
          "listing.leaseNoFmv",
          "This is a lease takeover, so the price shown isn't the full price. We don't compare it with typical prices or give it a deal rating.",
        )}
      </p>
    );
  }

  if (!summary) {
    const explained = verdict.status === "withheld" && (verdict.group !== "insufficient_data" || verdict.reason === "generic_model");
    return (
      <div className="lp-check-empty">
        {explained ? (
          <>
            <p className="text-body font-semibold text-foreground">{withheldVerdictHeadline(verdict, t)}</p>
            <p className="mt-1 text-footnote leading-relaxed text-muted-foreground">{withheldVerdictDetail(verdict, t)}</p>
          </>
        ) : (
          <p className="text-footnote leading-relaxed text-muted-foreground">
            {t("listing.noFmv", "Not enough comparable listings for a confident typical price on this vehicle.")}
          </p>
        )}
        {rows.length > 0 ? <Comparables rows={rows} className="mt-5" /> : null}
      </div>
    );
  }

  const confidence = fmv?.confidence && fmv.confidence !== "none" ? fmv.confidence : null;
  const sample = fmv && fmv.sample_size > 0 ? fmv.sample_size : null;

  return (
    <div className="lp-check">
      <p className={cn("lp-check__headline", DEAL_TEXT_CLASSES[band])}>{summary.label}</p>
      <p className="lp-check__sub">
        {t("listing.check.sub", "The typical asking price for comparable ads is {fair}. This ad asks {ask}.", {
          fair: formatLkrShort(summary.fmv_lkr),
          ask: askingLkr ? formatPrice(askingLkr) : "—",
        })}
      </p>

      {spread && askingLkr ? (
        <RangeBar spread={spread} askingLkr={askingLkr} fairLkr={summary.fmv_lkr} band={band} />
      ) : (
        <p className="lp-check__thin">
          {t(
            "listing.check.thin",
            "Too few close matches to draw a range. The fair price above comes from a wider group of similar ads.",
          )}
        </p>
      )}

      <dl className="lp-facts">
        {confidence ? (
          <div>
            <dt>{t("listing.check.confidence", "Confidence")}</dt>
            <dd>{t(`listing.check.confidence.${confidence}`, confidence)}</dd>
          </div>
        ) : null}
        {sample ? (
          <div>
            <dt>{t("listing.check.basis", "Compared with")}</dt>
            <dd className="num">{t("listing.check.basisValue", "{n} ads", { n: sample.toLocaleString("en-US") })}</dd>
          </div>
        ) : null}
        {spread ? (
          <div>
            <dt>{t("listing.check.shown", "On the bar")}</dt>
            <dd className="num">{t("listing.check.shownValue", "{n} closest", { n: compCount })}</dd>
          </div>
        ) : null}
      </dl>

      {rows.length > 0 ? <Comparables rows={rows} className="mt-6" /> : null}

      <div className="mt-5 flex flex-wrap items-center gap-x-4 gap-y-2 border-t border-border/70 pt-4">
        <FmvExplainer
          compsCount={fmv?.sample_size ?? 0}
          confidence={fmv?.confidence ?? "none"}
          method={fmv?.method}
          fmvLkr={summary.fmv_lkr}
          updatedAt={fmv?.updated_at}
          locale={language}
        />
        <p className="text-caption text-muted-foreground">
          {t("deal.whyAsking", "These are asking prices on listing sites, not sale prices.")}
        </p>
      </div>
    </div>
  );
}

function Comparables({ rows, className }: { rows: ReturnType<typeof closestComps>; className?: string }) {
  const { t } = useAppPreferences();
  return (
    <section className={className} aria-labelledby="lp-comps-title">
      <div className="flex items-baseline justify-between gap-3">
        <h3 id="lp-comps-title" className="lp-subhead">
          {t("listing.check.comps", "Closest comparable ads")}
        </h3>
        <a href="#similar" className="lp-inline-link">
          {t("listing.check.seeAll", "See all similar")} <ArrowRight aria-hidden className="h-3.5 w-3.5" />
        </a>
      </div>
      <ul className="lp-comps">
        {rows.map(({ listing, price, diffLkr }) => {
          const name = canonicalizeModel(listing.model) || listing.model;
          const km = Number(listing.mileage_km) > 0 ? `${Number(listing.mileage_km).toLocaleString("en-US")} km` : null;
          const meta = [km, listing.district].filter(Boolean).join(" · ");
          return (
            <li key={listing.id}>
              <Link to={`/listing/${listing.id}`} className="lp-comp">
                <span className="min-w-0">
                  <span className="lp-comp__title">
                    {listing.year ? <span className="num">{listing.year} </span> : null}
                    {name}
                  </span>
                  {meta ? <span className="lp-comp__meta">{meta}</span> : null}
                </span>
                <span className="lp-comp__price num">{formatPrice(price)}</span>
                <span className="lp-comp__diff num" data-sign={diffLkr === 0 ? "0" : diffLkr > 0 ? "+" : "-"}>
                  {diffLkr === 0
                    ? t("listing.check.same", "Same price")
                    : `${diffLkr > 0 ? "+" : "−"}${formatLkrShort(Math.abs(diffLkr))}`}
                </span>
              </Link>
            </li>
          );
        })}
      </ul>
      <p className="mt-2 text-caption text-muted-foreground">
        {t("listing.check.diffNote", "The right-hand figure is each ad's price compared with this one.")}
      </p>
    </section>
  );
}
