import { memo, type ReactNode } from "react";
import { BarChart3 } from "lucide-react";
import { formatPrice } from "@/services/api";
import type { HybridBandsData } from "@/types/car";
import { Skeleton } from "@/components/ui/skeleton";
import { EmptyState } from "@/components/ui/empty-state";
import { ErrorState } from "@/components/ui/error-state";
import { useAppPreferences } from "@/lib/appPreferences";
import { getExciseRatePerCc, getHybridExciseCliffInsight, HYBRID_EXCISE_CLIFF_CC } from "@/lib/importTaxModel";
import "@/styles/trends.css";

const RATE = {
  low: getExciseRatePerCc("hybrid", HYBRID_EXCISE_CLIFF_CC),
  midLow: getExciseRatePerCc("hybrid", HYBRID_EXCISE_CLIFF_CC + 1),
  midHigh: getExciseRatePerCc("hybrid", 2000),
  highLow: getExciseRatePerCc("hybrid", 2001),
  highHigh: getExciseRatePerCc("hybrid", 3000),
} as const;

function exciseLabelFor(ccMax: number | null): string {
  if (ccMax === null) return `Rs. ${RATE.highLow.toLocaleString()}–${RATE.highHigh.toLocaleString()}/cc`;
  if (ccMax <= HYBRID_EXCISE_CLIFF_CC) return `Rs. ${RATE.low.toLocaleString()}/cc`;
  return `Rs. ${RATE.midLow.toLocaleString()}–${RATE.midHigh.toLocaleString()}/cc`;
}

const TONES = ["good", "caution", "high"] as const;

/**
 * Hybrid tax bands as three price columns on an engine-size axis, with the
 * 1,500 cc excise cliff drawn where it falls: the column height is the band's
 * median asking price, the foot carries its ad count and excise rate.
 */
export const HybridBands = memo(function HybridBands({
  data,
  loading,
  error,
  locked,
}: {
  data: HybridBandsData | null;
  loading: boolean;
  error: string | null;
  /** Free plan: the band chart is Pro; the cliff explainer (public tax schedule) still shows. */
  locked?: ReactNode;
}) {
  const { t } = useAppPreferences();
  const cliff = getHybridExciseCliffInsight();
  const bands = data?.bands ?? [];
  const maxMedian = Math.max(...bands.map((b) => b.median_price_lkr ?? 0), 1);
  const rs = (n: number) => `Rs. ${n.toLocaleString()}`;

  return (
    <div className="tr-hybrid">

      {locked ? (
        locked
      ) : loading ? (
        <div role="status" aria-busy="true" aria-label={t("trends.hybridLoadingAria", "Loading hybrid band data")} className="grid grid-cols-3 gap-3">
          {[1, 2, 3].map((i) => (
            <Skeleton key={i} className="h-64 rounded-[1.25rem]" />
          ))}
        </div>
      ) : error ? (
        <ErrorState className="py-8" title={error} body={t("trends.hybridErrorHint", "Excise cliff insight is still available below from the static tax model.")} />
      ) : !bands.length ? (
        <EmptyState
          className="py-8"
          icon={BarChart3}
          title={t("trends.hybridEmpty", "No hybrid band data available yet.")}
          body={t("trends.hybridEmptyBody", "Bands fill in once enough hybrid listings carry an engine size.")}
        />
      ) : (
        <ul className="tr-hybrid__chart" aria-label={t("trends.hybridListAria", "Hybrid engine bands")}>
          {bands.map((band, idx) => {
            const pct = band.median_price_lkr ? Math.round((band.median_price_lkr / maxMedian) * 100) : 0;
            const isCliffBand = band.cc_max !== null && band.cc_max <= HYBRID_EXCISE_CLIFF_CC;
            return (
              <li key={band.label} aria-label={`${band.label} hybrid band`} className="tr-hybrid__band" data-tone={TONES[Math.min(idx, 2)]}>
                <div className="tr-hybrid__plot">
                  <span className="tr-hybrid__price num">{band.median_price_lkr !== null ? formatPrice(band.median_price_lkr) : "—"}</span>
                  <span
                    role="img"
                    aria-label={`${band.label} median price bar ${pct}%`}
                    className="tr-hybrid__col"
                    style={{ blockSize: `${Math.max(6, pct)}%` }}
                    data-pct={pct}
                  />
                  {isCliffBand ? (
                    <span className="tr-hybrid__cliff" aria-hidden>
                      <span>{t("trends.taxCliff", "Tax cliff ↓")}</span>
                    </span>
                  ) : null}
                </div>
                <div className="tr-hybrid__foot">
                  <p className="tr-hybrid__label">{band.label}</p>
                  <p className="num text-caption text-label-2">
                    {band.count.toLocaleString()} {t("common.listings", "listings")}
                  </p>
                  <p className="text-caption text-label-2">
                    {t("trends.exciseDuty", "Excise duty:")} <span className="num font-semibold text-foreground">{exciseLabelFor(band.cc_max)}</span>
                  </p>
                  {isCliffBand ? <p className="text-caption font-medium text-deal-good-text">{t("trends.lowestHybridRate", "· lowest hybrid rate")}</p> : null}
                </div>
              </li>
            );
          })}
        </ul>
      )}

      <div className="tr-hybrid__note">
        <p className="tr-hybrid__note-title">{t("trends.cliffTitle", "1,500 cc excise cliff")}</p>
        <p className="num text-footnote text-foreground">
          {t(
            "trends.cliffBody",
            "At exactly {cc} cc the hybrid excise rate jumps from {low}/cc to {high}/cc, adding {step} in excise duty for one extra cc. Buyers sourcing hybrids of 1,500 cc or less also save {saving} in excise versus the equivalent petrol band at this capacity.",
            {
              cc: cliff.cliffCc.toLocaleString(),
              low: rs(cliff.rateAtOrBelowCliff),
              high: rs(cliff.rateAboveCliff),
              step: rs(cliff.exciseStepUp),
              saving: rs(cliff.exciseSavingVsPetrolAtCliff),
            },
          )}
        </p>
        <p className="mt-2 text-caption text-label-2">
          {t("trends.cliffSource", "Rates from the indicative 2025–2026 Sri Lanka excise schedule · verify against the latest gazette before transacting.")}
        </p>
      </div>
    </div>
  );
});
