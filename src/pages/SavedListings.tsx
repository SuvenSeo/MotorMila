import { useQueries } from "@tanstack/react-query";
import { Bookmark, Bell } from "lucide-react";
import { Link } from "react-router-dom";
import { toast } from "sonner";
import { VehicleThumbnail } from "@/components/VehicleThumbnail";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/ui/empty-state";
import { Skeleton } from "@/components/ui/skeleton";
import { useAppPreferences } from "@/lib/appPreferences";
import { pickVehicleImageUrl } from "@/lib/listingImage";
import { isReasonableListingPrice } from "@/lib/formatting";
import { QUERY_STALE } from "@/lib/queryPolicy";
import { useWatchlist } from "@/lib/watchlist";
import { formatPrice, getListing } from "@/services/api";

export default function SavedListings() {
  const { t } = useAppPreferences();
  const { ids, toggle } = useWatchlist();
  const listings = useQueries({
    queries: ids.map((id) => ({
      queryKey: ["saved-listing", id],
      queryFn: () => getListing(id),
      staleTime: QUERY_STALE.listings,
      retry: false,
    })),
  });

  return (
    <section aria-labelledby="saved-title" className="mx-auto min-h-[50vh] max-w-4xl px-4 py-8 sm:px-8 sm:py-12">
      <div className="mb-6 flex flex-wrap items-start justify-between gap-4 border-b border-border pb-5">
        <div>
          <h1 id="saved-title" className="font-display text-title1 font-semibold text-foreground">
            {t("home.savedListingsTitle", "Saved listings")}
          </h1>
          <p className="mt-2 max-w-xl text-body text-label-2">
            {t("home.savedOnDevice", "Saved on this browser only. These listings don't sync to your account or send price alerts.")}
          </p>
        </div>
        <Button asChild variant="secondary">
          <Link to="/alerts"><Bell aria-hidden /> {t("marketSearch.priceAlerts", "Price alerts")}</Link>
        </Button>
      </div>
      {ids.length === 0 ? (
        <EmptyState
          icon={Bookmark}
          title={t("home.noSavedTitle", "Nothing saved yet")}
          body={t("home.noSavedBodyHeart", "Tap the heart on any listing and it will wait for you here.")}
          action={<Button asChild><Link to="/#market">{t("shell.nav.browseAll", "Browse all vehicles")}</Link></Button>}
        />
      ) : (
        <ul className="divide-y divide-border">
          {ids.map((id, index) => {
            const query = listings[index];
            const listing = query.data;
            return (
              <li key={id} className="flex flex-wrap items-center gap-3 py-3">
                {query.isPending ? (
                  <Skeleton aria-label={t("common.loading", "Loading")} shape="row" className="h-16 flex-1" />
                ) : listing ? (
                  <Link to={`/listing/${id}`} className="flex min-w-0 flex-1 items-center gap-3 rounded-control text-foreground hover:text-primary">
                    <span className="block h-16 w-20 shrink-0 overflow-hidden rounded-control bg-surface-2">
                      <VehicleThumbnail
                        src={pickVehicleImageUrl([listing.thumbnail_url, ...(listing.images ?? [])], [listing.detail_url])}
                        listingId={id}
                        source={listing.source}
                        alt=""
                        className="h-full w-full object-cover"
                      />
                    </span>
                    <span className="min-w-0">
                      <span className="block break-words text-body font-semibold">{[listing.make, listing.model, listing.year].filter(Boolean).join(" ")}</span>
                      <span className="block text-footnote text-label-2">
                        {[listing.district, isReasonableListingPrice(Number(listing.price_lkr)) ? formatPrice(listing.price_lkr) : null].filter(Boolean).join(" · ")}
                      </span>
                    </span>
                  </Link>
                ) : (
                  <div className="min-w-0 flex-1">
                    <p className="text-footnote text-label-2">{t("home.savedFailedId", "Listing #{id} couldn't load", { id })}</p>
                    <Button type="button" size="sm" variant="tertiary" onClick={() => void query.refetch()}>{t("common.retry", "Retry")}</Button>
                  </div>
                )}
                <Button
                  type="button"
                  size="sm"
                  variant="ghost"
                  aria-label={t("home.removeSavedId", "Remove saved listing #{id}", { id })}
                  onClick={() => {
                    if (toggle(id).error) toast.error(t("listing.watchlistStorageError", "Couldn't save on this device. Check browser storage permissions and try again."));
                  }}
                >
                  {t("home.remove", "Remove")}
                </Button>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}

