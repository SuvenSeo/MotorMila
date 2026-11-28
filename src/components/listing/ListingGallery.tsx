import { Calendar, Clock, Database, ExternalLink, MapPin } from "lucide-react";
import { ListingImageCarousel } from "@/components/ListingImageCarousel";
import { useAppPreferences } from "@/lib/appPreferences";
import type { Silhouette } from "@/lib/vehicleSilhouette";
import type { CarListing } from "@/types/car";

/**
 * The listing's photo stage: the filmstrip (4:3 frames, the next photo peeks
 * in on md+, swipe / arrows / keys, tap for the full-screen viewer), the
 * source credit, the no-photo state, and the district / tracked / listed
 * chips under it. The WebGL morph is kept: this only moves its markup.
 */
export function ListingGallery({
  listing,
  displayName,
  galleryImages,
  heroPlaceholder,
  heroPainted,
  onHeroPaint,
  silhouette,
  sourceName,
  listingUrl,
  trackedDays,
  listedDateTime,
}: {
  listing: CarListing;
  displayName: string;
  galleryImages: string[];
  /** The card's already-decoded photo, handed over for the open transition. */
  heroPlaceholder: string | null;
  heroPainted: boolean;
  onHeroPaint: () => void;
  silhouette: Silhouette;
  sourceName: string;
  listingUrl: string | null;
  trackedDays: number | null;
  listedDateTime: string | null;
}) {
  const { t } = useAppPreferences();
  return (
    <div
      data-listing-gallery
      data-hero-ph={heroPlaceholder ? "" : undefined}
      data-single={galleryImages.length <= 1 ? "" : undefined}
      className="lp-gallery cine-gallery"
    >
      <div className="cine-gallery__frame group">
        {heroPlaceholder && (
          // The card's photo (already decoded): shows under the hero
          // until the full-size photo lands, and is what the card → listing
          // View Transition morphs into when the hero isn't ready yet.
          <img
            src={heroPlaceholder}
            alt=""
            aria-hidden
            data-listing-hero-ph=""
            referrerPolicy="no-referrer"
            className="cine-gallery__ph"
          />
        )}
        {!heroPlaceholder && galleryImages.length > 0 && !heroPainted && (
          // No card photo to hand over (a shared link, a reload): a quiet
          // plate holds the frame while the full-size photo decodes.
          <div aria-hidden className="lp-hero-load" />
        )}
        <ListingImageCarousel
          images={galleryImages}
          listingId={listing.id}
          alt={displayName}
          variant="detail"
          morph
          source={listing.source}
          silhouette={silhouette}
          priority
          onHeroPaint={onHeroPaint}
          className="relative w-full"
          frameClassName="h-[var(--g-h)]"
          slideClassName="cine-gallery__slide"
          trackClassName="cine-gallery__track"
        />
        {/* Source credit for hotlinked photos. Fixed bright blue: sits on a dark scrim. */}
        <span className="cine-gallery__credit vt-overlay pointer-events-none absolute left-3 top-3 z-10 flex items-center gap-1 rounded-full border border-white/10 bg-black/60 px-2.5 py-1 text-caption font-semibold text-[#6CB8FF]">
          <Database aria-hidden className="h-3 w-3" /> {t("listingImage.credit", "Photo: {source}", { source: sourceName })}
        </span>
        <div className="cine-nophoto">
          <p className="cine-eyebrow cine-surface-eyebrow">{t("listing.noPhoto.kicker", "No photos on Motormila")}</p>
          <p className="cine-display text-title3 text-white">{displayName}</p>
          {listingUrl && (
            <a
              href={listingUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="mt-1 inline-flex min-h-9 items-center gap-1.5 rounded-full border border-white/20 bg-black/40 px-3.5 text-caption font-semibold text-white no-underline hover:bg-white/10"
            >
              {t("listing.noPhoto.cta", "See the photos on {source}", { source: sourceName })}
              <ExternalLink aria-hidden className="h-3.5 w-3.5" />
            </a>
          )}
        </div>
      </div>
      <div className="mt-4 flex flex-wrap items-center gap-2">
        {listing.district && (
          <span className="inline-flex h-8 items-center gap-1.5 rounded-full border border-border bg-surface-2/70 px-3 text-caption font-medium text-muted-foreground">
            <MapPin aria-hidden className="h-3.5 w-3.5 text-primary-bright" /> {listing.district}
          </span>
        )}
        {trackedDays && (
          <span className="num inline-flex h-8 items-center gap-1.5 rounded-full border border-border bg-surface-2/70 px-3 text-caption font-medium text-muted-foreground">
            <Clock aria-hidden className="h-3.5 w-3.5 text-primary-bright" /> {t("listing.tracked", "Tracked {days}", { days: `${trackedDays}d` })}
          </span>
        )}
        {listedDateTime && (
          <span
            className="num inline-flex h-8 items-center gap-1.5 rounded-full border border-border bg-surface-2/70 px-3 text-caption font-medium text-muted-foreground"
            title={t("listing.listedTitle", "When Motormila first spotted this ad — usually within hours of it going live on the source site.")}
          >
            <Calendar aria-hidden className="h-3.5 w-3.5 text-primary-bright" /> {t("listing.listed", "Listed {date}", { date: listedDateTime })}
          </span>
        )}
      </div>
    </div>
  );
}
