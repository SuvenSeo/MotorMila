import { Suspense, useEffect, useMemo } from "react";
import { visuals } from "@/lib/visualAssets";
import { Link, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { ArrowRight } from "lucide-react";
import {
  getMakeModelInsight,
  getListings,
  getListingsForExport,
  getModelPriceHistory,
  getVehicleSafetyResearch,
  formatPrice,
} from "@/services/api";
import { BuyOrWaitCard } from "@/components/BuyOrWaitCard";
import { NhtsaModelsCard } from "@/components/NhtsaModelsCard";
import { SafetyResearchCard } from "@/components/SafetyResearchCard";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { ErrorState } from "@/components/ui/error-state";
import { FaqList, ListingRail, PageHero, PageSection, ReportLayout } from "@/components/page";
import { DistrictRanking } from "@/components/hub/DistrictRanking";
import { ModelLadder } from "@/components/hub/ModelLadder";
import { PriceBars } from "@/components/hub/hubSections";
import { BRAND } from "@/lib/brand";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { slugifyHubSegment } from "@/lib/makeNormalization";
import { QUERY_STALE } from "@/lib/queryPolicy";
import { useAppPreferences } from "@/lib/appPreferences";
import { useNoindexRoute } from "@/components/RouteMeta";
import { lazyWithRetry } from "@/lib/lazyWithRetry";
import "@/styles/hubs.css";

const ModelTrendPanel = lazyWithRetry(() =>
  import("@/components/ModelTrendPanel").then((m) => ({ default: m.ModelTrendPanel })),
);
const MileagePriceScatter = lazyWithRetry(() =>
  import("@/components/MileagePriceScatter").then((m) => ({ default: m.MileagePriceScatter })),
);

const SITE = BRAND.siteName;
const ORIGIN = BRAND.origin;

function toTitleCase(str: string): string {
  return str
    .split(/[-_\s]+/)
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase())
    .join(" ");
}

export default function MakeModelHub() {
  const { t } = useAppPreferences();
  const { make: makeParam = "", model: modelParam = "", year: yearParam } = useParams<{
    make: string;
    model: string;
    year?: string;
  }>();
  const yearFilter = yearParam ? Number.parseInt(yearParam, 10) : undefined;
  const yearOk = typeof yearFilter === "number" && Number.isFinite(yearFilter) && yearFilter > 1970;

  const makeDisplay = toTitleCase(decodeURIComponent(makeParam));
  const modelDisplay = toTitleCase(decodeURIComponent(modelParam));
  const vehicleLabel = `${makeDisplay} ${modelDisplay}${yearOk ? ` ${yearFilter}` : ""}`.trim();

  const insightQuery = useQuery({
    queryKey: ["make-model-insight", makeParam, modelParam],
    queryFn: () => getMakeModelInsight(makeParam, modelParam),
    enabled: Boolean(makeParam && modelParam),
    staleTime: QUERY_STALE.hub,
  });

  const listingsQuery = useQuery({
    queryKey: ["listings", { make: makeParam, model: modelParam, year: yearOk ? yearFilter : undefined, sort: "newest", page: 1 }],
    queryFn: () =>
      getListings({
        make: makeParam,
        model: modelParam,
        sort: "newest",
        page: 1,
        ...(yearOk ? { year_min: yearFilter, year_max: yearFilter } : {}),
      }),
    enabled: Boolean(makeParam && modelParam),
    staleTime: QUERY_STALE.listings,
  });

  const scatterQuery = useQuery({
    queryKey: ["scatter-listings", makeParam, modelParam, yearOk ? yearFilter : undefined],
    queryFn: () =>
      getListingsForExport(
        {
          make: makeParam,
          model: modelParam,
          sort: "price_asc",
          page: 1,
          ...(yearOk ? { year_min: yearFilter, year_max: yearFilter } : {}),
        },
        80,
      ),
    enabled: Boolean(makeParam && modelParam),
    staleTime: QUERY_STALE.listings,
  });

  // Price by year of manufacture. Same query key as the Trends page uses, so it is shared.
  const historyQuery = useQuery({
    queryKey: ["model-price-history", makeParam, modelParam],
    queryFn: () => getModelPriceHistory(makeParam, modelParam, { from_year: 2010, to_year: 2026 }),
    enabled: Boolean(makeParam && modelParam),
    staleTime: QUERY_STALE.hub,
  });

  const sampleYear = listingsQuery.data?.listings?.[0]?.year;
  const safetyQuery = useQuery({
    queryKey: ["vehicle-safety-research", makeParam, modelParam, sampleYear],
    queryFn: () =>
      getVehicleSafetyResearch({
        make: makeDisplay,
        model: modelDisplay,
        year: typeof sampleYear === "number" ? sampleYear : undefined,
      }),
    enabled: Boolean(makeParam && modelParam),
    staleTime: QUERY_STALE.market,
  });

  const insight = insightQuery.data;
  const canonicalMake = insight?.make ?? makeDisplay;
  const canonicalModel = insight?.model ?? modelDisplay;
  const makeSlug = slugifyHubSegment(canonicalMake || makeParam);
  const modelSlug = slugifyHubSegment(canonicalModel || modelParam);
  const vehicle = `${canonicalMake} ${canonicalModel}`.trim();
  const title = t("seo.hubTitle", "{vehicle} — Prices & Listings in Sri Lanka | {site}", { vehicle, site: SITE });
  const description = insight
    ? t(
        "seo.hubListingsDesc",
        "{count} {vehicle} listings in Sri Lanka. Average price {avg}, median {median}. Browse live market data on Motormila.",
        { count: insight.total, vehicle, avg: formatPrice(insight.avg_price_lkr), median: formatPrice(insight.median_price_lkr) },
      )
    : t(
        "seo.hubBrowseDesc",
        "Browse {vehicle} prices, listings, and market intelligence for the Sri Lankan vehicle market on Motormila.",
        { vehicle: vehicleLabel },
      );

  useEffect(() => {
    document.title = title;
    const setMeta = (name: string, content: string) => {
      let tag = document.head.querySelector<HTMLMetaElement>(`meta[name="${name}"]`);
      if (!tag) {
        tag = document.createElement("meta");
        tag.setAttribute("name", name);
        document.head.appendChild(tag);
      }
      tag.setAttribute("content", content);
    };
    const setProperty = (property: string, content: string) => {
      let tag = document.head.querySelector<HTMLMetaElement>(`meta[property="${property}"]`);
      if (!tag) {
        tag = document.createElement("meta");
        tag.setAttribute("property", property);
        document.head.appendChild(tag);
      }
      tag.setAttribute("content", content);
    };
    // Canonical + JSON-LD owned by global RouteMeta (id motormila-jsonld) —
    // page-level writes removed to avoid last-write-wins collision.
    const pathname = yearOk
      ? `/cars/${encodeURIComponent(makeSlug)}/${encodeURIComponent(modelSlug)}/${yearFilter}`
      : `/cars/${encodeURIComponent(makeSlug)}/${encodeURIComponent(modelSlug)}`;
    setMeta("description", description);
    setProperty("og:title", title);
    setProperty("og:description", description);
    setProperty("og:url", `${ORIGIN}${pathname}`);
    setMeta("twitter:title", title);
    setMeta("twitter:description", description);
  }, [title, description, makeSlug, modelSlug, yearOk, yearFilter, insight, vehicle, t]);

  const isPending = insightQuery.isPending;
  const isError = insightQuery.isError && !insightQuery.data;
  const recentListings = listingsQuery.data?.listings ?? [];

  // Definitive "this make/model does not exist": the insight answered with no
  // rows, no districts and the listing query settled empty too. A pending query
  // or an API error is not proof of absence, so neither may noindex.
  useNoindexRoute(
    Boolean(makeParam && modelParam) &&
      !isPending &&
      !isError &&
      insight?.total === 0 &&
      !insight.top_districts.length &&
      !listingsQuery.isPending &&
      !listingsQuery.isError &&
      !recentListings.length,
  );

  const scatterPoints = useMemo(() => {
    const listings = scatterQuery.data?.listings ?? [];
    return listings
      .filter(
        (l) =>
          l.mileage_km !== null &&
          l.mileage_km !== undefined &&
          Number.isFinite(l.mileage_km) &&
          l.mileage_km >= 0 &&
          l.price_lkr !== null &&
          Number.isFinite(l.price_lkr) &&
          (l.price_lkr ?? 0) > 0,
      )
      .map((l) => ({
        mileage: l.mileage_km as number,
        price_lkr: l.price_lkr as number,
        id: l.id,
        label: `${l.make} ${l.model} ${l.year}`,
      }));
  }, [scatterQuery.data]);

  const yearBuckets = useMemo(
    () =>
      (historyQuery.data?.cross_section_by_yom ?? [])
        .filter((b) => b.median_price_lkr != null && b.listing_count > 0)
        .sort((a, b) => b.yom - a.yom),
    [historyQuery.data],
  );
  const yearRows = yearBuckets.map((b) => ({
    key: String(b.yom),
    label: String(b.yom),
    value: Number(b.median_price_lkr),
    note: t("trends.districts.ads", "{n} ads", { n: b.listing_count.toLocaleString("en-US") }),
    to: `/cars/${encodeURIComponent(makeSlug)}/${encodeURIComponent(modelSlug)}/${b.yom}`,
    highlight: yearOk && b.yom === yearFilter,
  }));
  const chipYears = yearBuckets.slice(0, 7).map((b) => b.yom);
  const modelBase = `/cars/${encodeURIComponent(makeSlug)}/${encodeURIComponent(modelSlug)}`;

  const heroStats = [
    ...(insight
      ? [{ label: t("hub.liveListings", "Live listings"), value: insight.total.toLocaleString("en-US"), hint: t("makeHub.statHint.ads", "Public ads, scanned daily") }]
      : []),
    ...(insight?.median_price_lkr != null
      ? [{ label: t("hub.medianPrice", "Median price"), value: formatPriceLkrMillions(insight.median_price_lkr), hint: t("makeHub.statHint.median", "Asking price, middle ad") }]
      : []),
    ...(insight?.avg_price_lkr != null
      ? [{ label: t("hub.avgPrice", "Average price"), value: formatPriceLkrMillions(insight.avg_price_lkr), hint: t("makeHub.statHint.avg", "Asking price, mean") }]
      : []),
  ];

  const q = `make=${encodeURIComponent(canonicalMake)}&model=${encodeURIComponent(canonicalModel)}`;
  const sections = [
    ...(yearRows.length > 1 ? [{ id: "years", label: t("hub.tab.years", "By year") }] : []),
    { id: "mileage", label: t("hub.tab.mileage", "Mileage") },
    { id: "history", label: t("hub.tab.history", "History") },
    ...(insight?.top_districts?.length ? [{ id: "districts", label: t("hub.tab.districts", "Districts") }] : []),
    ...(recentListings.length ? [{ id: "for-sale", label: t("hub.tab.forSale", "For sale") }] : []),
    { id: "faq", label: t("hub.tab.faq", "Questions") },
  ];
  const faq = [
    {
      q: t("hub.faq.q1", "What is a fair price for a {vehicle}?", { vehicle }),
      a: insight?.median_price_lkr
        ? t("hub.faq.a1", "The middle asking price right now is {median}. Price depends a lot on year and mileage, so check the by-year figures and the mileage chart above.", {
            median: formatPrice(insight.median_price_lkr),
          })
        : t("hub.faq.a1b", "Price depends a lot on year and mileage. Open a listing to see its Price check against similar cars."),
    },
    {
      q: t("hub.faq.q2", "Are these sale prices?"),
      a: t("hub.faq.a2", "No. They are asking prices from public ads. Cars often sell for less, so treat each figure as the top of a negotiation."),
    },
    {
      q: t("hub.faq.q3", "Does the year of manufacture matter?"),
      a: t("hub.faq.a3", "Yes. Each year has its own price in the By year section. Pick a year at the top of the page to filter the ads too."),
    },
  ];

  return (
    <ReportLayout
      sections={sections}
      hero={
        <PageHero
          variant="photo"
          image={visuals.priceIntelligenceBg}
          imagePosition="60% 50%"
          eyebrow={t("hub.eyebrow", "Make · model hub")}
          title={isPending ? vehicleLabel : yearOk ? `${vehicle} ${yearFilter}` : vehicle}
          accent={t("hub.heroAccent", "prices in Sri Lanka.")}
          body={
            <>
              {t("hub.description", "Live prices, district demand, and inventory for {vehicle} in Sri Lanka.", { vehicle })}{" "}
              <Link to={`/cars/${encodeURIComponent(makeSlug)}`} className="font-semibold text-white underline underline-offset-4 hover:opacity-80">
                {t("hub.allMakeModels", "All {make} models", { make: canonicalMake })}
              </Link>
            </>
          }
          stats={heroStats}
          caption={t("hub.caption", "Colombo, late afternoon. Every figure here comes from a public ad.")}
          actions={
            <Button asChild size="lg">
              <Link to={`/?${q}#market`}>
                {t("hub.browseAll", "Browse all {vehicle} listings", { vehicle })} <ArrowRight aria-hidden />
              </Link>
            </Button>
          }
        >
          {chipYears.length > 0 ? (
            <nav className="hub-chips" aria-label={t("hub.yearNav", "Year of manufacture")}>
              <Link to={modelBase} className="hub-chip" aria-current={!yearOk ? "true" : undefined}>
                {t("hub.allYears", "All years")}
              </Link>
              {chipYears.map((y) => (
                <Link key={y} to={`${modelBase}/${y}`} className="hub-chip num" aria-current={yearOk && y === yearFilter ? "true" : undefined}>
                  {y}
                </Link>
              ))}
            </nav>
          ) : null}
        </PageHero>
      }
    >
      {isError ? (
        <PageSection>
          <ErrorState
            title={t("hub.loadErrorTitle", "Market data didn't load")}
            body={t("hub.loadError", "Could not load market data for this vehicle. Try browsing listings directly.")}
            onRetry={() => void insightQuery.refetch()}
          />
        </PageSection>
      ) : null}

      {/* ── THE YEAR LADDER — the hub's scroll moment: the years of this
              model walk down a rail until the rungs become the one number the
              question needs, what a year of age costs here. Renders nothing
              below three years. ────────────────────────────────────────── */}
      <ModelLadder
        make={makeDisplay}
        model={modelDisplay}
        rows={yearRows}
        median={insight?.median_price_lkr ?? null}
      />

      {yearRows.length > 1 ? (
        <PageSection
          id="years"
          eyebrow={t("hub.tab.years", "By year")}
          title={t("hub.priceByYear", "Every year, as a table")}
          description={t("hub.priceByYearBody", "The same medians the ladder above walks, with the ad count each one rests on. Pick a year to see only those ads.")}
        >
          <PriceBars
            title={t("hub.priceByYearCard", "{vehicle}, median asking price by year", { vehicle })}
            subtitle={t("makeHub.priceByModelSub", "Live ads · all years")}
            rows={yearRows}
            valueLabel={t("hub.medianPrice", "Median price")}
            noteLabel={t("makeHub.adsCol", "Ads")}
          />
        </PageSection>
      ) : null}

      <PageSection
        id="mileage"
        tone="surface"
        eyebrow={t("hub.mileageScatterEyebrow", "Mileage vs. price")}
        title={t("hub.mileageScatterTitle", "{vehicle}: mileage vs. asking price", { vehicle })}
      >
        <Suspense fallback={<Skeleton className="h-80 w-full rounded-[1.25rem]" />}>
          <MileagePriceScatter
            points={scatterPoints}
            title={t("hub.mileageScatterCard", "{vehicle} — mileage vs. price", { vehicle })}
            isLoading={scatterQuery.isPending}
            isError={scatterQuery.isError}
            onRetry={() => void scatterQuery.refetch()}
          />
        </Suspense>
      </PageSection>

      <PageSection
        id="history"
        eyebrow={t("hub.priceHistory", "Price history")}
        title={t("hub.historyTitle", "Which way are prices moving?")}
        actions={
          <Button asChild variant="secondary" size="sm">
            <Link to={`/trends?${q}`}>{t("hub.viewPriceTrends", "View price trends")}</Link>
          </Button>
        }
      >
        <div className="grid gap-4 lg:grid-cols-[minmax(0,2fr)_minmax(0,1fr)] lg:items-start">
          <Suspense fallback={<Skeleton className="h-72 w-full rounded-[1.25rem]" />}>
            <ModelTrendPanel make={makeParam} model={modelParam} displayMake={makeDisplay} displayModel={modelDisplay} />
          </Suspense>
          <BuyOrWaitCard make={makeParam} model={modelParam} displayMake={makeDisplay} displayModel={modelDisplay} />
        </div>
      </PageSection>

      {insight && insight.top_districts.length > 0 ? (
        <PageSection
          id="districts"
          tone="surface"
          eyebrow={t("hub.geography", "Geography")}
          title={t("hub.topDistricts", "Top districts")}
          description={t("hub.districtsBody", "Where {vehicle} ads are listed, with each district's average asking price.", { vehicle })}
        >
          <DistrictRanking rows={insight.top_districts} label={t("hub.topDistricts", "Top districts")} />
        </PageSection>
      ) : null}

      {recentListings.length > 0 ? (
        <PageSection
          id="for-sale"
          eyebrow={t("makeHub.liveInventory", "Live inventory")}
          title={yearOk ? t("hub.recentYear", "Recent {year} listings", { year: yearFilter }) : t("hub.recent", "Recent listings")}
          actions={
            <Button asChild variant="secondary" size="sm">
              <Link to={`/?${q}#market`}>{t("trends.forSale.all", "See all on sale")}</Link>
            </Button>
          }
        >
          <ListingRail listings={recentListings} loading={listingsQuery.isPending} label={t("hub.recent", "Recent listings")} />
        </PageSection>
      ) : null}

      <PageSection tone="surface" eyebrow={t("hub.safetyEyebrow", "Safety")} title={t("hub.safetyTitle", "Safety research")}>
        <SafetyResearchCard research={safetyQuery.data} isLoading={safetyQuery.isPending} isError={safetyQuery.isError} />
        {/* US NHTSA catalog only when US research exists for this model —
            most Sri Lankan stock is JDM/recon, not US-market. */}
        {safetyQuery.data?.safety?.available === true ? (
          <div className="mt-5">
            <NhtsaModelsCard make={makeParam} model={modelParam} />
          </div>
        ) : null}
      </PageSection>

      <PageSection id="faq" eyebrow={t("hub.tab.faq", "Questions")} title={t("hub.faqTitle", "About these prices")}>
        <FaqList items={faq} />
        <div className="mt-8 flex flex-wrap gap-3">
          <Button asChild variant="secondary">
            <Link to={`/estimate?${q}`}>{t("hub.estimateCta", "Estimate price")}</Link>
          </Button>
        </div>
      </PageSection>
    </ReportLayout>
  );
}
