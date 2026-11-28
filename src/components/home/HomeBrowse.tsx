import { useMemo } from "react";
import { useQueries } from "@tanstack/react-query";
import { ModelTile, TileGrid } from "@/components/hub/hubSections";
import { useListingPhotos } from "@/components/hub/useListingPhotos";
import { VehicleThumbnail } from "@/components/VehicleThumbnail";
import { getListings } from "@/services/api";
import { useAppPreferences } from "@/lib/appPreferences";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { getListingImageList } from "@/lib/listingImage";
import { slugifyHubSegment } from "@/lib/makeNormalization";
import { QUERY_STALE } from "@/lib/queryPolicy";
import { silhouetteFor } from "@/lib/vehicleSilhouette";
import type { CarListing, FilterState } from "@/types/car";
import "@/styles/hubs.css";

export type HomeCategory = { value: string; label: string };
export type HomeModelRow = { make: string; model: string; listing_count: number; avg_price_lkr: number };

/** The first real ad with a photo for each vehicle type (never stock imagery). */
function useCategoryPhotos(categories: HomeCategory[]): Map<string, CarListing | null> {
  const results = useQueries({
    queries: categories.map((c) => ({
      queryKey: ["home-category-photo", c.value],
      queryFn: async () => {
        const { listings } = await getListings({ vehicle_category: c.value as FilterState["vehicle_category"], sort: "best_match", page: 1 });
        return listings.find((l) => getListingImageList(l).length > 0) ?? null;
      },
      staleTime: QUERY_STALE.hub,
      retry: 0,
    })),
  });
  return useMemo(() => {
    const map = new Map<string, CarListing | null>();
    categories.forEach((c, i) => map.set(c.value, results[i]?.data ?? null));
    return map;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [categories.map((c) => c.value).join("|"), results.map((r) => r.dataUpdatedAt).join("|")]);
}

/**
 * Two photo bands under the stock: shop by vehicle type, then the most listed
 * models. Both use real ad photos; a type with no photo yet is simply left out
 * of the band rather than shown with a stand-in.
 */
export function HomeBrowse({
  categories,
  models,
  onBrowseCategory,
}: {
  categories: HomeCategory[];
  models: HomeModelRow[];
  onBrowseCategory: (value: string) => void;
}) {
  const { t } = useAppPreferences();
  const categoryPhotos = useCategoryPhotos(categories);
  const shown = models.slice(0, 8);
  const items = useMemo(() => shown.map((m) => ({ key: `${m.make}|${m.model}`, make: m.make, model: m.model })), [shown]);
  const modelPhotos = useListingPhotos(items);
  const photoCategories = categories.filter((c) => categoryPhotos.get(c.value));

  return (
    <>
      {photoCategories.length >= 2 ? (
        <section className="border-t border-border" aria-labelledby="home-type-title">
          <div className="mx-auto max-w-[1320px] px-5 py-16 sm:px-6 lg:px-10 lg:py-20">
            <p className="pg-eyebrow">{t("home.type.eyebrow", "Browse by type")}</p>
            <h2 id="home-type-title" className="pg-section__title mt-3">
              {t("home.type.title", "Cars, bikes, three-wheelers and more")}
            </h2>
            <div className="hub-grid hub-grid--5 mt-8">
              {photoCategories.map((c) => {
                const listing = categoryPhotos.get(c.value)!;
                return (
                  <button key={c.value} type="button" className="pg-photo-card hub-tile text-left" style={{ aspectRatio: "4 / 3" }} onClick={() => onBrowseCategory(c.value)}>
                    <VehicleThumbnail
                      src={getListingImageList(listing)[0]}
                      listingId={listing.id}
                      source={listing.source}
                      alt=""
                      sizes="(min-width: 1024px) 20vw, 45vw"
                      className="h-full w-full object-cover"
                      silhouette={silhouetteFor(listing)}
                    />
                    <span aria-hidden className="pg-photo-card__scrim" />
                    <span className="pg-photo-card__body">
                      <span className="pg-photo-card__title">{c.label}</span>
                    </span>
                  </button>
                );
              })}
            </div>
          </div>
        </section>
      ) : null}

      {shown.length >= 3 ? (
        <section className="border-t border-border" aria-labelledby="home-models-title">
          <div className="mx-auto max-w-[1320px] px-5 py-16 sm:px-6 lg:px-10 lg:py-20">
            <p className="pg-eyebrow">{t("home.models.eyebrow", "Popular models")}</p>
            <h2 id="home-models-title" className="pg-section__title mt-3">
              {t("home.models.title", "What people are listing most")}
            </h2>
            <div className="mt-8">
              <TileGrid>
                {shown.map((m) => (
                  <ModelTile
                    key={`${m.make}-${m.model}`}
                    to={`/cars/${encodeURIComponent(slugifyHubSegment(m.make))}/${encodeURIComponent(slugifyHubSegment(m.model))}`}
                    title={`${m.make} ${m.model}`}
                    eyebrow={t("trends.districts.ads", "{n} ads", { n: m.listing_count.toLocaleString("en-US") })}
                    meta={m.avg_price_lkr > 0 ? t("makeHub.avgShort", "Average {price}", { price: formatPriceLkrMillions(m.avg_price_lkr) }) : undefined}
                    listing={modelPhotos.get(`${m.make}|${m.model}`)}
                  />
                ))}
              </TileGrid>
            </div>
          </div>
        </section>
      ) : null}
    </>
  );
}
