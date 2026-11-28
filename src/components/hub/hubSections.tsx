import type { ReactNode } from "react";
import { Link } from "react-router-dom";
import { ChartCard } from "@/components/page";
import { VehicleThumbnail } from "@/components/VehicleThumbnail";
import { useAppPreferences } from "@/lib/appPreferences";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { getListingImageList } from "@/lib/listingImage";
import { silhouetteFor } from "@/lib/vehicleSilhouette";
import type { CarListing } from "@/types/car";
import "@/styles/hubs.css";

/** A model as a photo tile: the real ad photo, its name, and its ads and average price. */
export function ModelTile({
  to,
  title,
  eyebrow,
  meta,
  listing,
}: {
  to: string;
  title: ReactNode;
  eyebrow?: ReactNode;
  meta?: ReactNode;
  listing?: CarListing | null;
}) {
  return (
    <Link to={to} className="pg-photo-card hub-tile" style={{ aspectRatio: "4 / 3" }}>
      <VehicleThumbnail
        src={listing ? getListingImageList(listing)[0] : null}
        listingId={listing?.id}
        source={listing?.source}
        alt=""
        sizes="(min-width: 1024px) 25vw, 90vw"
        className="h-full w-full object-cover"
        silhouette={listing ? silhouetteFor(listing) : undefined}
      />
      <span aria-hidden className="pg-photo-card__scrim" />
      <span className="pg-photo-card__body">
        {eyebrow ? <span className="pg-photo-card__eyebrow">{eyebrow}</span> : null}
        <span className="pg-photo-card__title">{title}</span>
        {meta ? <span className="pg-photo-card__meta">{meta}</span> : null}
      </span>
    </Link>
  );
}

export function TileGrid({ children }: { children: ReactNode }) {
  return <div className="hub-grid">{children}</div>;
}

export type BarRow = { key: string; label: string; value: number; to?: string; note?: string; highlight?: boolean };

/**
 * One horizontal bar per row (a model, a year) scaled to the largest value,
 * with a Chart/Table toggle built from the same figures. No chart library:
 * these are ranked comparisons, and bars are what they need.
 */
export function PriceBars({
  title,
  subtitle,
  rows,
  valueLabel,
  noteLabel,
}: {
  title: ReactNode;
  subtitle?: ReactNode;
  rows: BarRow[];
  valueLabel: string;
  noteLabel?: string;
}) {
  const { t } = useAppPreferences();
  const max = Math.max(1, ...rows.map((r) => r.value));
  return (
    <ChartCard
      title={title}
      subtitle={subtitle}
      table={{
        columns: [t("hub.col.name", "Name"), valueLabel, ...(noteLabel ? [noteLabel] : [])],
        rows: rows.map((r) => [r.label, formatPriceLkrMillions(r.value), ...(noteLabel ? [r.note ?? "—"] : [])]),
      }}
    >
      <ol className="hub-bars">
        {rows.map((r) => {
          const body = (
            <>
              <span className="hub-bars__label">{r.label}</span>
              <span className="hub-bars__track" aria-hidden>
                <span style={{ inlineSize: `${Math.max(3, (r.value / max) * 100)}%` }} />
              </span>
              <span className="hub-bars__value num">{formatPriceLkrMillions(r.value)}</span>
            </>
          );
          return (
            <li key={r.key} data-highlight={r.highlight ? "true" : undefined}>
              {r.to ? (
                <Link to={r.to} className="hub-bars__row">
                  {body}
                </Link>
              ) : (
                <div className="hub-bars__row">{body}</div>
              )}
            </li>
          );
        })}
      </ol>
    </ChartCard>
  );
}
