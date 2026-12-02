import { memo, useCallback, useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { ChevronLeft, ChevronRight, MapPin } from "lucide-react";
import type { CarListing } from "@/types/car";
import { formatPrice } from "@/services/api";
import { VehicleThumbnail } from "@/components/VehicleThumbnail";
import { Skeleton } from "@/components/ui/skeleton";
import { useAppPreferences } from "@/lib/appPreferences";
import { isReasonableListingPrice } from "@/lib/formatting";
import { getListingImageList } from "@/lib/listingImage";
import { listingRowVerdict } from "@/lib/priceVerdict";
import { fmvSummaryFromVerdict } from "@/lib/fmv";
import { DEAL_TEXT_CLASSES } from "@/lib/dealBadge";
import { canonicalizeMake, canonicalizeModel } from "@/lib/makeNormalization";
import { silhouetteFor } from "@/lib/vehicleSilhouette";
import { scrollBehavior } from "@/lib/motion";
import "@/styles/page-templates.css";

function RailCard({ listing }: { listing: CarListing }) {
  const { t } = useAppPreferences();
  const price = Number(listing.price_lkr || 0);
  const priced = isReasonableListingPrice(price);
  const median = Number(listing.market_median_lkr);
  const fmv = priced
    ? fmvSummaryFromVerdict(price, listingRowVerdict({ ...listing, price_lkr: price, market_median_lkr: median > 0 ? median : null }), t)
    : null;
  const title = `${canonicalizeMake(listing.make) || listing.make} ${canonicalizeModel(listing.model) || listing.model}`.trim();
  return (
    <Link
      to={`/listing/${listing.id}`}
      aria-label={t("listingCard.openAria", "Open {title}", { title: title || "vehicle listing" })}
      className="pg-rail-card"
    >
      <div className="pg-rail-card__photo">
        <VehicleThumbnail
          src={getListingImageList(listing)[0]}
          listingId={listing.id}
          source={listing.source}
          alt=""
          sizes="280px"
          className="h-full w-full object-cover"
          silhouette={silhouetteFor(listing)}
        />
      </div>
      <div className="pg-rail-card__body">
        <p className="pg-rail-card__title">
          {title}
          {listing.year ? <span className="num font-medium text-muted-foreground"> · {listing.year}</span> : null}
        </p>
        <p className="pg-rail-card__price num">{priced ? formatPrice(price) : t("listing.unlisted", "Unlisted")}</p>
        <p className="pg-rail-card__meta flex items-center justify-between gap-2">
          <span className="inline-flex min-w-0 items-center gap-1 truncate">
            {listing.district ? (
              <>
                <MapPin aria-hidden className="h-3 w-3 shrink-0" />
                {listing.district}
              </>
            ) : null}
          </span>
          {fmv && !fmv.verify_first ? (
            <span className={`shrink-0 font-semibold ${DEAL_TEXT_CLASSES[fmv.band]}`}>{fmv.shortLabel}</span>
          ) : null}
        </p>
      </div>
    </Link>
  );
}

/**
 * A horizontal row of real listings ("Similar vehicles", "In this district").
 * Scroll-snaps on touch; arrow buttons on desktop page the row by its width.
 */
export const ListingRail = memo(function ListingRail({
  listings,
  loading = false,
  label,
}: {
  listings: CarListing[];
  loading?: boolean;
  /** Accessible name of the row. */
  label: string;
}) {
  const { t } = useAppPreferences();
  const trackRef = useRef<HTMLUListElement>(null);
  const [edges, setEdges] = useState({ start: true, end: false });

  const update = useCallback(() => {
    const el = trackRef.current;
    if (!el) return;
    setEdges({ start: el.scrollLeft <= 4, end: el.scrollLeft + el.clientWidth >= el.scrollWidth - 4 });
  }, []);

  useEffect(() => {
    update();
    const el = trackRef.current;
    if (!el) return;
    el.addEventListener("scroll", update, { passive: true });
    return () => el.removeEventListener("scroll", update);
  }, [update, listings.length]);

  const page = (dir: 1 | -1) => {
    const el = trackRef.current;
    if (el) el.scrollBy({ left: dir * el.clientWidth * 0.9, behavior: scrollBehavior() });
  };

  return (
    <div className="pg-rail">
      <div className="mb-3 flex justify-end">
        <div className="pg-rail__nav">
          <button type="button" className="pg-round-btn" onClick={() => page(-1)} disabled={edges.start} aria-label={t("common.scrollLeft", "Scroll left")}>
            <ChevronLeft aria-hidden className="h-4 w-4" />
          </button>
          <button type="button" className="pg-round-btn" onClick={() => page(1)} disabled={edges.end} aria-label={t("common.scrollRight", "Scroll right")}>
            <ChevronRight aria-hidden className="h-4 w-4" />
          </button>
        </div>
      </div>
      <ul ref={trackRef} className="pg-rail__track" aria-label={label}>
        {loading && !listings.length
          ? Array.from({ length: 5 }, (_, i) => (
              <li key={i} className="pg-rail__item">
                <Skeleton className="aspect-[3/2] w-full rounded-[1.125rem]" />
                <Skeleton shape="text" className="mt-3 h-4 w-2/3" />
              </li>
            ))
          : listings.map((l) => (
              <li key={l.id} className="pg-rail__item">
                <RailCard listing={l} />
              </li>
            ))}
      </ul>
    </div>
  );
});
