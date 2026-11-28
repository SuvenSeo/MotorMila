import { ExternalLink, Layers, TrendingDown } from "lucide-react";
import { AdvertHealthChip } from "@/components/AdvertHealthChip";
import { HybridCliffBadge } from "@/components/HybridCliffBadge";
import { SellSpeedChip } from "@/components/SellSpeedChip";
import { Badge } from "@/components/ui/badge";
import { buttonVariants } from "@/components/ui/button-variants";
import { AiValueMeter } from "@/components/listing/AiValueMeter";
import { AnimatedPrice } from "@/components/listing/AnimatedPrice";
import { DealBadge, type DealWhyData } from "@/components/listing/DealBadge";
import { trackEvent } from "@/lib/analytics";
import { useAppPreferences } from "@/lib/appPreferences";
import { DEAL_TEXT_CLASSES, type computeDealBadge } from "@/lib/dealBadge";
import type { FmvSummary } from "@/lib/fmv";
import type { detectListingLeaseTakeover } from "@/lib/leaseTakeover";
import type { estimateListingMonthly } from "@/lib/listingFinance";
import { formatMonthlyLkr } from "@/lib/listingFinance";
import { isVerdictOk, type PriceVerdict } from "@/lib/priceVerdict";
import { cn } from "@/lib/utils";
import type { CarListing, PriceHistoryInfo } from "@/types/car";

export interface PricePanelProps {
  placement: "mobile" | "desktop";
  listing: CarListing;
  hasPrice: boolean;
  listingPrice: number;
  fmvSummary: FmvSummary | null;
  fmvKind: keyof typeof DEAL_TEXT_CLASSES;
  dataReady: boolean;
  verdict: PriceVerdict;
  lease: ReturnType<typeof detectListingLeaseTakeover>;
  deal: ReturnType<typeof computeDealBadge>;
  dealWhy: DealWhyData;
  monthly: ReturnType<typeof estimateListingMonthly> | null;
  priceCut: PriceHistoryInfo | null;
  seenOnSites: number | null;
  engineCc: number | null | undefined;
  listingUrl: string | null;
  sourceName: string;
}

/**
 * The price panel: asking price, the verdict against the fair price, the deal
 * badge, finance line and chips. It renders twice (inline on phones, sticky in
 * the sidebar on desktop); only the desktop one carries the contact button.
 */
export function PricePanel({
  placement, listing, hasPrice, listingPrice, fmvSummary, fmvKind, dataReady, verdict, lease, deal, dealWhy,
  monthly, priceCut, seenOnSites, engineCc, listingUrl, sourceName,
}: PricePanelProps) {
  const { t } = useAppPreferences();
  return (
  <div className={cn("lp-card p-5 sm:p-6", placement === 'desktop' && "shadow-e2")}>
    <div className="flex items-baseline justify-between gap-2">
      <h2 className="lp-label">{t("listing.askingPrice", "Asking price")}</h2>
      {hasPrice && fmvSummary && (
        <span className={cn("num text-caption font-semibold", DEAL_TEXT_CLASSES[fmvKind])}>{fmvSummary.shortLabel}</span>
      )}
    </div>
    <p className="lp-price mt-3 text-foreground">
      {hasPrice ? <AnimatedPrice priceLkr={listingPrice} /> : t("listing.unlisted", "Unlisted")}
    </p>
    {dataReady && hasPrice && !lease.isLeaseTakeover && isVerdictOk(verdict) && (
      <AiValueMeter verdict={verdict} className="mt-5" />
    )}
    {deal.kind !== 'none' && (
      <DealBadge badge={deal} tone="soft" size="md" why={deal.kind === 'lease' ? null : dealWhy} className="mt-4 flex-wrap" />
    )}
    {lease.isLeaseTakeover && lease.monthlyLkr && (
      <p className="mt-2 text-footnote leading-relaxed text-muted-foreground">
        {lease.monthsRemaining
          ? t("listing.leaseTerms", "The ad also mentions {months} instalments of {monthly} still to pay.", {
              months: lease.monthsRemaining,
              monthly: formatMonthlyLkr(lease.monthlyLkr),
            })
          : t("listing.leaseMonthly", "The ad also mentions instalments of {monthly} a month still to pay.", {
              monthly: formatMonthlyLkr(lease.monthlyLkr),
            })}
      </p>
    )}
    {monthly && (
      <p className="num mt-3 text-footnote text-muted-foreground">
        {t("listing.monthlyLine", "{amount} est. /mo", { amount: formatMonthlyLkr(monthly.monthlyLkr) })}
        <span className="text-muted-foreground">
          {' · '}
          {t("listing.monthlyBasis", "{ltv}% loan (CBSL cap), {rate}% over {years} yrs", {
            ltv: monthly.ltvPct,
            rate: monthly.ratePct,
            years: monthly.termYears,
          })}
        </span>
      </p>
    )}
    <div className="mt-3 flex flex-wrap items-center gap-1.5">
      {priceCut && (
        <Badge
          className="gap-1"
          title={t("listing.priceCutTitle", "Downward price moves since Motormila first saw this ad")}
        >
          <TrendingDown aria-hidden className="h-3 w-3 text-primary" />
          {t("listing.priceCut", "Price cut {n}×", { n: priceCut.cut_count })}
          {priceCut.change_pct !== null && priceCut.change_pct < 0 && <span className="num">({priceCut.change_pct}%)</span>}
        </Badge>
      )}
      {seenOnSites && (
        <Badge className="num gap-1">
          <Layers aria-hidden className="h-3 w-3" /> {t("listingCard.onSites", "On {n} sites", { n: seenOnSites })}
        </Badge>
      )}
      <SellSpeedChip listing={listing} />
      <AdvertHealthChip listing={listing} />
      <HybridCliffBadge fuelType={listing.fuel_type} engineCc={engineCc} />
    </div>

    {placement === 'desktop' && (
      <div className="mt-6 space-y-3 border-t border-border pt-5">
        {listingUrl ? (
          <a
            href={listingUrl}
            target="_blank"
            rel="noopener noreferrer"
            onClick={() => trackEvent("contact_on_source_clicked", { listing_id: listing.id, source: listing.source, placement: "sidebar" })}
            className={cn(buttonVariants({ size: "lg" }), "h-12 w-full no-underline text-body font-semibold")}
          >
            {t("listing.viewOnSource", "View on {source}", { source: sourceName })}
            <ExternalLink aria-hidden className="h-4 w-4" />
          </a>
        ) : (
          <p className="text-caption text-muted-foreground">{t("listing.noSourceLink", "The original ad link isn't available for this listing.")}</p>
        )}
        <p className="text-caption leading-relaxed text-muted-foreground">
          {t("listing.contactNote", "Opens the original ad. Motormila doesn't share seller phone numbers.")}
        </p>
      </div>
    )}
  </div>

  );
}
