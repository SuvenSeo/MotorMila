import { useQuery } from "@tanstack/react-query";
import { ArrowRight, Calculator, Info, RefreshCw } from "lucide-react";
import { Link } from "react-router-dom";
import { getPermits } from "@/services/api";
import type { PermitInfo } from "@/services/api";
import { staggerDelay } from "@/lib/motion";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Skeleton } from "@/components/ui/skeleton";
import { ErrorState } from "@/components/ui/error-state";
import { EmptyPanel, FaqList, PageHero, PageSection } from "@/components/page";
import { visuals } from "@/lib/visualAssets";
import { TableContainer, Table, TableHeader, TableBody, TableRow, TableHead, TableCell } from "@/components/ui/table";
import { useAppPreferences } from "@/lib/appPreferences";
import { QUERY_STALE } from "@/lib/queryPolicy";
import { formatLkrCompact } from "@/lib/price";
import "@/styles/permits.css";

const PERMIT_TYPE_LABELS: Record<string, string> = {
  assembled: "Assembled Vehicle",
  full_import: "Full Import",
  retirement_cat1: "Retirement Cat. I",
  retirement_cat2: "Retirement Cat. II",
  retirement_cat3: "Retirement Cat. III",
  duty_free: "Duty-Free",
  ev: "EV / Remittance",
  general: "General",
};

function permitTypeLabel(raw: string): string {
  return PERMIT_TYPE_LABELS[raw] ?? raw.replace(/_/g, " ").replace(/\b\w/g, (c) => c.toUpperCase());
}

/**
 * Known permit names (as seeded by the permitsale scraper / admin) -> locale key.
 * Matched case- and whitespace-insensitively; unknown names render as-is.
 */
const PERMIT_NAME_KEYS: Record<string, string> = {
  "assembled vehicle permit (general)": "permits.name.assembled_general",
  "full import permit": "permits.name.full_import",
  "category i retirement permit": "permits.name.retirement_cat1",
  "category ii retirement permit": "permits.name.retirement_cat2",
  "category iii retirement permit": "permits.name.retirement_cat3",
  "government doctor permit": "permits.name.gov_doctor",
  "government mp / state officer permit": "permits.name.gov_mp_state_officer",
  "special ev import permit (remittance)": "permits.name.special_ev_remittance",
  "foreign employment ev permit": "permits.name.foreign_employment_ev",
};

function permitNameKey(raw: string): string | undefined {
  return PERMIT_NAME_KEYS[String(raw ?? "").trim().replace(/\s+/g, " ").toLowerCase()];
}

function PermitRow({ permit, index, top }: { permit: PermitInfo; index: number; top: number }) {
  const { t } = useAppPreferences();
  const typeLabel = t(`permits.type.${permit.permit_type}`, permitTypeLabel(permit.permit_type));
  const nameKey = permitNameKey(permit.permit_name);
  const name = nameKey ? t(nameKey, permit.permit_name) : permit.permit_name;
  const share = top > 0 && permit.market_price_lkr > 0 ? Math.min(1, permit.market_price_lkr / top) : 0;
  return (
    // Rows fade in once (opacity only), stagger capped at 8 rows.
    <TableRow className="content-in" style={{ animationDelay: `${staggerDelay(index)}s` }}>
      <TableCell>
        <p className="text-footnote font-semibold text-foreground">{name}</p>
        <Badge variant="neutral" className="mt-1.5 sm:hidden">{typeLabel}</Badge>
      </TableCell>
      <TableCell className="hidden sm:table-cell">
        <Badge variant="neutral">{typeLabel}</Badge>
      </TableCell>
      <TableCell numeric className="w-36 font-semibold sm:w-48">
        <span className="num block font-display text-callout font-semibold">{formatLkrCompact(permit.market_price_lkr)}</span>
        {share > 0 ? (
          <span aria-hidden className="pm-bar">
            <span style={{ inlineSize: `${Math.max(3, share * 100)}%` }} />
          </span>
        ) : null}
      </TableCell>
    </TableRow>
  );
}

export default function Permits() {
  const { t, localeTag } = useAppPreferences();
  const { data, isLoading, isError, refetch, isFetching } = useQuery({
    queryKey: ["permits-public"],
    queryFn: getPermits,
    staleTime: QUERY_STALE.stats,
    retry: 2,
  });

  const permits = data ?? [];
  const typeCount = new Set(permits.map((p) => p.permit_type)).size;
  // Headline: the highest listed permit price in the index (real rows only).
  const topPermit = permits.reduce<PermitInfo | null>(
    (best, p) => (Number(p.market_price_lkr) > 0 && (!best || p.market_price_lkr > best.market_price_lkr) ? p : best),
    null,
  );
  const topPrice = topPermit?.market_price_lkr ?? 0;
  const topName = topPermit ? (permitNameKey(topPermit.permit_name) ? t(permitNameKey(topPermit.permit_name)!, topPermit.permit_name) : topPermit.permit_name) : "";
  // The source and date are part of the answer: say when the newest row was updated.
  const latest = permits.map((p) => (p.updated_at ? new Date(p.updated_at).getTime() : 0)).reduce((a, b) => Math.max(a, b), 0);
  const updatedLabel = latest > 0 ? new Date(latest).toLocaleDateString(localeTag, { day: "numeric", month: "short", year: "numeric" }) : null;

  const faq = [
    {
      q: t("permits.faq.q1", "What is a vehicle permit?"),
      a: t("permits.faq.a1", "A permit is the licence an importer needs to bring a vehicle in under a given scheme. Some permits can be transferred, which is why they have a market price on top of the vehicle's own cost."),
    },
    {
      q: t("permits.faq.q2", "Where do these prices come from?"),
      a: t("permits.faq.a2", "They are admin-seeded baselines from research documents, refreshed from permit-sale listings when available. They are indicative, not quotes."),
    },
    {
      q: t("permits.faq.q3", "How does a permit change what a car costs?"),
      a: t("permits.faq.a3", "It is an extra cost on top of the CIF price, duty and taxes. Work out the landed cost in the Calculator, then add the permit price from the index above."),
    },
  ];

  return (
    <div className="pg-report">
      <PageHero
        variant="photo"
        image={visuals.alt2PageInsuranceFinance}
        imagePosition="60% 50%"
        eyebrow={t("permits.eyebrow", "Permit tracker")}
        title={t("permits.cine.lead", "Vehicle permit")}
        accent={t("permits.cine.accent", "market.")}
        body={t(
          "permits.description",
          "Indicative black-market and transferable permit prices in the Sri Lankan vehicle import market. Data is admin-seeded and updated by scraper.",
        )}
        caption={t("permits.caption", "Paperwork and a key. Prices here are indicative, not quotes.")}
        stats={
          topPermit
            ? [
                {
                  label: t("permits.cine.topKicker", "Top permit price"),
                  value: formatLkrCompact(topPrice),
                  hint: topName,
                },
                {
                  label: t("permits.stat.tracked", "Entries tracked"),
                  value: permits.length.toLocaleString("en-US"),
                  hint: t("permits.stat.types", "{types} permit types", { types: typeCount }),
                },
                ...(updatedLabel ? [{ label: t("permits.stat.updated", "Last updated"), value: updatedLabel, hint: t("permits.stat.source", "Admin-seeded plus scraper") }] : []),
              ]
            : undefined
        }
        actions={
          <Button asChild size="lg">
            <Link to="/calculator">
              <Calculator aria-hidden /> {t("permits.calcLink", "Import & Landed Cost Calculator")}
            </Link>
          </Button>
        }
      />

      <PageSection
        id="index"
        eyebrow={t("permits.sectionEyebrow", "Live data")}
        title={t("permits.sectionTitle", "Permit price index")}
        description={t("permits.researchBased", "Research-doc baselines + live scrape")}
        actions={
          <Button type="button" variant="secondary" size="sm" onClick={() => void refetch()} disabled={isFetching}>
            <RefreshCw className={isFetching ? "animate-spin motion-reduce:animate-none" : undefined} aria-hidden />
            {t("common.refresh", "Refresh")}
          </Button>
        }
      >
        {isLoading ? (
          <div className="space-y-2" aria-hidden>
            {Array.from({ length: 6 }).map((_, i) => (
              <Skeleton key={i} shape="row" className="h-12" />
            ))}
          </div>
        ) : isError ? (
          <ErrorState
            title={t("permits.loadErrorTitle", "Permit prices didn't load")}
            body={t("permits.loadError", "Could not load permit data. Please try again.")}
            onRetry={() => void refetch()}
          />
        ) : permits.length === 0 ? (
          <EmptyPanel
            image={visuals.alt2PageInsuranceFinance}
            title={t("permits.emptyTitle", "No permit data yet")}
            body={t(
              "permits.emptyDesc",
              "Permit prices are seeded by administrators or the permitsale scraper. Check back later or visit the Calculator for estimates.",
            )}
            action={
              <Button asChild variant="secondary">
                <Link to="/calculator">{t("permits.calcLink", "Import & Landed Cost Calculator")}</Link>
              </Button>
            }
          />
        ) : (
          <div className="pg-card p-2 sm:p-4">
            <TableContainer className="border-0 bg-transparent shadow-none">
              <Table>
                <TableHeader className="bg-transparent">
                  <TableRow className="hover:bg-transparent">
                    <TableHead>{t("permits.colName", "Permit name")}</TableHead>
                    <TableHead className="hidden sm:table-cell">{t("permits.colType", "Type")}</TableHead>
                    <TableHead numeric>{t("permits.colPrice", "Market price")}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {permits.map((p, i) => (
                    <PermitRow key={p.id} permit={p} index={i} top={topPrice} />
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          </div>
        )}
        <div className="mt-6 flex gap-3">
          <Info aria-hidden className="mt-0.5 h-4 w-4 shrink-0 text-primary" />
          <div className="space-y-1">
            <p className="text-footnote font-semibold text-foreground">{t("permits.disclaimerTitle", "Indicative prices only")}</p>
            <p className="text-footnote text-muted-foreground">
              {t(
                "permits.disclaimerBody",
                "Permit prices fluctuate based on demand, regulatory changes, and foreign-exchange rates. These figures are research-document baselines and may not reflect current black-market rates. Always verify with a licensed importer.",
              )}
            </p>
          </div>
        </div>
      </PageSection>

      <PageSection id="about" tone="surface" eyebrow={t("permits.about.eyebrow", "Explained")} title={t("permits.about.title", "What a permit is")}>
        <FaqList items={faq} />
        <Link to="/calculator" className="mt-6 inline-flex items-center gap-1 text-footnote font-semibold text-primary-text hover:underline">
          {t("permits.calcLinkHint", "Work out the landed cost, then add the permit price above")} <ArrowRight aria-hidden className="h-3.5 w-3.5" />
        </Link>
      </PageSection>
    </div>
  );
}
