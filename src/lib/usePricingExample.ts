import { useEffect, useState } from "react";
import { PRICING_EXAMPLE_MODEL } from "@/lib/howWePrice";
import { getListingImageList } from "@/lib/listingImage";
import { isVerdictOk, resolveListingVerdict } from "@/lib/priceVerdict";
import { getListingFmv, getListings, getSimilarListings, type ListingFmvDetail } from "@/services/api";
import type { CarListing } from "@/types/car";

type Example = { listing: CarListing; fmv: ListingFmvDetail; similar: CarListing[] };

export function usePricingExample() {
  const [state, setState] = useState<"loading" | "ready" | "none">("loading");
  const [ex, setEx] = useState<Example | null>(null);
  const [total, setTotal] = useState<number | null>(null);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const { listings, total } = await getListings({ ...PRICING_EXAMPLE_MODEL, sort: "newest", page: 1 });
        if (cancelled) return;
        setTotal(Number.isFinite(total) ? total : null);
        for (const listing of listings.filter((l) => Number(l.price_lkr) > 0 && getListingImageList(l).length > 0).slice(0, 4)) {
          const fmv = await getListingFmv(listing.id);
          if (cancelled) return;
          const verdict = resolveListingVerdict(listing, fmv);
          if (!isVerdictOk(verdict) || fmv.sample_size < 8) continue;
          const similar = await getSimilarListings(listing.id).catch(() => [] as CarListing[]);
          if (cancelled) return;
          setEx({ listing, fmv, similar });
          setState("ready");
          return;
        }
        if (!cancelled) setState("none");
      } catch {
        if (!cancelled) setState("none");
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  return { state, ex, total };
}
