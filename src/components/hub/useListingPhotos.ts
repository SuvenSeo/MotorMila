import { useMemo } from "react";
import { useQueries } from "@tanstack/react-query";
import { getListings } from "@/services/api";
import { getListingImageList } from "@/lib/listingImage";
import { QUERY_STALE } from "@/lib/queryPolicy";
import type { CarListing } from "@/types/car";

/**
 * The best real photo for each model: the first listing of that make and
 * model that has a picture. One small request per model (cached), so a hub
 * shows the cars people actually sell, not stock imagery.
 */
export function useModelPhotos(make: string, models: string[], enabled = true): Map<string, CarListing | null> {
  const items = useMemo(() => models.map((model) => ({ key: model, make, model })), [make, models]);
  return useListingPhotos(items, enabled);
}

/** Same, for a mixed list of makes and models (a district's popular models). Keyed by `key`. */
export function useListingPhotos(
  items: Array<{ key: string; make: string; model: string }>,
  enabled = true,
): Map<string, CarListing | null> {
  const results = useQueries({
    queries: items.map(({ make, model }) => ({
      queryKey: ["hub-model-photo", make, model],
      queryFn: async () => {
        const { listings } = await getListings({ make, model, sort: "best_match", page: 1 });
        return listings.find((l) => getListingImageList(l).length > 0) ?? listings[0] ?? null;
      },
      enabled: enabled && Boolean(make && model),
      staleTime: QUERY_STALE.hub,
      retry: 0,
    })),
  });
  return useMemo(() => {
    const map = new Map<string, CarListing | null>();
    items.forEach((item, i) => map.set(item.key, results[i]?.data ?? null));
    return map;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [items.map((i) => i.key).join("|"), results.map((r) => r.dataUpdatedAt).join("|")]);
}

