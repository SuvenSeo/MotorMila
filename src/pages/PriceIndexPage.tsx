import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { ArrowRight } from "lucide-react";
import { getPriceIndex } from "@/services/api";
import type { PriceIndexPoint } from "@/types/car";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { ErrorState } from "@/components/ui/error-state";
import { ChartCard, FaqList, PageHero, PageSection } from "@/components/page";
import { useAppPreferences } from "@/lib/appPreferences";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { QUERY_STALE } from "@/lib/queryPolicy";
import { visuals } from "@/lib/visualAssets";
import "@/styles/best-picks.css";
import "@/styles/price-index.css";

function monthName(period: string | null | undefined, locale: string): string {
  const [y, m] = String(period ?? "").split("-").map(Number);
  if (!Number.isFinite(y) || !(m >= 1 && m <= 12)) return String(period ?? "");
  return new Date(y, m - 1, 1).toLocaleDateString(locale, { month: "short", year: "numeric" });
}

function signed(pct: number | null | undefined): string {
  if (pct == null || !Number.isFinite(pct)) return "—";
  return `${pct > 0 ? "+" : ""}${pct.toFixed(1)}%`;
}

const W = 640;
const H = 220;
const PAD = { l: 40, r: 12, t: 12, b: 26 };

/** One index line per series, on a shared scale, drawn as SVG (no chart library). */
function IndexChart({
  series,
  locale,
  label,
}: {
  series: Array<{ key: string; points: PriceIndexPoint[]; emphasis?: boolean; slot?: number }>;
  locale: string;
  label: string;
}) {
  const all = series.flatMap((s) => s.points.map((p) => p.index_value));
  const periods = [...new Set(series.flatMap((s) => s.points.map((p) => p.period)))].sort();
  if (periods.length < 2 || !all.length) return null;
  const lo = Math.min(...all, 100);
  const hi = Math.max(...all, 100);
  const pad = (hi - lo) * 0.12 || 2;
  const min = lo - pad;
  const max = hi + pad;
  const x = (period: string) => PAD.l + (periods.indexOf(period) / (periods.length - 1)) * (W - PAD.l - PAD.r);
  const y = (v: number) => PAD.t + (1 - (v - min) / (max - min)) * (H - PAD.t - PAD.b);
  const ticks = [min + pad, 100, max - pad].map((v) => Math.round(v * 10) / 10);
  return (
    <svg viewBox={`0 0 ${W} ${H}`} className="pi-chart" role="img" aria-label={label}>
      {[...new Set(ticks)].map((v) => (
        <g key={v}>
          <line x1={PAD.l} x2={W - PAD.r} y1={y(v)} y2={y(v)} className={v === 100 ? "pi-chart__base" : "pi-chart__grid"} />
          <text x={PAD.l - 6} y={y(v) + 3.5} textAnchor="end" className="pi-chart__tick">
            {v}
          </text>
        </g>
      ))}
      {[periods[0], periods[periods.length - 1]].map((p, i) => (
        <text key={p} x={x(p)} y={H - 6} textAnchor={i ? "end" : "start"} className="pi-chart__tick">
          {monthName(p, locale)}
        </text>
      ))}
      {series.map((s) => (
        <path
          key={s.key}
          d={s.points.map((p, i) => `${i ? "L" : "M"}${x(p.period).toFixed(1)},${y(p.index_value).toFixed(1)}`).join(" ")}
          fill="none"
          vectorEffect="non-scaling-stroke"
          className={s.emphasis ? "pi-chart__line pi-chart__line--main" : `pi-chart__line pi-chart__line--c${s.slot ?? 1}`}
        />
      ))}
    </svg>
  );
}

/**
 * Price index: the market's overall direction, by make. The index is the
 * median asking price of the whole market with the base month set to 100, so
 * it shows direction without needing a price on every ad.
 */
export default function PriceIndexPage() {
  const { t, localeTag } = useAppPreferences();
  const query = useQuery({ queryKey: ["price-index"], queryFn: getPriceIndex, staleTime: QUERY_STALE.stats });
  const data = query.data;
  const [picked, setPicked] = useState<string[]>([]);

  const latest = data?.points?.[data.points.length - 1];
  const first = data?.points?.[0];
  const sinceBase = latest && first ? latest.index_value - first.index_value : null;
  const makes = useMemo(
    () =>
      Object.entries(data?.segments ?? {})
        .filter(([, pts]) => pts?.length)
        .map(([name, pts]) => ({ name, pts, last: pts[pts.length - 1] }))
        .sort((a, b) => a.name.localeCompare(b.name)),
    [data],
  );
  const toggle = (name: string) => setPicked((p) => (p.includes(name) ? p.filter((n) => n !== name) : [...p, name].slice(-4)));

  const series = [
    ...(data ? [{ key: "market", points: data.points, emphasis: true }] : []),
    ...picked.map((name, i) => {
      const make = makes.find((m) => m.name === name);
      return make ? { key: make.name, points: make.pts, slot: (i % 4) + 1 } : null;
    }).filter((s): s is { key: string; points: PriceIndexPoint[]; slot: number } => s !== null),
  ];

  const heroStats = latest
    ? [
        { label: t("priceIndex.stat.index", "Index"), value: latest.index_value.toFixed(1), hint: t("priceIndex.stat.base", "Base {base} = 100", { base: monthName(data?.base_period, localeTag) }) },
        { label: t("priceIndex.stat.mom", "Vs last month"), value: signed(latest.mom_change_pct), hint: monthName(latest.period, localeTag) },
        ...(latest.median_price_lkr
          ? [{ label: t("priceIndex.stat.median", "Median asking price"), value: formatPriceLkrMillions(latest.median_price_lkr), hint: latest.sample_size ? t("priceIndex.stat.ads", "{n} ads", { n: latest.sample_size.toLocaleString("en-US") }) : undefined }]
          : []),
      ]
    : undefined;

  const faq = [
    {
      q: t("priceIndex.faq.q1", "What does the index measure?"),
      a: t("priceIndex.faq.a1", "The median asking price of used vehicles across the sources we scan, with the first month set to 100. A reading of 105 means asking prices are 5% above that first month."),
    },
    {
      q: t("priceIndex.faq.q2", "Is it the price cars sell for?"),
      a: t("priceIndex.faq.a2", "No. It follows asking prices from public ads. Cars often sell for less, but the direction of asking prices is still a useful signal."),
    },
    {
      q: t("priceIndex.faq.q3", "Why is there no line yet?"),
      a: t("priceIndex.faq.a3", "A line needs at least two months. The index starts at 100 in the first month and the line appears from the second."),
    },
  ];

  return (
    <div className="pg-report">
      <PageHero
        variant="photo"
        image={visuals.priceIntelligenceBg}
        imagePosition="60% 50%"
        eyebrow={t("priceIndex.eyebrow", "Price index")}
        title={t("priceIndex.title", "Which way is the")}
        accent={t("priceIndex.accent", "market moving?")}
        body={t("priceIndex.body", "One number for the used-vehicle market, with every make beside it. The first month is 100.")}
        caption={t("priceIndex.caption", "Colombo, late afternoon. The index comes from public ads.")}
        stats={heroStats}
        actions={
          <Button asChild size="lg" variant="secondary">
            <Link to="/trends">
              {t("priceIndex.toTrends", "Prices for one model")} <ArrowRight aria-hidden />
            </Link>
          </Button>
        }
      />

      <PageSection
        id="chart"
        eyebrow={t("priceIndex.chart.eyebrow", "Index")}
        title={t("priceIndex.chart.title", "The whole market, month by month")}
        description={t("priceIndex.chart.body", "Pick up to four makes to draw beside the market line.")}
      >
        {query.isPending ? (
          <Skeleton className="h-72 w-full rounded-[1.25rem]" />
        ) : query.isError || !data?.points?.length ? (
          <ErrorState
            title={t("priceIndex.error", "The price index isn't available right now")}
            onRetry={() => void query.refetch()}
          />
        ) : (
          <>
            {makes.length ? (
              <div className="pi-chips" role="group" aria-label={t("priceIndex.chips", "Makes to compare")}>
                {makes.map((m) => (
                  <button key={m.name} type="button" className="pk-chip" aria-pressed={picked.includes(m.name)} onClick={() => toggle(m.name)}>
                    {m.name}
                  </button>
                ))}
              </div>
            ) : null}
            <ChartCard
              title={t("priceIndex.chart.card", "MotorMila price index")}
              subtitle={t("priceIndex.chart.sub", "Base {base} = 100", { base: monthName(data.base_period, localeTag) })}
              value={latest ? latest.index_value.toFixed(1) : undefined}
              badge={sinceBase != null ? <span className="text-footnote font-semibold text-muted-foreground">{sinceBase >= 0 ? "+" : ""}{sinceBase.toFixed(1)} {t("priceIndex.sinceBase", "since the base month")}</span> : undefined}
              table={{
                columns: [t("priceIndex.col.month", "Month"), t("priceIndex.col.index", "Index"), t("priceIndex.col.mom", "Vs last month")],
                rows: data.points.map((p) => [monthName(p.period, localeTag), p.index_value.toFixed(1), signed(p.mom_change_pct)]),
              }}
            >
              {data.points.length >= 2 ? (
                <>
                  <IndexChart series={series} locale={localeTag} label={t("priceIndex.chart.aria", "Price index by month")} />
                  {picked.length ? (
                    <ul className="pi-legend">
                      <li data-main>
                        <i className="pi-swatch" aria-hidden /> {t("priceIndex.legend.market", "Market")}
                      </li>
                      {picked.map((n, i) => (
                        <li key={n}>
                          <i className={`pi-swatch pi-swatch--c${(i % 4) + 1}`} aria-hidden /> {n}
                        </li>
                      ))}
                    </ul>
                  ) : null}
                </>
              ) : (
                <p className="pi-note">
                  {t("priceIndex.oneMonth", "Only the base month so far, so there is no line yet. It starts at 100 and the line appears from the second month.")}
                </p>
              )}
            </ChartCard>
          </>
        )}
      </PageSection>

      {makes.length ? (
        <PageSection
          id="makes"
          tone="surface"
          eyebrow={t("priceIndex.makes.eyebrow", "By make")}
          title={t("priceIndex.makes.title", "Every make, latest reading")}
        >
          <div className="pg-card overflow-x-auto">
            <table className="pg-table">
              <thead>
                <tr>
                  <th scope="col">{t("priceIndex.col.make", "Make")}</th>
                  <th scope="col" className="num">{t("priceIndex.col.index", "Index")}</th>
                  <th scope="col" className="num">{t("priceIndex.col.mom", "Vs last month")}</th>
                </tr>
              </thead>
              <tbody>
                {makes.map((m) => (
                  <tr key={m.name}>
                    <td>
                      <Link to={`/cars/${encodeURIComponent(m.name.toLowerCase())}`} className="lp-inline-link">
                        {m.name}
                      </Link>
                    </td>
                    <td className="num">{m.last.index_value.toFixed(1)}</td>
                    <td className="num">{signed(m.last.mom_change_pct)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </PageSection>
      ) : null}

      <PageSection id="method" eyebrow={t("priceIndex.method.eyebrow", "Method")} title={t("priceIndex.method.title", "How the index is built")}>
        {data?.methodology ? <p className="max-w-3xl text-body leading-relaxed text-muted-foreground">{data.methodology}</p> : null}
        <div className="mt-6">
          <FaqList items={faq} />
        </div>
        <p className="mt-6">
          <Link to="/how-we-price" className="lp-inline-link">
            {t("picks.how.link", "Read how we price")} <ArrowRight aria-hidden className="h-3.5 w-3.5" />
          </Link>
        </p>
      </PageSection>
    </div>
  );
}
