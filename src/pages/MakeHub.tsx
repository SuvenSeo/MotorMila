import { useEffect, useMemo, useState } from "react";
import { visuals } from "@/lib/visualAssets";
import { Link, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { ArrowRight, Search } from "lucide-react";
import { getMakeInsight, getListings, getModels, getPriceIndex, formatPrice } from "@/services/api";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { ErrorState } from "@/components/ui/error-state";
import { EmptyPanel, FaqList, ListingRail, PageHero, PageSection, ReportLayout } from "@/components/page";
import { DistrictRanking } from "@/components/hub/DistrictRanking";
import { ModelTile, PriceBars, TileGrid } from "@/components/hub/hubSections";
import { useModelPhotos } from "@/components/hub/useListingPhotos";
import { BRAND } from "@/lib/brand";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { slugifyHubSegment } from "@/lib/makeNormalization";
import { QUERY_STALE } from "@/lib/queryPolicy";
import { useAppPreferences } from "@/lib/appPreferences";
import { useNoindexRoute } from "@/components/RouteMeta";
import "@/styles/hubs.css";

const SITE = BRAND.siteName;
const ORIGIN = BRAND.origin;

function toTitleCase(str: string): string {
  return str
    .split(/[-_\s]+/)
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase())
    .join(" ");
}

export default function MakeHub() {
  const { t } = useAppPreferences();
  const { make: makeParam = "" } = useParams<{ make: string }>();
  const makeDisplay = toTitleCase(decodeURIComponent(makeParam));

  const insightQuery = useQuery({
    queryKey: ["make-insight", makeParam],
    queryFn: () => getMakeInsight(makeParam),
    enabled: Boolean(makeParam),
    staleTime: QUERY_STALE.hub,
  });

  const listingsQuery = useQuery({
    queryKey: ["listings", { make: makeParam, sort: "newest", page: 1 }],
    queryFn: () => getListings({ make: makeParam, sort: "newest", page: 1 }),
    enabled: Boolean(makeParam),
    staleTime: QUERY_STALE.listings,
  });

  // This make's own index (median asking price, base month = 100) for the hero's "vs last month".
  const indexQuery = useQuery({
    queryKey: ["price-index"],
    queryFn: getPriceIndex,
    enabled: Boolean(makeParam),
    staleTime: QUERY_STALE.stats,
    retry: 0,
  });

  const insight = insightQuery.data;
  const canonicalMake = insight?.make ?? makeDisplay;
  const makeSlug = slugifyHubSegment(canonicalMake || makeParam);
  const title = `Used ${canonicalMake} Prices in Sri Lanka | ${SITE}`;
  const description = insight
    ? `${insight.total} used ${canonicalMake} listings in Sri Lanka. Average ${formatPrice(insight.avg_price_lkr)}, median ${formatPrice(insight.median_price_lkr)}. Browse models and districts on Motormila.`
    : `Browse used ${makeDisplay} prices, models, and listings across Sri Lanka on Motormila.`;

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
    const setCanonical = (href: string) => {
      let link = document.head.querySelector<HTMLLinkElement>('link[rel="canonical"]');
      if (!link) {
        link = document.createElement("link");
        link.setAttribute("rel", "canonical");
        document.head.appendChild(link);
      }
      link.setAttribute("href", href);
    };
    const pathname = `/cars/${encodeURIComponent(makeSlug)}`;
    setMeta("description", description);
    setProperty("og:title", title);
    setProperty("og:description", description);
    setProperty("og:url", `${ORIGIN}${pathname}`);
    setCanonical(`${ORIGIN}${pathname}`);
  }, [title, description, makeSlug]);

  const isPending = insightQuery.isPending;
  const isError = insightQuery.isError && !insight;
  const recentListings = listingsQuery.data?.listings ?? [];

  // Full model browser: prefer the endpoint's cleaned all_models; fall back
  // to the snapshot model list so older backends still show every model.
  const [modelFilter, setModelFilter] = useState("");
  const fallbackModelsQuery = useQuery({
    queryKey: ["models", makeParam],
    queryFn: () => getModels(makeParam),
    enabled: Boolean(makeParam) && !insight?.all_models?.length,
    staleTime: QUERY_STALE.hub,
  });
  const allModels = useMemo(() => {
    if (insight?.all_models?.length) return insight.all_models;
    return (fallbackModelsQuery.data ?? []).map((row) => ({
      model: row.model,
      count: row.count,
      avg_price_lkr: null as number | null,
    }));
  }, [insight?.all_models, fallbackModelsQuery.data]);
  const visibleModels = useMemo(() => {
    const q = modelFilter.trim().toLowerCase();
    if (!q) return allModels;
    return allModels.filter((entry) => entry.model.toLowerCase().includes(q));
  }, [allModels, modelFilter]);
  const popularModels = useMemo(() => insight?.top_models ?? [], [insight?.top_models]);
  const modelHref = (model: string) => `/cars/${encodeURIComponent(makeSlug)}/${encodeURIComponent(slugifyHubSegment(model))}`;
  const nothingYet =
    !isPending && !isError && popularModels.length === 0 && allModels.length === 0 && !insight?.top_districts?.length;
  // Definitive "this make does not exist": the insight answered with nothing and
  // every settled listing/model query agreed. A pending query or an API error is
  // not proof, so neither may noindex a real make.
  useNoindexRoute(
    Boolean(makeParam) &&
      nothingYet &&
      insight?.total === 0 &&
      !listingsQuery.isPending &&
      !listingsQuery.isError &&
      !recentListings.length &&
      !fallbackModelsQuery.isPending,
  );

  const tileModels = useMemo(() => popularModels.slice(0, 8), [popularModels]);
  const modelNames = useMemo(() => tileModels.map((e) => e.model), [tileModels]);
  const photos = useModelPhotos(canonicalMake, modelNames, !isPending && !isError);

  const makeSegment = Object.entries(indexQuery.data?.segments ?? {}).find(([name]) => name.toLowerCase() === canonicalMake.toLowerCase())?.[1];
  const makeIndexChange = makeSegment?.length ? makeSegment[makeSegment.length - 1].mom_change_pct : null;

  const heroStats = [
    ...(insight
      ? [{ label: t("makeHub.liveListings", "Live listings"), value: insight.total.toLocaleString("en-US"), hint: t("makeHub.statHint.ads", "Public ads, scanned daily") }]
      : []),
    ...(insight?.median_price_lkr != null
      ? [{ label: t("makeHub.medianPrice", "Median price"), value: formatPriceLkrMillions(insight.median_price_lkr), hint: t("makeHub.statHint.median", "Asking price, middle ad") }]
      : []),
    ...(makeIndexChange != null
      ? [
          {
            label: t("makeHub.stat.indexChange", "Index vs last month"),
            value: `${makeIndexChange > 0 ? "+" : ""}${makeIndexChange.toFixed(1)}%`,
            hint: t("makeHub.stat.indexHint", "{make} asking prices, base month = 100", { make: canonicalMake }),
          },
        ]
      : insight?.avg_price_lkr != null
        ? [{ label: t("makeHub.avgPrice", "Average price"), value: formatPriceLkrMillions(insight.avg_price_lkr), hint: t("makeHub.statHint.avg", "Asking price, mean") }]
        : []),
  ];

  const priceRows = popularModels
    .filter((e) => e.avg_price_lkr != null)
    .map((e) => ({
      key: e.model,
      label: e.model,
      value: Number(e.avg_price_lkr),
      to: modelHref(e.model),
      note: t("trends.districts.ads", "{n} ads", { n: e.count.toLocaleString("en-US") }),
    }))
    .sort((a, b) => b.value - a.value);

  const sections = [
    ...(popularModels.length || isPending ? [{ id: "models", label: t("makeHub.tab.models", "Models") }] : []),
    ...(priceRows.length > 1 ? [{ id: "prices", label: t("makeHub.tab.prices", "Prices") }] : []),
    ...(insight?.top_districts?.length ? [{ id: "districts", label: t("makeHub.tab.districts", "Districts") }] : []),
    ...(recentListings.length ? [{ id: "for-sale", label: t("makeHub.tab.forSale", "For sale") }] : []),
    { id: "faq", label: t("makeHub.tab.faq", "Questions") },
  ];
  const faq = [
    {
      q: t("makeHub.faq.q1", "Are these prices what {make} cars sell for?", { make: canonicalMake }),
      a: t("makeHub.faq.a1", "No. They are asking prices from public ads. Cars often sell for less, so treat each figure as the top of a negotiation."),
    },
    {
      q: t("makeHub.faq.q2", "Which {make} models are listed most?", { make: canonicalMake }),
      a: popularModels.length
        ? t("makeHub.faq.a2", "Right now: {list}. The Models section shows each one with a real ad photo.", {
            list: popularModels
              .slice(0, 3)
              .map((e) => e.model)
              .join(", "),
          })
        : t("makeHub.faq.a2b", "Models appear here as soon as the next scan finds {make} ads.", { make: canonicalMake }),
    },
    {
      q: t("makeHub.faq.q3", "How do I know if a {make} is priced fairly?", { make: canonicalMake }),
      a: t("makeHub.faq.a3", "Open any listing: its Price check compares the ad with similar cars and shows how sure we are. Our method is on the How we price page."),
    },
  ];

  return (
    <ReportLayout
      sections={sections}
      hero={
        <PageHero
          variant="photo"
          image={visuals.pageCompareHero}
          imagePosition="55% 60%"
          eyebrow={t("makeHub.eyebrow", "Make hub")}
          title={isPending ? makeDisplay : canonicalMake}
          accent={t("makeHub.heroAccent", "prices in Sri Lanka.")}
          body={t("makeHub.description", "Used {make} prices, popular models, and district demand across Sri Lanka.", { make: canonicalMake })}
          stats={heroStats}
          caption={t("makeHub.caption", "A used-car yard in Sri Lanka. Every figure here comes from a public ad.")}
          actions={
            <Button asChild size="lg">
              <Link to={`/?make=${encodeURIComponent(canonicalMake)}#market`}>
                {t("makeHub.browseAll", "Browse all {make} listings", { make: canonicalMake })} <ArrowRight aria-hidden />
              </Link>
            </Button>
          }
        />
      }
    >
      {isError ? (
        <PageSection>
          <ErrorState
            title={t("makeHub.errorTitle", "Market figures didn't load")}
            body={t("makeHub.errorBody", "Listings below still work. Try again in a moment.")}
            onRetry={() => void insightQuery.refetch()}
          />
        </PageSection>
      ) : null}

      {isPending || popularModels.length > 0 ? (
        <PageSection
          id="models"
          eyebrow={t("makeHub.models", "Models")}
          title={t("makeHub.popularModels", "Popular {make} models", { make: canonicalMake })}
          description={t("makeHub.modelsBody", "Each tile shows a real ad, the number of ads, and the average asking price.")}
        >
          {isPending ? (
            <TileGrid>
              {Array.from({ length: 8 }, (_, i) => (
                <Skeleton key={i} className="aspect-[4/3] w-full rounded-[1.25rem]" />
              ))}
            </TileGrid>
          ) : (
            <TileGrid>
              {tileModels.map((entry) => (
                <ModelTile
                  key={entry.model}
                  to={modelHref(entry.model)}
                  title={entry.model}
                  eyebrow={t("trends.districts.ads", "{n} ads", { n: entry.count.toLocaleString("en-US") })}
                  meta={
                    entry.avg_price_lkr != null
                      ? t("makeHub.avgShort", "Average {price}", { price: formatPriceLkrMillions(entry.avg_price_lkr) })
                      : undefined
                  }
                  listing={photos.get(entry.model)}
                />
              ))}
            </TileGrid>
          )}

          {allModels.length > tileModels.length ? (
            <div className="mt-10">
              <h3 className="lp-subhead mb-3">{t("makeHub.allModels", "All {make} models", { make: canonicalMake })}</h3>
              {allModels.length > 12 && (
                <div className="relative mb-5 max-w-sm">
                  <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-label-3" aria-hidden />
                  <Input
                    type="search"
                    value={modelFilter}
                    onChange={(e) => setModelFilter(e.target.value)}
                    placeholder={t("makeHub.findModel", "Find a model…")}
                    aria-label={t("makeHub.findModel", "Find a model…")}
                    className="pl-10"
                  />
                </div>
              )}
              {visibleModels.length > 0 ? (
                <ul className="hub-list">
                  {visibleModels.map((entry) => (
                    <li key={entry.model}>
                      <Link to={modelHref(entry.model)} className="hub-list__link">
                        <span className="truncate">{entry.model}</span>
                        <span className="num text-muted-foreground">{entry.count}</span>
                      </Link>
                    </li>
                  ))}
                </ul>
              ) : (
                <p className="text-footnote text-muted-foreground">
                  {t("makeHub.noModelMatch", "No models match “{q}”.", { q: modelFilter.trim() })}{" "}
                  <button type="button" className="lp-inline-link" onClick={() => setModelFilter("")}>
                    {t("makeHub.clearSearch", "Clear search")}
                  </button>
                </p>
              )}
            </div>
          ) : null}
        </PageSection>
      ) : null}

      {priceRows.length > 1 ? (
        <PageSection
          id="prices"
          tone="surface"
          eyebrow={t("makeHub.tab.prices", "Prices")}
          title={t("makeHub.priceByModel", "Price by model")}
          description={t("makeHub.priceByModelBody", "Average asking price for the most listed {make} models. Open a model for its range by year.", { make: canonicalMake })}
        >
          <PriceBars
            title={t("makeHub.priceByModelCard", "{make} models, average asking price", { make: canonicalMake })}
            subtitle={t("makeHub.priceByModelSub", "Live ads · all years")}
            rows={priceRows}
            valueLabel={t("makeHub.avgPrice", "Average price")}
            noteLabel={t("makeHub.adsCol", "Ads")}
          />
        </PageSection>
      ) : null}

      {insight && insight.top_districts.length > 0 ? (
        <PageSection
          id="districts"
          eyebrow={t("makeHub.geography", "Geography")}
          title={t("makeHub.topDistricts", "Top districts")}
          description={t("makeHub.districtsBody", "Where {make} ads are listed, with each district's average asking price.", { make: canonicalMake })}
        >
          <DistrictRanking rows={insight.top_districts} label={t("makeHub.topDistricts", "Top districts")} />
        </PageSection>
      ) : null}

      {nothingYet ? (
        <PageSection>
          <EmptyPanel
            image={visuals.pageCompareHero}
            title={t("makeHub.emptyTitle", "No {make} listings indexed yet", { make: canonicalMake })}
            body={t("makeHub.emptyBody", "Models and districts appear here as soon as the next scan finds {make} ads.", { make: canonicalMake })}
            action={
              <Button asChild variant="secondary">
                <Link to="/">{t("makeHub.emptyAction", "Browse all cars")}</Link>
              </Button>
            }
          />
        </PageSection>
      ) : null}

      {recentListings.length > 0 ? (
        <PageSection
          id="for-sale"
          tone="surface"
          eyebrow={t("makeHub.liveInventory", "Live inventory")}
          title={t("makeHub.recent", "Recent listings")}
          actions={
            <Button asChild variant="secondary" size="sm">
              <Link to={`/?make=${encodeURIComponent(canonicalMake)}#market`}>{t("trends.forSale.all", "See all on sale")}</Link>
            </Button>
          }
        >
          <ListingRail listings={recentListings} loading={listingsQuery.isPending} label={t("makeHub.recent", "Recent listings")} />
        </PageSection>
      ) : null}

      <PageSection id="faq" eyebrow={t("makeHub.tab.faq", "Questions")} title={t("makeHub.faqTitle", "About these prices")}>
        <FaqList items={faq} />
      </PageSection>
    </ReportLayout>
  );
}
