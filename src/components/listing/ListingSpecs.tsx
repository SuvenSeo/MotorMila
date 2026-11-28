import type { ReactNode } from "react";
import { ShieldCheck, type LucideIcon } from "lucide-react";
import { MileageTrustChip } from "@/components/MileageTrustChip";
import { useAppPreferences } from "@/lib/appPreferences";
import type { CarListing } from "@/types/car";

export type SpecRow = {
  label: string;
  value: string;
  icon?: LucideIcon;
};

/**
 * Specs: only the fields we actually know, in two columns, then the seller's
 * own words and who is selling. A field with no value is left out, never shown
 * as a dash, so an ad with five known facts shows five rows.
 */
export function ListingSpecs({
  rows,
  listing,
  description,
  sellerHeadline,
  sellerName,
  sourceName,
  children,
}: {
  rows: SpecRow[];
  listing: Pick<CarListing, "mileage_km" | "year">;
  description?: string | null;
  sellerHeadline: string;
  sellerName: string | null;
  sourceName: string;
  /** Extra cards that belong with the specs (safety research, recall data). */
  children?: ReactNode;
}) {
  const { t } = useAppPreferences();
  return (
    <div className="space-y-5">
      {rows.length > 0 ? (
        <dl className="lp-speclist">
          {rows.map((r) => (
            <div key={r.label} className="lp-speclist__row">
              <dt>
                {r.icon ? <r.icon aria-hidden className="h-3.5 w-3.5 shrink-0 text-primary" /> : null}
                {r.label}
              </dt>
              <dd className="num">{r.value}</dd>
            </div>
          ))}
        </dl>
      ) : (
        <p className="text-footnote text-muted-foreground">
          {t("listing.specs.none", "The seller didn't list the specs. Open the original ad to check them.")}
        </p>
      )}
      <MileageTrustChip mileageKm={listing.mileage_km} year={listing.year} />

      <div className="lp-card p-5 sm:p-6">
        <h3 className="lp-subhead mb-3">{t("listing.description", "Description")}</h3>
        <p className="whitespace-pre-wrap text-body leading-[1.75] text-label-2">
          {description || t("listing.noDescription", "The seller didn't add a description. Open the original ad for full details.")}
        </p>
      </div>

      <div className="lp-card p-5 sm:p-6">
        <div className="mb-3 flex items-center gap-2">
          <ShieldCheck aria-hidden className="h-4 w-4 text-primary" />
          <h3 className="lp-subhead">{t("listing.sellerInfo", "Seller information")}</h3>
        </div>
        <p className="text-body font-bold leading-tight text-foreground">{sellerHeadline}</p>
        {sellerName ? <p className="mt-1 truncate text-caption font-medium text-muted-foreground">{sellerName}</p> : null}
        <p className="mt-2 text-caption leading-relaxed text-muted-foreground">
          {t("listing.sellerContactNote", "Contact the seller through {source}. Motormila doesn't share seller phone numbers.", {
            source: sourceName,
          })}
        </p>
      </div>

      {children}
    </div>
  );
}
