import { Suspense, useEffect, useMemo } from "react";
import { districtVisual } from "@/lib/visualAssets";
import { Link, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { ArrowRight } from "lucide-react";
import { getDistrictQuickInsight, getDistrictPrices, getListings, formatPrice } from "@/services/api";
import { DeferredSection } from "@/components/DeferredSection";
import { Button } from "@/components/ui/button";
import { ErrorState } from "@/components/ui/error-state";
import { Skeleton } from "@/components/ui/skeleton";
import { EmptyPanel, FaqList, ListingRail, PageHero, PageSection, PhotoCard, ReportLayout } from "@/components/page";
import { ModelTile, TileGrid } from "@/components/hub/hubSections";
import { useListingPhotos } from "@/components/hub/useListingPhotos";
import { BRAND } from "@/lib/brand";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { slugifyHubSegment } from "@/lib/makeNormalization";
import { QUERY_STALE } from "@/lib/queryPolicy";
import { useAppPreferences } from "@/lib/appPreferences";
import { SRI_LANKA_DISTRICTS, normalizeDistrictName } from "@/data/districts";
import { useNoindexRoute } from "@/components/RouteMeta";
import { lazyWithRetry } from "@/lib/lazyWithRetry";
import "@/styles/hubs.css";

const DistrictPriceHeatmap = lazyWithRetry(() =>
  import("@/components/DistrictPriceHeatmap").then((m) => ({ default: m.DistrictPriceHeatmap })),
);

const SITE = BRAND.siteName;
const ORIGIN = BRAND.origin;
/** Districts that have their own house photograph (lib/visualAssets districtVisual). */
const PHOTO_DISTRICTS = ["Colombo", "Kandy", "Galle", "Gampaha"];

function toTitleCase(str: string): string {
  return str
    .split(/[-_\s]+/)
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase())
    .join(" ");
}

export default function DistrictHub() {
  const { t } = useAppPreferences();
  const { district: districtParam = "" } = useParams<{ district: string }>();
  const districtDisplay = toTitleCase(decodeURIComponent(districtParam));

  const insightQuery = useQuery({
    queryKey: ["district-insight", districtParam],
    queryFn: () => getDistrictQuickInsight(districtParam),
    enabled: Boolean(districtParam),
    staleTime: QUERY_STALE.hub,
  });

  const listingsQuery = useQuery({
    queryKey: ["listings", { district: districtParam, sort: "newest", page: 1 }],
    queryFn: () => getListings({ district: districtParam, sort: "newest", page: 1 }),
    enabled: Boolean(districtParam),
    staleTime: QUERY_STALE.listings,
  });

  const districtPricesQuery = useQuery({
    queryKey: ["district-prices"],
    queryFn: getDistrictPrices,
    staleTime: QUERY_STALE.hub,
  });

  const insight = insightQuery.data;
  const canonicalDistrict = insight?.district || districtDisplay;
  const districtSlug = slugifyHubSegment(canonicalDistrict || districtParam);
  const title = `Used Cars in ${canonicalDistrict}, Sri Lanka | ${SITE}`;
  const description = insight
    ? `${insight.listing_count} live vehicle listings in ${canonicalDistrict}. Average ${formatPrice(insight.avg_price_lkr)}, median ${formatPrice(insight.median_price_lkr)}. Browse on Motormila.`
    : `Browse used cars and market prices in ${districtDisplay}, Sri Lanka on Motormila.`;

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
    const setCanonical = (href: string) => {
      let link = document.head.querySelector<HTMLLinkElement>('link[rel="canonical"]');
      if (!link) {
        link = document.createElement("link");
        link.setAttribute("rel", "canonical");
        document.head.appendChild(link);
      }
      link.setAttribute("href", href);
    };
    const pathname = `/locations/${encodeURIComponent(districtSlug)}`;
    setMeta("description", description);
    setCanonical(`${ORIGIN}${pathname}`);
  }, [title, description, districtSlug]);

  const isPending = insightQuery.isPending;
  const isError = insightQuery.isError && !insight;
  const recentListings = listingsQuery.data?.listings ?? [];

  // Definitive "this district does not exist": the slug is not one of the 25.
  // A real district with no ads indexed yet (empty, not unknown) stays
  // indexable — the soft-404 is the made-up slug, not the empty market.
  const knownDistrict = SRI_LANKA_DISTRICTS.includes(normalizeDistrictName(districtDisplay) ?? "");
  useNoindexRoute(Boolean(districtParam) && !knownDistrict);

  const popular = useMemo(() => insight?.top_models ?? [], [insight?.top_models]);
  const popularItems = useMemo(
    () => popular.slice(0, 8).map((e) => ({ key: `${e.make}|${e.model}`, make: e.make, model: e.model })),
    [popular],
  );
  const photos = useListingPhotos(popularItems, !isPending && !isError);

  // This district against the whole country, from the same source for both
  // figures (the district map data) so the two are comparable: the national
  // figure is the listing-weighted average across every district.
  const comparison = useMemo(() => {
    const rows = (districtPricesQuery.data ?? []).filter((r) => r.avg_price > 0 && r.listing_count > 0);
    const here = rows.find((r) => r.district.toLowerCase() === canonicalDistrict.toLowerCase());
    const total = rows.reduce((n, r) => n + r.listing_count, 0);
    if (!here || rows.length < 5 || !total) return null;
    const national = rows.reduce((n, r) => n + r.avg_price * r.listing_count, 0) / total;
    return { local: here.avg_price, national, pct: ((here.avg_price - national) / national) * 100 };
  }, [districtPricesQuery.data, canonicalDistrict]);
  const cmpPct = comparison ? Math.round(Math.abs(comparison.pct)) : 0;

  const heroStats = [
    ...(insight
      ? [{ label: t("makeHub.liveListings", "Live listings"), value: insight.listing_count.toLocaleString("en-US"), hint: t("makeHub.statHint.ads", "Public ads, scanned daily") }]
      : []),
    ...(insight?.median_price_lkr != null
      ? [{ label: t("makeHub.medianPrice", "Median price"), value: formatPriceLkrMillions(insight.median_price_lkr), hint: t("makeHub.statHint.median", "Asking price, middle ad") }]
      : []),
    ...(insight?.avg_price_lkr != null
      ? [{ label: t("makeHub.avgPrice", "Average price"), value: formatPriceLkrMillions(insight.avg_price_lkr), hint: t("makeHub.statHint.avg", "Asking price, mean") }]
      : []),
  ];

  // The busiest other districts by ads. Four have their own house photo; the rest
  // show the neutral yard (never another town passed off as this one).
  const otherDistricts = useMemo(
    () =>
      (districtPricesQuery.data ?? [])
        .filter((r) => r.district && r.district.toLowerCase() !== canonicalDistrict.toLowerCase() && r.listing_count > 0)
        .sort((a, b) => b.listing_count - a.listing_count)
        .slice(0, 6),
    [districtPricesQuery.data, canonicalDistrict],
  );

  const sections = [
    ...(popular.length || isPending ? [{ id: "popular", label: t("districtHub.tab.popular", "Popular here") }] : []),
    { id: "map", label: t("districtHub.tab.map", "Map") },
    ...(recentListings.length ? [{ id: "for-sale", label: t("districtHub.tab.forSale", "For sale") }] : []),
    { id: "more", label: t("districtHub.tab.more", "More districts") },
    { id: "faq", label: t("districtHub.tab.faq", "Questions") },
  ];
  const faq = [
    {
      q: t("districtHub.faq.q1", "Why do prices differ between districts?"),
      a: t("districtHub.faq.a1", "Each district has a different mix of cars, ages and sellers, so averages can differ without any car being cheaper like for like. Compare the same model before drawing a conclusion."),
    },
    {
      q: t("districtHub.faq.q2", "Are these sale prices?"),
      a: t("districtHub.faq.a2", "No. They are asking prices from public ads. Cars often sell for less, so treat each figure as the top of a negotiation."),
    },
    {
      q: t("districtHub.faq.q3", "Does the ad's district mean the car is there?"),
      a: t("districtHub.faq.a3", "It is the district the seller chose. Check where the car is before you travel."),
    },
  ];

  return (
    <ReportLayout
      sections={sections}
      hero={
        <PageHero
          variant="photo"
          image={districtVisual(canonicalDistrict)}
          imagePosition="60% 55%"
          eyebrow={t("districtHub.eyebrow", "District hub")}
          title={t("districtHub.title", "Cars in")}
          accent={isPending ? districtDisplay : canonicalDistrict}
          body={t("districtHub.description", "Live inventory, average prices, and top models in {district}.", { district: canonicalDistrict })}
          stats={heroStats}
          caption={
            PHOTO_DISTRICTS.some((d) => d.toLowerCase() === canonicalDistrict.toLowerCase())
              ? t("districtHub.caption", "{district}. Every figure here comes from a public ad.", { district: canonicalDistrict })
              : t("districtHub.captionYard", "A used-car yard in Sri Lanka. Every figure here comes from a public ad.")
          }
          actions={
            <Button asChild size="lg">
              <Link to={`/?district=${encodeURIComponent(canonicalDistrict)}#market`}>
                {t("districtHub.browse", "Browse {district} listings", { district: canonicalDistrict })} <ArrowRight aria-hidden />
              </Link>
            </Button>
          }
        />
      }
    >
      {isError ? (
        <PageSection>
          <ErrorState
            title={t("districtHub.errorTitle", "District figures didn't load")}
            body={t("districtHub.errorBody", "The map and listings below still work. Try again in a moment.")}
            onRetry={() => void insightQuery.refetch()}
          />
        </PageSection>
      ) : null}

      {comparison ? (
        <PageSection eyebrow={t("districtHub.vsNational", "Against the country")}>
          <div className="hub-delta">
            <p className="lp-check__headline">
              {cmpPct < 1
                ? t("districtHub.cmp.same", "{district}'s average asking price, {local}, is in line with Sri Lanka's {national}.", {
                    district: canonicalDistrict,
                    local: formatPriceLkrMillions(comparison.local),
                    national: formatPriceLkrMillions(comparison.national),
                  })
                : comparison.pct < 0
                  ? t("districtHub.cmp.below", "{district}'s average asking price, {local}, is {pct}% below Sri Lanka's {national}.", {
                      district: canonicalDistrict,
                      local: formatPriceLkrMillions(comparison.local),
                      pct: cmpPct,
                      national: formatPriceLkrMillions(comparison.national),
                    })
                  : t("districtHub.cmp.above", "{district}'s average asking price, {local}, is {pct}% above Sri Lanka's {national}.", {
                      district: canonicalDistrict,
                      local: formatPriceLkrMillions(comparison.local),
                      pct: cmpPct,
                      national: formatPriceLkrMillions(comparison.national),
                    })}
            </p>
            <div className="hub-delta__bar" aria-hidden>
              <span
                className="hub-delta__fill"
                data-sign={comparison.pct < 0 ? "-" : "+"}
                style={{
                  insetInlineStart: comparison.pct < 0 ? `${50 - Math.min(50, Math.abs(comparison.pct))}%` : "50%",
                  inlineSize: `${Math.min(50, Math.abs(comparison.pct))}%`,
                }}
              />
            </div>
            <p className="text-caption text-muted-foreground">
              {t("districtHub.cmp.note", "Both figures are average asking prices from the same district data, so they compare like with like.")}
            </p>
          </div>
        </PageSection>
      ) : null}

      {isPending || popular.length > 0 ? (
        <PageSection
          id="popular"
          eyebrow={t("makeHub.models", "Models")}
          title={t("districtHub.popular", "Popular in {district}", { district: canonicalDistrict })}
          description={t("districtHub.popularBody", "Each tile shows a real ad, how many are listed here, and the average asking price.")}
        >
          {isPending ? (
            <TileGrid>
              {Array.from({ length: 8 }, (_, i) => (
                <Skeleton key={i} className="aspect-[4/3] w-full rounded-[1.25rem]" />
              ))}
            </TileGrid>
          ) : (
            <TileGrid>
              {popular.slice(0, 8).map((entry) => (
                <ModelTile
                  key={`${entry.make}-${entry.model}`}
                  to={`/cars/${encodeURIComponent(slugifyHubSegment(entry.make))}/${encodeURIComponent(slugifyHubSegment(entry.model))}`}
                  title={`${entry.make} ${entry.model}`}
                  eyebrow={t("districtHub.adsHere", "{n} ads here", { n: entry.listing_count.toLocaleString("en-US") })}
                  meta={
                    entry.avg_price_lkr
                      ? t("makeHub.avgShort", "Average {price}", { price: formatPriceLkrMillions(entry.avg_price_lkr) })
                      : undefined
                  }
                  listing={photos.get(`${entry.make}|${entry.model}`)}
                />
              ))}
            </TileGrid>
          )}
        </PageSection>
      ) : !isError ? (
        <PageSection id="popular">
          <EmptyPanel
            image={districtVisual(canonicalDistrict)}
            title={t("districtHub.emptyTitle", "No models ranked in {district} yet", { district: canonicalDistrict })}
            body={t("districtHub.emptyBody", "Popular models show up once enough local ads are indexed.")}
          />
        </PageSection>
      ) : null}

      <PageSection
        id="map"
        tone="surface"
        eyebrow={t("districtHub.priceMapEyebrow", "District price map")}
        title={t("districtHub.priceMapTitle", "Sri Lanka price landscape")}
      >
        <DeferredSection lazy minHeight={420}>
          <Suspense fallback={<Skeleton className="h-[420px] w-full rounded-[1.25rem]" />}>
            <DistrictPriceHeatmap
              data={districtPricesQuery.data ?? []}
              highlightDistrict={canonicalDistrict}
              isLoading={districtPricesQuery.isPending}
              isError={districtPricesQuery.isError}
              onRetry={() => districtPricesQuery.refetch()}
            />
          </Suspense>
        </DeferredSection>
      </PageSection>

      {recentListings.length > 0 ? (
        <PageSection
          id="for-sale"
          eyebrow={t("makeHub.liveInventory", "Live inventory")}
          title={t("districtHub.recent", "Recent listings")}
          actions={
            <Button asChild variant="secondary" size="sm">
              <Link to={`/?district=${encodeURIComponent(canonicalDistrict)}#market`}>{t("trends.forSale.all", "See all on sale")}</Link>
            </Button>
          }
        >
          <ListingRail listings={recentListings} loading={listingsQuery.isPending} label={t("districtHub.recent", "Recent listings")} />
        </PageSection>
      ) : null}

      <PageSection
        id="more"
        tone="surface"
        eyebrow={t("districtHub.moreEyebrow", "Elsewhere")}
        title={t("districtHub.more", "More districts")}
      >
        {otherDistricts.length ? (
          <div className="hub-grid hub-grid--3">
            {otherDistricts.map((d) => (
              <PhotoCard
                key={d.district}
                to={`/locations/${encodeURIComponent(slugifyHubSegment(d.district))}`}
                image={districtVisual(d.district)}
                title={d.district}
                meta={t("districtHub.moreMeta", "{n} ads · average {price}", {
                  n: d.listing_count.toLocaleString("en-US"),
                  price: formatPriceLkrMillions(d.avg_price),
                })}
              />
            ))}
          </div>
        ) : districtPricesQuery.isPending ? (
          <div className="hub-grid hub-grid--3" aria-hidden>
            {Array.from({ length: 3 }, (_, i) => (
              <Skeleton key={i} className="aspect-[4/3] w-full rounded-[1.25rem]" />
            ))}
          </div>
        ) : null}
      </PageSection>

      <PageSection id="faq" eyebrow={t("districtHub.tab.faq", "Questions")} title={t("districtHub.faqTitle", "About these prices")}>
        <FaqList items={faq} />
      </PageSection>
    </ReportLayout>
  );
}
