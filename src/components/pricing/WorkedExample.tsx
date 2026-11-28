import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ArrowRight } from "lucide-react";
import { PriceCheck } from "@/components/listing/PriceCheck";
import { VehicleThumbnail } from "@/components/VehicleThumbnail";
import { Skeleton } from "@/components/ui/skeleton";
import { useAppPreferences } from "@/lib/appPreferences";
import { formatLkrShort } from "@/lib/dealBadge";
import { fmvSummaryFromVerdict } from "@/lib/fmv";
import { getListingImageList } from "@/lib/listingImage";
import { isVerdictOk, resolveListingVerdict } from "@/lib/priceVerdict";
import { getListingFmv, getListings, getSimilarListings, formatPrice } from "@/services/api";
import type { ListingFmvDetail } from "@/services/api";
import type { CarListing } from "@/types/car";

type Example = { listing: CarListing; fmv: ListingFmvDetail; similar: CarListing[] };

/** A well-covered model, so the example always has enough comparable ads to show. */
const EXAMPLE_LANE = { make: "Toyota", model: "Aqua" };

/**
 * One real ad, scored in front of the reader: the ad, the group of ads it is
 * compared with, the typical price that group gives, and the verdict, using
 * the same Price check the listing page shows. Falls back to nothing (the page
 * reads fine without it) when no ad with a verdict can be found.
 */
export function WorkedExample() {
  const { t } = useAppPreferences();
  const [state, setState] = useState<"loading" | "ready" | "none">("loading");
  const [ex, setEx] = useState<Example | null>(null);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const { listings } = await getListings({ ...EXAMPLE_LANE, sort: "newest", page: 1 });
        for (const listing of listings.filter((l) => Number(l.price_lkr) > 0 && getListingImageList(l).length > 0).slice(0, 4)) {
          const fmv = await getListingFmv(listing.id);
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

  if (state === "none") return null;

  if (state === "loading" || !ex) {
    return (
      <div className="mb-14" aria-busy="true">
        <Skeleton className="h-72 w-full rounded-[1.25rem]" />
      </div>
    );
  }

  const { listing, fmv, similar } = ex;
  const price = Number(listing.price_lkr);
  const verdict = resolveListingVerdict(listing, fmv);
  const summary = fmvSummaryFromVerdict(price, verdict, t);
  const name = `${listing.year ?? ""} ${listing.make} ${listing.model}`.trim();

  const steps = [
    {
      n: "1",
      title: t("howPrice.ex.s1", "The ad"),
      body: t("howPrice.ex.s1b", "{name} in {district}, asking {price}.", {
        name,
        district: listing.district || t("howPrice.ex.sl", "Sri Lanka"),
        price: formatPrice(price),
      }),
    },
    {
      n: "2",
      title: t("howPrice.ex.s2", "The group it is compared with"),
      body: t("howPrice.ex.s2b", "{n} ads for the same make and model from nearby years, adjusted for mileage.", { n: fmv.sample_size }),
    },
    {
      n: "3",
      title: t("howPrice.ex.s3", "The typical price"),
      body: summary
        ? t("howPrice.ex.s3b", "The middle of that group is {fair}. That is the fair price.", { fair: formatLkrShort(summary.fmv_lkr) })
        : "",
    },
    {
      n: "4",
      title: t("howPrice.ex.s4", "The verdict"),
      body: summary?.label ?? "",
    },
  ];

  return (
    <section className="mb-16 lg:mb-24" aria-labelledby="hwp-example-title">
      <p className="pg-eyebrow">{t("howPrice.ex.eyebrow", "Worked example")}</p>
      <h2 id="hwp-example-title" className="pg-section__title mt-3">
        {t("howPrice.ex.title", "One real ad, scored step by step")}
      </h2>
      <div className="mt-8 grid gap-8 lg:grid-cols-[minmax(0,0.9fr)_minmax(0,1.1fr)] lg:items-start">
        <div>
          <Link to={`/listing/${listing.id}`} className="pg-rail-card hwp-ex-card">
            <div className="pg-rail-card__photo">
              <VehicleThumbnail
                src={getListingImageList(listing)[0]}
                listingId={listing.id}
                source={listing.source}
                alt=""
                sizes="(min-width: 1024px) 30vw, 90vw"
                className="h-full w-full object-cover"
              />
            </div>
            <div className="pg-rail-card__body">
              <p className="pg-rail-card__title">{name}</p>
              <p className="pg-rail-card__price num">{formatPrice(price)}</p>
              <p className="pg-rail-card__meta">{t("howPrice.ex.open", "Open this ad")} →</p>
            </div>
          </Link>
          <ol className="hwp-steps">
            {steps.map((s) => (
              <li key={s.n}>
                <span className="hwp-steps__n num" aria-hidden>
                  {s.n}
                </span>
                <span>
                  <strong>{s.title}</strong>
                  <span className="block text-muted-foreground">{s.body}</span>
                </span>
              </li>
            ))}
          </ol>
        </div>
        <PriceCheck
          askingLkr={price}
          listing={listing}
          verdict={verdict}
          summary={summary}
          fmv={fmv}
          comps={similar}
          rowComps={similar.slice(0, 3)}
          isLeaseTakeover={false}
        />
      </div>
      <p className="mt-6 text-caption text-muted-foreground">
        {t("howPrice.ex.note", "This is a live ad, so the numbers change as ads and prices change.")}{" "}
        <Link to="/best-picks" className="lp-inline-link">
          {t("howPrice.ex.more", "See this week's best picks")} <ArrowRight aria-hidden className="h-3.5 w-3.5" />
        </Link>
      </p>
    </section>
  );
}
