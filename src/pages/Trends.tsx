import { Suspense, memo, startTransition, useCallback, useEffect, useMemo, useRef, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { getMakes, getModels, getPriceTrendSeries, getHybridBands, getListings, getPriceIndex } from "@/services/api";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { ErrorState } from "@/components/ui/error-state";
import { PageHero, PageSection, ReportLayout, ListingRail, FaqList } from "@/components/page";
import { LaneBar } from "@/components/trends/LaneBar";
import { LaneDistricts } from "@/components/trends/LaneDistricts";
import { MarketIndex } from "@/components/trends/MarketIndex";
import { DrawnMarketIndex } from "@/components/trends/DrawnMarketIndex";
import { HybridBands } from "@/components/trends/HybridBands";
import { visuals } from "@/lib/visualAssets";
import { formatPriceLkrMillions } from "@/lib/formatting";
import { SRI_LANKA_DISTRICTS } from "@/data/districts";
import { lazyWithRetry } from "@/lib/lazyWithRetry";
import { canonicalizeMake, canonicalizeModel } from "@/lib/makeNormalization";
import { ImportEraPublicSection } from "@/components/ImportEraPublicSection";
import { DeferredSection } from "@/components/DeferredSection";
import { FreePlanBanner } from "@/components/FreePlanBanner";
import { UpgradePrompt } from "@/components/UpgradePrompt";
import { ProFeatureLock } from "@/components/ProFeatureLock";
import { useAppPreferences } from "@/lib/appPreferences";
import { useAuth } from "@/lib/authContext";
import { FREE_TRENDS_MONTHS, freePlanText, hasFullPlatformAccess, takeLastMonths } from "@/lib/planLimits";
import type { CarListing, FilterState, HybridBandsData, PriceIndex, PriceTrendPoint } from "@/types/car";
import "@/styles/trends.css";

// Recharts (chart-vendor) sits behind its own chunk: the hero chart loads once
// the route has painted, not as part of the Trends bundle.
const PriceHistoryChart = lazyWithRetry(() =>
  import("@/components/PriceHistoryChart").then((mod) => ({ default: mod.PriceHistoryChart })),
);

const LANE_KEYS = ["make", "model", "condition", "district"] as const;
type LaneField = (typeof LANE_KEYS)[number];

const CONDITION_VALUES = new Set(["used", "reconditioned", "brand_new"]);

/** The lane the URL asks for, with catalogue casing and defaults folded away. */
function laneFromSearch(params: URLSearchParams): Record<LaneField, string> {
  const condition = params.get("condition") ?? "";
  const district = (params.get("district") ?? "").trim();
  return {
    make: canonicalizeMake(params.get("make")) ?? "",
    model: canonicalizeModel(params.get("model")),
    condition: CONDITION_VALUES.has(condition) ? condition : "all",
    district: SRI_LANKA_DISTRICTS.find((name) => name.toLowerCase() === district.toLowerCase()) ?? "all",
  };
}

function laneKeyFor(make: string, model: string, condition: string, district: string): string {
  return [make, model, condition, district].join("|");
}

export default function Trends() {
  const { t, language } = useAppPreferences();
  const { hasProAccess, isAdmin } = useAuth();
  const fullAccess = hasFullPlatformAccess({ hasProAccess, isAdmin });
  const [searchParams, setSearchParams] = useSearchParams();
  const laneQuery = useMemo(() => laneFromSearch(searchParams), [searchParams]);
  const { make: selectedMake, model: selectedModel, condition, district } = laneQuery;
  const [makes, setMakes] = useState<{ make: string; count: number }[]>([]);
  const [modelsList, setModelsList] = useState<{ model: string; count: number }[]>([]);
  const [modelsMake, setModelsMake] = useState("");
  const [makesFailed, setMakesFailed] = useState(false);
  const [modelsFailed, setModelsFailed] = useState(false);
  const [catalogReloadKey, setCatalogReloadKey] = useState(0);
  const [trendData, setTrendData] = useState<PriceTrendPoint[]>([]);
  const [loadedLane, setLoadedLane] = useState<string | null>(null);
  const [coverageNote, setCoverageNote] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [trendReloadKey, setTrendReloadKey] = useState(0);

  const [hybridBands, setHybridBands] = useState<HybridBandsData | null>(null);
  const [hybridLoading, setHybridLoading] = useState(false);
  const [hybridError, setHybridError] = useState<string | null>(null);
  const [marketIndex, setMarketIndex] = useState<PriceIndex | null>();
  const marketIndexRequest = useRef<Promise<PriceIndex>>();

  useEffect(() => {
    let cancelled = false;
    marketIndexRequest.current ??= getPriceIndex();
    marketIndexRequest.current
      .then((data) => {
        if (!cancelled) setMarketIndex(data);
      })
      .catch(() => {
        if (!cancelled) setMarketIndex(null);
      });
    return () => { cancelled = true; };
  }, []);

  const setLane = useCallback(
    (patch: Partial<Record<LaneField, string>>, opts?: { replace?: boolean }) => {
      setSearchParams(
        (prev) => {
          const next = new URLSearchParams(prev);
          for (const key of LANE_KEYS) {
            if (!(key in patch)) continue;
            const value = String(patch[key] ?? "").trim();
            if (!value || value === "all") next.delete(key);
            else next.set(key, value);
          }
          return next;
        },
        { replace: Boolean(opts?.replace), preventScrollReset: true },
      );
    },
    [setSearchParams],
  );

  // Free: ignore district/condition filters (Pro depth).
  const effectiveCondition = fullAccess ? condition : "all";
  const effectiveDistrict = fullAccess ? district : "all";
  const visibleTrendData = fullAccess
    ? trendData
    : takeLastMonths(trendData, FREE_TRENDS_MONTHS);
  // Models only count for the make they were fetched for, so a make switch
  // never flashes the outgoing make's models into the URL.
  const models = useMemo(
    () => (modelsMake === selectedMake ? modelsList : []),
    [modelsMake, selectedMake, modelsList],
  );

  useEffect(() => {
    let c = false;
    setMakesFailed(false);
    getMakes()
      .then((items) => { if (!c) setMakes(items); })
      .catch(() => { if (!c) setMakesFailed(true); });
    return () => { c = true; };
  }, [catalogReloadKey]);

  useEffect(() => {
    if (!selectedMake) { setModelsList([]); setModelsMake(""); setModelsFailed(false); return; }
    let c = false;
    setModelsList([]);
    setModelsMake("");
    setModelsFailed(false);
    getModels(selectedMake)
      .then((items) => { if (!c) { setModelsList(items); setModelsMake(selectedMake); } })
      .catch(() => { if (!c) setModelsFailed(true); });
    return () => { c = true; };
  }, [selectedMake, catalogReloadKey]);

  // The URL is the lane's source of truth; fold it onto real catalogue values
  // once they arrive, falling back to the top lane when it names none.
  useEffect(() => {
    if (!makes.length) return;
    const match = makes.find((row) => row.make.toLowerCase() === selectedMake.toLowerCase());
    if (!match) {
      setLane({ make: makes[0].make, model: "" }, { replace: true });
      return;
    }
    if (match.make !== selectedMake) setLane({ make: match.make }, { replace: true });
  }, [makes, selectedMake, setLane]);

  useEffect(() => {
    if (!selectedMake || !models.length) return;
    const match = models.find((row) => row.model.toLowerCase() === selectedModel.toLowerCase());
    if (!match) {
      setLane({ model: models[0].model }, { replace: true });
      return;
    }
    if (match.model !== selectedModel) setLane({ model: match.model }, { replace: true });
  }, [selectedMake, selectedModel, models, setLane]);

  useEffect(() => {
    if (!selectedMake || !selectedModel) {
      setTrendData([]);
      setLoadedLane(null);
      setCoverageNote(null);
      setError(null);
      return;
    }
    let c = false;
    const requested = laneKeyFor(selectedMake, selectedModel, effectiveCondition, effectiveDistrict);
    setLoading(true); setError(null);
    getPriceTrendSeries(
      selectedMake,
      selectedModel,
      effectiveCondition !== "all" ? effectiveCondition : undefined,
      effectiveDistrict !== "all" ? effectiveDistrict : undefined,
    )
      // The series lands as a transition: the chart + KPI re-render is
      // time-sliced instead of one long task on the data's arrival.
      .then((s) => { if (!c) startTransition(() => { setTrendData(s.points); setLoadedLane(requested); setCoverageNote(s.coverage_note); setLoading(false); }); })
      .catch(() => {
        if (!c) {
          setError(t("trends.loadError", "Unable to load trend data."));
          setLoading(false);
        }
      });
    return () => { c = true; };
  }, [selectedMake, selectedModel, effectiveCondition, effectiveDistrict, trendReloadKey, t]);

  useEffect(() => {
    let c = false;
    setHybridLoading(true);
    setHybridError(null);
    getHybridBands()
      .then((data) => { if (!c) startTransition(() => setHybridBands(data)); })
      .catch(() => { if (!c) setHybridError(t("trends.hybridError", "Hybrid band data temporarily unavailable.")); })
      .finally(() => { if (!c) setHybridLoading(false); });
    return () => { c = true; };
  }, [t]);

  const chartTitle = selectedMake && selectedModel ? `${selectedMake} ${selectedModel}` : t("trends.selectLane", "Select a lane");
  const emptyMessage = !selectedMake || !selectedModel
    ? t("trends.selectToLoad", "Select make and model to load price history.")
    : t("trends.noData", "No trend data for this combination yet.");
  const hasNarrow = effectiveDistrict !== "all" || effectiveCondition !== "all";
  const catalogError = makesFailed
    ? t("trends.catalogErrorMakes", "We couldn't load the make list. Check your connection and try again.")
    : modelsFailed
      ? t("trends.catalogErrorModels", "We couldn't load the models for this make. Check your connection and try again.")
      : null;
  // A failed fetch keeps the last series only while it still describes the
  // lane on screen; a failure on a new lane shows just the error.
  const laneKey = laneKeyFor(selectedMake, selectedModel, effectiveCondition, effectiveDistrict);
  const chartPoints = !error || loadedLane === laneKey ? visibleTrendData : [];
  const showChart = !error || chartPoints.length > 0;
  const retryTrend = () => setTrendReloadKey((key) => key + 1);
  const retryCatalog = () => setCatalogReloadKey((key) => key + 1);

  const resetNarrow = () => setLane({ condition: "all", district: "all" });
  const chartCoverage =
    language !== "en" && trendData.length > 1 && coverageNote && coverageNote.startsWith("Monthly medians")
      ? t("trends.coverageNote", coverageNote, { from: trendData[0].month, to: trendData[trendData.length - 1].month })
      : coverageNote;

  const lane = selectedMake && selectedModel ? `${selectedMake} ${selectedModel}` : null;
  const sections = [
    { id: "history", label: t("trends.tab.history", "History") },
    ...(lane
      ? [
          { id: "districts", label: t("trends.tab.districts", "Districts") },
          { id: "for-sale", label: t("trends.tab.forSale", "For sale") },
        ]
      : []),
    { id: "market", label: t("trends.tab.market", "Whole market") },
    { id: "hybrid", label: t("trends.tab.hybrid", "Hybrid tax") },
    { id: "eras", label: t("trends.tab.eras", "Import eras") },
  ];
  const faq = [
    {
      q: t("trends.faq.q1", "Are these sale prices?"),
      a: t("trends.faq.a1", "No. They are asking prices from public ads in Sri Lanka. Cars often sell for less than they are advertised for, so treat the figures as the top of a negotiation."),
    },
    {
      q: t("trends.faq.q2", "Why the median and not the average?"),
      a: t("trends.faq.a2", "The median is the middle ad of the month. One mistyped or wildly optimistic price can drag an average a long way, but it barely moves the median."),
    },
    {
      q: t("trends.faq.q3", "How often does this update?"),
      a: t("trends.faq.a3", "Ads are read every day. Each point on the chart is one month, so the latest month keeps moving until it closes."),
    },
  ];

  return (
    <ReportLayout
      sections={sections}
      hero={
        <PageHero
          variant="photo"
          image={visuals.priceIntelligenceBg}
          imagePosition="60% 50%"
          eyebrow={t("trends.eyebrow", "Trend studio")}
          title={t("trends.cine.lead", "Where prices")}
          accent={t("trends.cine.accent", "are heading.")}
          caption={t("trends.caption", "Colombo, late afternoon. Every price here comes from a public ad.")}
        >
          <LaneBar
            makes={makes.map((m) => m.make)}
            models={models.map((m) => m.model)}
            make={selectedMake}
            model={selectedModel}
            condition={condition}
            district={district}
            fullAccess={fullAccess}
            onChange={(patch) => setLane(patch)}
            onReset={hasNarrow ? resetNarrow : undefined}
          />
          {catalogError ? (
            <p className="tr-hero-error" role="alert">
              {catalogError}{" "}
              <button type="button" onClick={retryCatalog}>
                {t("common.retry", "Try again")}
              </button>
            </p>
          ) : null}
          <TrendHeadline lane={lane} points={visibleTrendData} loading={loading || (!selectedModel && makes.length === 0 && !catalogError)} />
        </PageHero>
      }
    >
      <DrawnMarketIndex points={marketIndex?.points} />
      <PageSection
        id="history"
        title={t("trends.section.history", "Price history")}
        description={
          lane
            ? t("trends.medianNote", "Median advertised prices grouped by month from the public Sri Lanka snapshot.")
            : t("trends.chooseLane", "Choose a make and model to render the trajectory.")
        }
      >
        <FreePlanBanner />
        <div className="space-y-5">
          {error ? (
            <ErrorState
              className="rounded-card border border-deal-caution/30 bg-surface-2 py-6"
              title={error}
              body={chartPoints.length > 0 ? t("trends.loadErrorKeep", "Showing the last series that loaded. Check your connection and try again.") : undefined}
              onRetry={retryTrend}
            />
          ) : null}
          {showChart ? (
            <Suspense fallback={<Skeleton shape="chart" className="h-72 sm:h-96" />}>
              <PriceHistoryChart
                variant="cinematic"
                title={chartTitle}
                points={chartPoints}
                isLoading={loading}
                coverageNote={chartCoverage}
                emptyMessage={emptyMessage}
                emptyActionLabel={hasNarrow ? t("trends.broadenFilters", "Broaden filters") : undefined}
                onEmptyAction={hasNarrow ? resetNarrow : undefined}
              />
            </Suspense>
          ) : null}
          <MonthTable points={chartPoints} />
          {!fullAccess ? <UpgradePrompt title={freePlanText(t, "trendsTitle")} body={freePlanText(t, "trendsBody")} variant="strip" /> : null}
        </div>
      </PageSection>

      {lane ? (
        <>
          <PageSection
            id="districts"
            tone="surface"
            title={t("trends.districts.title", "Where it's listed")}
            description={t("trends.districts.body", "Ads for {lane} by district, with each district's average asking price.", { lane })}
          >
            <LaneDistricts make={selectedMake} model={selectedModel} />
          </PageSection>

          <PageSection
            id="for-sale"
            title={t("trends.forSale.title", "On sale now")}
            description={t("trends.forSale.body", "The newest {lane} ads, each checked against similar cars.", { lane })}
            actions={
              <Button asChild variant="secondary" size="sm">
                <Link to={`/?make=${encodeURIComponent(selectedMake)}&model=${encodeURIComponent(selectedModel)}#market`}>
                  {t("trends.forSale.all", "See all on sale")}
                </Link>
              </Button>
            }
          >
            <LaneListings make={selectedMake} model={selectedModel} condition={effectiveCondition} district={effectiveDistrict} lane={lane} />
          </PageSection>
        </>
      ) : null}

      <PageSection
        id="market"
        tone="surface"
        title={t("trends.market.title", "The whole market")}
        description={t("trends.market.body", "The MotorMila price index tracks the median asking price of every car on sale, so you can tell a model's move from the market's.")}
      >
        <MarketIndex make={selectedMake} data={marketIndex} />
      </PageSection>

      <PageSection
        id="hybrid"
        title={t("trends.section.hybrid", "Hybrid tax bands")}
        description={t("trends.hybridLede", "What hybrids ask on either side of the 1,500 cc excise cliff, and what each band pays in excise.")}
      >
        <HybridBands
          data={hybridBands}
          loading={hybridLoading}
          error={hybridError}
          locked={
            fullAccess ? undefined : (
              <ProFeatureLock label={t("pro.lock.hybridTitle", "Hybrid tax bands — Pro")}>
                <span />
              </ProFeatureLock>
            )
          }
        />
      </PageSection>

      <PageSection id="eras" tone="surface">
        {/* Mounts near the viewport or once idle, so its fetch is not part of first load. */}
        <DeferredSection lazy minHeight={420}>
          <ImportEraPublicSection />
        </DeferredSection>
      </PageSection>

      <PageSection id="questions" title={t("trends.faq.title", "About these prices")}>
        <FaqList items={faq} />
      </PageSection>
    </ReportLayout>
  );
}

// ─── Page furniture ───────────────────────────────────────────────────────────

/** Every month of the visible series as a plain table (the chart's figures, readable and copyable). */
function MonthTable({ points }: { points: PriceTrendPoint[] }) {
  const { t } = useAppPreferences();
  if (points.length < 2) return null;
  return (
    <details className="tr-months">
      <summary>{t("trends.months.toggle", "Monthly figures")}</summary>
      <div className="tr-months__wrap">
        <table className="pg-table">
          <thead>
            <tr>
              <th scope="col">{t("trends.months.month", "Month")}</th>
              <th scope="col" className="num">{t("trends.months.median", "Median")}</th>
              <th scope="col" className="num">{t("trends.months.average", "Average")}</th>
              <th scope="col" className="num">{t("trends.months.ads", "Ads")}</th>
            </tr>
          </thead>
          <tbody>
            {[...points].reverse().map((p) => (
              <tr key={p.month}>
                <th scope="row">{p.month}</th>
                <td className="num">{formatPriceLkrMillions(p.median_price)}</td>
                <td className="num">{formatPriceLkrMillions(p.avg_price)}</td>
                <td className="num">{Number(p.sample_count || 0).toLocaleString("en-US")}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </details>
  );
}

/** The newest ads for the lane, as a rail of real listing cards. */
function LaneListings({ make, model, condition, district, lane }: { make: string; model: string; condition: string; district: string; lane: string }) {
  const { t } = useAppPreferences();
  const [rows, setRows] = useState<CarListing[]>([]);
  const [state, setState] = useState<"loading" | "ready" | "error">("loading");
  useEffect(() => {
    let cancelled = false;
    setState("loading");
    getListings({
      make,
      model,
      sort: "newest",
      page: 1,
      ...(condition !== "all" ? { condition: condition as FilterState["condition"] } : {}),
      ...(district !== "all" ? { district } : {}),
    })
      .then((r) => {
        if (cancelled) return;
        setRows(r.listings.slice(0, 12));
        setState("ready");
      })
      .catch(() => {
        if (!cancelled) setState("error");
      });
    return () => {
      cancelled = true;
    };
  }, [make, model, condition, district]);
  if (state !== "loading" && !rows.length) {
    return <p className="tr-note">{t("trends.forSale.empty", "No {lane} ads on sale right now.", { lane })}</p>;
  }
  return <ListingRail listings={rows} loading={state === "loading"} label={t("trends.forSale.title", "On sale now")} />;
}

/**
 * The header's hero insight: one sentence on the selected lane's real
 * movement across the visible window, with its latest median. Nothing is
 * shown that the series doesn't hold.
 */
const TrendHeadline = memo(function TrendHeadline({ lane, points, loading }: { lane: string | null; points: PriceTrendPoint[]; loading: boolean }) {
  const { t } = useAppPreferences();
  const facts = useMemo(() => {
    const clean = points
      .filter((p) => Number.isFinite(Number(p.median_price)) && Number(p.median_price) > 0)
      .sort((a, b) => String(a.month).localeCompare(String(b.month)));
    if (clean.length < 2) return null;
    const first = clean[0];
    const last = clean[clean.length - 1];
    const pct = ((Number(last.median_price) - Number(first.median_price)) / Number(first.median_price)) * 100;
    const ads = clean.reduce((a, p) => a + (Number(p.sample_count) || 0), 0);
    const [y, mo] = String(first.month).split("-").map(Number);
    const since = Number.isFinite(y) && mo >= 1 && mo <= 12 ? new Date(y, mo - 1, 1).toLocaleDateString("en-GB", { month: "short", year: "numeric" }) : first.month;
    return { pct, median: Number(last.median_price), ads, since };
  }, [points]);

  let sentence: string;
  if (!lane) sentence = t("trends.cine.none", "Pick a make and model to see how its asking prices have moved.");
  else if (loading && !facts) sentence = t("trends.cine.loading", "Reading the market…");
  else if (!facts) sentence = t("trends.cine.none", "Pick a make and model to see how its asking prices have moved.");
  else {
    const pctText = `${Math.abs(facts.pct).toFixed(1)}%`;
    sentence = Math.abs(facts.pct) < 1
      ? t("trends.cine.flat", "{lane} asking prices have held steady since {month}.", { lane, month: facts.since })
      : facts.pct > 0
        ? t("trends.cine.up", "{lane} asking prices are up {pct} since {month}.", { lane, pct: pctText, month: facts.since })
        : t("trends.cine.down", "{lane} asking prices are down {pct} since {month}.", { lane, pct: pctText, month: facts.since });
  }
  const tone = !facts || Math.abs(facts.pct) < 1 ? "flat" : facts.pct > 0 ? "up" : "down";

  return (
    <div className="tr-headline" aria-live="polite">
      {facts ? (
        <p className="tr-headline__figure">
          <span className="tr-headline__value num">{formatPriceLkrMillions(facts.median)}</span>
          <span className="tr-headline__basis">
            {t("trends.cine.basis", "Median asking price · {n} ads tracked", { n: facts.ads.toLocaleString("en-US") })}
          </span>
        </p>
      ) : null}
      <p className="tr-headline__sentence">
        {facts ? (
          <span aria-hidden className="tr-change" data-tone={tone}>
            {tone === "up" ? "▲" : tone === "down" ? "▼" : "■"}
          </span>
        ) : null}
        {sentence}
      </p>
    </div>
  );
});

