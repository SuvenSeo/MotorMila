import { useMemo } from "react";
import { formatPrice } from "@/services/api";
import type { CarListing } from "@/types/car";

/**
 * The thin band under the hero: today's asking prices, running past like a
 * trading tape. It is the same feed the rest of the page uses, so the tape
 * and the inventory can never disagree.
 */
export function MarketTicker({ listings, districts }: { listings: CarListing[]; districts: number }) {
  const rows = useMemo(
    () =>
      listings
        .filter((l) => l.price_lkr && l.price_lkr > 0)
        .slice(0, 12)
        .map((l) => ({
          id: l.id,
          name: `${l.make} ${l.model}${l.year ? ` ${l.year}` : ""}`,
          price: formatPrice(l.price_lkr as number),
          place: l.district || "Sri Lanka",
          delta: typeof l.deal_score === "number" ? l.deal_score : null,
        })),
    [listings],
  );

  if (!rows.length) return null;

  const tape = (
    <>
      {rows.map((row) => (
        <span className="sr-ticker__item" key={row.id}>
          <span className="sr-ticker__name">{row.name}</span>
          <span className="sr-ticker__price">{row.price}</span>
          <span className="sr-ticker__place">{row.place}</span>
          {row.delta !== null && Math.abs(row.delta) >= 5 ? (
            <span className={`sr-ticker__delta${row.delta > 0 ? " is-low" : " is-high"}`}>
              {row.delta > 0 ? "▼" : "▲"} {Math.abs(row.delta).toFixed(0)}%
            </span>
          ) : null}
        </span>
      ))}
    </>
  );

  return (
    <div className="sr-ticker" role="region" aria-label="Asking prices from the live feed">
      <span className="sr-ticker__label">
        <span className="sr-pulse" aria-hidden />
        Tape
      </span>
      <div className="sr-ticker__window">
        <div className="sr-ticker__track">
          <span className="sr-ticker__group">{tape}</span>
          <span className="sr-ticker__group" aria-hidden>{tape}</span>
        </div>
      </div>
      <span className="sr-ticker__count">
        {districts} districts
      </span>
    </div>
  );
}
