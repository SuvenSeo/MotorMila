import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { ArrowUpRight } from "lucide-react";
import { DISTRICT_SHAPES, DISTRICT_VIEWBOX } from "@/lib/districtMap";
import { formatPrice } from "@/services/api";
import type { DistrictPrice } from "@/types/car";
import { useAppPreferences } from "@/lib/appPreferences";
import { cn } from "@/lib/utils";

/** District pages we publish, keyed by the slug the hub expects. */
const slug = (name: string) => name.toLowerCase().normalize("NFD").replace(/[^a-z]/g, "%20");

/**
 * The island atlas: every district we hold ads for, drawn from the real
 * boundary file, shaded by asking price, with the live median printed beside
 * it. Hover or focus a district to read it.
 */
export function DistrictAtlas({ districts }: { districts: DistrictPrice[] }) {
  const { t } = useAppPreferences();
  const [active, setActive] = useState<string | null>(null);

  const data = useMemo(() => {
    const rows = districts
      .filter((d) => d.listing_count > 0)
      .map((d) => ({
        ...d,
        median: Number(d.median_price ?? d.avg_price ?? 0),
        slug: slug(d.district),
      }))
      .filter((d) => d.median > 0)
      .sort((a, b) => b.median - a.median);
    return rows;
  }, [districts]);

  const byName = useMemo(() => new Map(data.map((d) => [d.district.toLowerCase(), d])), [data]);
  if (data.length < 3) return null;

  const min = Math.min(...data.map((d) => d.median));
  const max = Math.max(...data.map((d) => d.median));
  const shaded = (median: number) => (max === min ? 0.5 : (median - min) / (max - min));

  const current = active ? byName.get(active.toLowerCase()) : null;

  return (
    <div className="sr-atlas">
      <div className="sr-atlas__map">
        <svg viewBox={DISTRICT_VIEWBOX} role="group" aria-label={t("showroom.atlas.mapLabel", "Sri Lanka districts by median asking price")}>
          {DISTRICT_SHAPES.map((shape) => {
            const row = byName.get(shape.name.toLowerCase());
            const isActive = active?.toLowerCase() === shape.name.toLowerCase();
            return (
              <path
                key={shape.name}
                d={shape.d}
                className={cn("sr-atlas__shape", row ? "has-data" : "no-data", isActive && "is-active")}
                style={
                  row
                    ? ({ "--fill": 0.18 + shaded(row.median) * 0.62 } as React.CSSProperties)
                    : undefined
                }
                tabIndex={row ? 0 : -1}
                role={row ? "button" : undefined}
                aria-label={row ? `${row.district}: median ${formatPrice(row.median)}, ${row.listing_count.toLocaleString()} ads` : undefined}
                onMouseEnter={() => row && setActive(row.district)}
                onMouseLeave={() => setActive(null)}
                onFocus={() => row && setActive(row.district)}
                onBlur={() => setActive(null)}
              />
            );
          })}
          {DISTRICT_SHAPES.filter((s) => byName.has(s.name.toLowerCase())).map((shape) => (
            <circle key={`dot-${shape.name}`} cx={shape.cx} cy={shape.cy} r={2.4} className="sr-atlas__dot" />
          ))}
        </svg>

        <div className="sr-atlas__legend">
          <span className="sr-atlas__legend-ramp" aria-hidden />
          <span className="sr-atlas__legend-label">
            {formatPrice(min)} — {formatPrice(max)}
          </span>
          <span className="sr-atlas__legend-note">
            {t("showroom.atlas.legend", "Median asking price")}
          </span>
          <span className="sr-atlas__legend-nodata">
            {t("showroom.atlas.noDataLegend", "Dashed · no ads yet")}
          </span>
        </div>

        {current ? (
          <div className="sr-atlas__tip" aria-live="polite">
            <span className="sr-atlas__tip-name">{current.district}</span>
            <span className="sr-atlas__tip-price">{formatPrice(current.median)}</span>
            <span className="sr-atlas__tip-meta">
              {t("showroom.atlas.ads", "{n} ads", { n: current.listing_count })}
              {current.top_model ? ` · ${current.top_model}` : ""}
            </span>
          </div>
        ) : null}
      </div>

      <ol className="sr-atlas__list">
        {data.slice(0, 6).map((row, i) => (
          <li key={row.district}>
            <Link
              to={`/district/${row.slug}`}
              className={cn("sr-atlas__row", active?.toLowerCase() === row.district.toLowerCase() && "is-active")}
              onMouseEnter={() => setActive(row.district)}
              onMouseLeave={() => setActive(null)}
              onFocus={() => setActive(row.district)}
              onBlur={() => setActive(null)}
            >
              <span className="sr-atlas__index">{String(i + 1).padStart(2, "0")}</span>
              <span className="sr-atlas__name">{row.district}</span>
              <span className="sr-atlas__bar" aria-hidden>
                <span style={{ width: `${Math.max(3, shaded(row.median) * 100)}%` }} />
              </span>
              <span className="sr-atlas__count">
                {t("showroom.atlas.ads", "{n} ads", { n: row.listing_count.toLocaleString() })}
              </span>
              <span className="sr-atlas__price">{formatPrice(row.median)}</span>
              <ArrowUpRight aria-hidden className="sr-atlas__arrow" />
            </Link>
          </li>
        ))}
      </ol>
    </div>
  );
}
