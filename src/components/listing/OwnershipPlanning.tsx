import { Link } from "react-router-dom";
import { ArrowRight } from "lucide-react";
import { CashToOwnStrip } from "@/components/CashToOwnStrip";
import { LeaseCalculator } from "@/components/LeaseCalculator";
import { TaxBreakdown } from "@/components/TaxBreakdown";
import { buttonVariants } from "@/components/ui/button-variants";
import { useAppPreferences } from "@/lib/appPreferences";
import { inferFinanceClass } from "@/lib/cashToOwn";
import type { ImportFuelType } from "@/lib/importTaxModel";
import { cn } from "@/lib/utils";
import type { CarListing } from "@/types/car";

/**
 * What the car costs to own, beyond the asking price: cash needed up front, a
 * finance planner and, for a car that is still unregistered, the import duty
 * stack. A lease takeover gets one honest sentence instead, because its price
 * isn't the full price.
 */
export function OwnershipPlanning({
  listing,
  priceLkr,
  isLeaseTakeover,
  importFuelType,
  engineCc,
}: {
  listing: Pick<CarListing, "condition" | "fuel_type" | "year" | "engine_cc">;
  priceLkr: number;
  isLeaseTakeover: boolean;
  importFuelType: ImportFuelType;
  engineCc: number | null | undefined;
}) {
  const { t } = useAppPreferences();

  if (isLeaseTakeover) {
    return (
      <section className="lp-card cv-section p-5 sm:p-6" aria-labelledby="lp-own-title">
        <h3 id="lp-own-title" className="lp-subhead">
          {t("listing.ownershipPlanning", "Ownership planning")}
        </h3>
        <p className="mt-2 text-footnote leading-relaxed text-muted-foreground">
          {t(
            "listing.leaseNoFinance",
            "Finance estimates are hidden: the price on a lease takeover isn't the full price. Ask the seller for the settlement letter from the finance company first.",
          )}
        </p>
      </section>
    );
  }

  // brand_new already covers API-normalized "unregistered"/new imports
  const isUnregistered = listing.condition === "brand_new" || (typeof listing.year === "number" && listing.year >= 2025);
  const financeClass = inferFinanceClass({ condition: listing.condition, fuelType: listing.fuel_type, year: listing.year });

  return (
    <section className="cv-section space-y-4" aria-labelledby="lp-own-title">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h3 id="lp-own-title" className="lp-subhead">
          {t("listing.ownershipPlanning", "Ownership planning")}
        </h3>
        <Link to="/afford" className="lp-inline-link">
          {t("listing.whatCanIAfford", "What else fits my budget?")}
        </Link>
      </div>
      <CashToOwnStrip priceLkr={priceLkr} financeClass={financeClass} />
      <div className="grid items-start gap-4 md:grid-cols-2">
        <LeaseCalculator price={priceLkr} financeClass={financeClass} />
        {isUnregistered ? (
          <TaxBreakdown price={priceLkr} engineCapacity={engineCc} initialFuelType={importFuelType} />
        ) : (
          <div className="lp-card flex flex-col gap-4 p-5 sm:p-6">
            <div>
              <h4 className="lp-subhead">{t("listing.importDutyTax", "Import duty and tax")}</h4>
              <p className="mt-2 text-footnote leading-relaxed text-label-2">
                {t(
                  "listing.importDutyRegistered",
                  "This vehicle is already registered in Sri Lanka, so import duty doesn't apply to buying it. Curious what importing the same spec fresh would cost under today's gazette?",
                )}
              </p>
            </div>
            <Link
              to={`/calculator?tab=landed-cost&fuel=${importFuelType}${typeof listing.engine_cc === "number" ? `&cc=${listing.engine_cc}` : ""}`}
              className={cn(buttonVariants({ variant: "secondary", size: "sm" }), "w-fit no-underline")}
            >
              {t("listing.modelFreshImport", "Model a fresh import")} <ArrowRight aria-hidden />
            </Link>
          </div>
        )}
      </div>
    </section>
  );
}
