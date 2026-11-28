import { useEffect, useMemo, useState } from "react";
import { VERIFY_BELOW_PCT } from "@/lib/priceVerdict";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { m } from "motion/react";
import { cleanDistrict, isPlausiblePriceDrop } from "@/lib/dataSanity";
import { ArrowRight, Lock } from "lucide-react";
import { getListings, getPriceDrops, formatPrice } from "@/services/api";
import type { CarListing, FilterState, PriceDropItem } from "@/types/car";

import { ErrorState } from "@/components/ui/error-state";
import { cardVariants } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Skeleton } from "@/components/ui/skeleton";
import { SegmentedControl } from "@/components/ui/segmented-control";
import { isReasonableListingPrice } from "@/lib/formatting";
import { sortListingsByAffordability } from "@/lib/cashToOwn";
import { Button } from "@/components/ui/button";
import { EmptyPanel, FaqList, PageHero, PageSection } from "@/components/page";
import { vehicleTokenLabel } from "@/lib/vehicleTokens";
import { visuals } from "@/lib/visualAssets";
import "@/styles/best-picks.css";
import { UpgradePrompt } from "@/components/UpgradePrompt";
import { duration, fadeUp, listStagger } from "@/lib/motion";
import type { Variants } from "motion/react";
import { useAuth } from "@/lib/authContext";
import { useAppPreferences } from "@/lib/appPreferences";
import {
  FREE_BEST_PICKS_LIMIT,
  FREE_PRICE_DROPS_LIMIT,
  freePlanCopy,
  hasFullPlatformAccess,
} from "@/lib/planLimits";
import { BestPickCard, BestPickHero } from "@/components/listing/BestPickCard";


/** Budget bands for the filter chips (asking price, LKR). */
const BUDGETS = [
  { key: "all", label: "Any budget", min: 0, max: Infinity },
  { key: "u3", label: "Under Rs 3 Mn", min: 0, max: 3_000_000 },
  { key: "m3", label: "Rs 3–6 Mn", min: 3_000_000, max: 6_000_000 },
  { key: "m6", label: "Rs 6–10 Mn", min: 6_000_000, max: 10_000_000 },
  { key: "o10", label: "Rs 10 Mn+", min: 10_000_000, max: Infinity },
] as const;
type BudgetKey = (typeof BUDGETS)[number]["key"];

const PICKS_PAGES = 4;
const MIN_DEAL_SCORE = 8;

export type BestPicksSortMode = "deal_score" | "affordability";

const SORT_MODES: readonly BestPicksSortMode[] = ["deal_score", "affordability"];

function isSortMode(value: string | null): value is BestPicksSortMode {
  return value != null && (SORT_MODES as readonly string[]).includes(value);
}

function sortPicks(listings: CarListing[], mode: BestPicksSortMode): CarListing[] {
  switch (mode) {
    case "affordability":
      return sortListingsByAffordability(listings, "registered_used");
    case "deal_score":
      return [...listings].sort((a, b) => Number(b.deal_score || 0) - Number(a.deal_score || 0));
    default: {
      const _exhaustive: never = mode;
      return _exhaustive;
    }
  }
}

const PICKS_TIMEOUT_MS = 15_000;

/** Items past the stagger cap: plain fade, all together after the first 8. */
const lateFade: Variants = {
  hidden: { opacity: 0 },
  show: { opacity: 1, transition: { duration: duration.medium, delay: 8 * 0.04 } },
};

/** Loading placeholder shaped like the final page: featured pick (image +
 * text, 2 columns on desktop), then a shortlist of 16:10 tiles. */
function PicksSkeleton() {
  return (
    <div className="space-y-14 lg:space-y-20" aria-hidden>
      <div className={cardVariants({ variant: "media", padding: "none", className: "grid lg:grid-cols-[1.1fr_1fr]" })}>
        <Skeleton className="aspect-[16/10] w-full rounded-none lg:aspect-auto lg:min-h-80" />
        <div className="flex min-w-0 flex-col justify-between gap-6 p-6 sm:p-8">
          <div className="space-y-4">
            <Skeleton shape="text" className="h-3 w-24" />
            <Skeleton shape="title" className="h-9 w-3/4" />
            <Skeleton shape="text" className="h-3 w-32" />
            <div className="flex items-baseline justify-between border-t border-separator pt-4">
              <Skeleton shape="text" className="h-8 w-40" />
              <Skeleton shape="text" className="h-3 w-16" />
            </div>
            <Skeleton shape="text" className="h-10" />
          </div>
          <Skeleton shape="text" className="h-11" />
        </div>
      </div>
      <div>
        <div className="mb-8 space-y-2">
          <Skeleton shape="text" className="h-3 w-24" />
          <Skeleton shape="text" className="h-7 w-48" />
        </div>
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, i) => (
            <div key={i} className={cardVariants({ variant: "media", padding: "none", className: "flex flex-col" })}>
              <Skeleton className="aspect-[16/10] w-full rounded-none" />
              <div className="flex flex-col gap-3 p-4 sm:p-5">
                <Skeleton shape="text" className="h-5 w-2/3" />
                <Skeleton shape="text" className="h-3 w-40" />
                <div className="flex justify-between">
                  <Skeleton shape="text" className="h-6 w-28" />
                  <Skeleton shape="text" className="h-3 w-12" />
                </div>
                <Skeleton shape="text" className="h-10" />
                <Skeleton shape="text" className="h-3 w-32" />
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

export default function BestPicks() {
  const { t } = useAppPreferences();
  const { hasProAccess, isAdmin } = useAuth();
  const fullAccess = hasFullPlatformAccess({ hasProAccess, isAdmin });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [picks, setPicks] = useState<CarListing[]>([]);
  const [drops, setDrops] = useState<PriceDropItem[]>([]);
  const [dropsLoaded, setDropsLoaded] = useState(false);
  const navigate = useNavigate();
  const [timedOut, setTimedOut] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);
  const [searchParams, setSearchParams] = useSearchParams();
  const defaultSortMode: BestPicksSortMode = fullAccess ? "deal_score" : "affordability";
  const requestedSort = searchParams.get("sort");
  const sortMode: BestPicksSortMode =
    isSortMode(requestedSort) && (fullAccess || requestedSort === "affordability") ? requestedSort : defaultSortMode;
  const setSortMode = (next: BestPicksSortMode) => {
    if (!fullAccess && next === "deal_score") return;
    const params = new URLSearchParams(searchParams);
    if (next === defaultSortMode) params.delete("sort");
    else params.set("sort", next);
    setSearchParams(params, { replace: true });
  };

  useEffect(() => {
    let cancelled = false;
    getPriceDrops(7, fullAccess ? 8 : FREE_PRICE_DROPS_LIMIT)
      .then((items) => { if (!cancelled) setDrops(items.filter(isPlausiblePriceDrop)); })
      .catch(() => { /* feed is additive — page works without it */ })
      .finally(() => { if (!cancelled) setDropsLoaded(true); });
    return () => { cancelled = true; };
  }, [fullAccess]);

  useEffect(() => {
    let cancelled = false;
    // Never leave the page on "loading" forever: after PICKS_TIMEOUT_MS show a
    // proper "taking longer than usual" state with a retry.
    const timer = window.setTimeout(() => {
      if (cancelled) return;
      cancelled = true;
      setTimedOut(true);
      setLoading(false);
    }, PICKS_TIMEOUT_MS);
    (async () => {
      setLoading(true); setError(null); setTimedOut(false);
      try {
        // Free cannot receive deal_score from the API — use newest teasers ranked
        // by affordability instead of an empty deal-score filter.
        const pagesToFetch = fullAccess ? PICKS_PAGES : 1;
        const sort = fullAccess ? "deal_score" : "newest";
        const base: FilterState = { sort, page: 1, vehicle_category: "cars" };
        const responses = await Promise.all(
          Array.from({ length: pagesToFetch }, (_, i) => getListings({ ...base, page: i + 1 })),
        );
        if (cancelled) return;
        const unique = new Map<number, CarListing>();
        const candidates = responses
          .flatMap((r) => r.listings)
          .filter((l) => isReasonableListingPrice(Number(l.price_lkr || 0)));
        const filtered = fullAccess
          ? // ≥ 35 % below is the verdict's "verify first" bait shape, never a best pick.
            candidates.filter((l) => Number(l.deal_score || 0) >= MIN_DEAL_SCORE && Number(l.deal_score) < VERIFY_BELOW_PCT)
          : candidates;
        filtered
          .sort((a, b) => Number(b.deal_score || 0) - Number(a.deal_score || 0))
          .forEach((l) => {
            if (!unique.has(l.id)) unique.set(l.id, l);
          });
        setPicks(Array.from(unique.values()));
      } catch {
        if (!cancelled) setError(t("picks.loadError", "Unable to load best picks."));
      } finally {
        window.clearTimeout(timer);
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [fullAccess, t, reloadKey]);

  const [budget, setBudget] = useState<BudgetKey>("all");
  const [body, setBody] = useState<string>("all");
  // Body types present among the picks, most common first (chips only when there is a choice).
  const bodyTypes = useMemo(() => {
    const counts = new Map<string, number>();
    for (const l of picks) if (l.body_type) counts.set(l.body_type, (counts.get(l.body_type) ?? 0) + 1);
    return [...counts.entries()].sort((a, b) => b[1] - a[1]).slice(0, 4).map(([k]) => k);
  }, [picks]);
  const ranked = useMemo(() => {
    const band = BUDGETS.find((b) => b.key === budget) ?? BUDGETS[0];
    const filtered = picks.filter((l) => {
      const price = Number(l.price_lkr || 0);
      return price >= band.min && price < band.max && (body === "all" || l.body_type === body);
    });
    const sorted = sortPicks(filtered, sortMode);
    return fullAccess ? sorted : sorted.slice(0, FREE_BEST_PICKS_LIMIT);
  }, [picks, sortMode, fullAccess, budget, body]);
  const [featured, ...rest] = ranked;
  const rankCaption =
    sortMode === "affordability"
      ? t("picks.rankAfford", "ranked by min cash down (CBSL LTV)")
      : t("picks.rankDeal", "ranked by deal strength");
  const hiddenPickCount = fullAccess ? 0 : Math.max(0, picks.length - FREE_BEST_PICKS_LIMIT);
  // The week's biggest real cut: the largest plausible drop in the feed. Cuts
  // of 35 %+ are the verdict's "verify first" shape, so they only lead when
  // nothing smaller exists (they stay in the cuts list either way).
  const biggestCut = useMemo(() => {
    const largest = (items: PriceDropItem[]) =>
      items.reduce<PriceDropItem | null>((best, d) => (!best || d.drop_pct > best.drop_pct ? d : best), null);
    return largest(drops.filter((d) => d.drop_pct < VERIFY_BELOW_PCT)) ?? largest(drops);
  }, [drops]);
  const sortControl = (
    <SegmentedControl
      value={sortMode}
      onValueChange={(v: BestPicksSortMode) => setSortMode(v)}
      aria-label={t("picks.sortAria", "Sort best picks")}
      className="w-full sm:w-72"
      options={[
        {
          value: "deal_score",
          label: fullAccess ? (
            t("picks.sortDealScore", "Deal score")
          ) : (
            <span className="inline-flex items-center gap-1.5">
              <Lock aria-hidden className="h-3.5 w-3.5" />
              {t("picks.sortDealScore", "Deal score")}
            </span>
          ),
          disabled: !fullAccess,
          title: !fullAccess
            ? t("picks.dealScoreProHint", "Deal score sorting unlocks with Pro")
            : undefined,
        },
        { value: "affordability", label: t("picks.sortAffordability", "Affordability") },
      ]}
    />
  );

  const heroBody = loading
    ? t("shell.picks.loading", "Finding the best-priced listings…")
    : timedOut || error
      ? t("shell.picks.descUnavailable", "Vehicles priced clearly below similar ads.")
      : fullAccess
        ? t("shell.picks.descPro", "{n} vehicles priced well below similar ads, {rank}.", { n: ranked.length, rank: rankCaption })
        : t("shell.picks.descFree", "{n} recent listings, smallest down payment first. Deal scores are coming with Pro.", { n: ranked.length });

  return (
    <div className="pg-report">
      <PageHero
        variant="photo"
        image={visuals.pageHomeHeroDusk}
        imagePosition="60% 55%"
        eyebrow={t("picks.eyebrow", "Best picks")}
        title={t("picks.cine.lead", "This week's")}
        accent={t("picks.cine.accent", "best deals.")}
        body={heroBody}
        caption={t("picks.caption", "Galle Face at dusk. Every price is a public asking price.")}
      >
        {/* Signature: the week's biggest real cut, the old price struck through, then the new one. */}
        <div className="pk-cut" aria-live="polite">
          {!dropsLoaded ? (
            <div className="space-y-3" aria-hidden>
              <Skeleton shape="text" className="h-3 w-40 bg-foreground/10" />
              <Skeleton shape="text" className="h-10 w-56 bg-foreground/10" />
            </div>
          ) : biggestCut ? (
            <Link to={`/listing/${biggestCut.listing.id}`} className="pk-cut__link">
              <p className="pg-eyebrow">{t("picks.cine.cutKicker", "Biggest cut this week")}</p>
              <p className="pk-cut__figure num">−{biggestCut.drop_pct.toFixed(1)}%</p>
              <p className="pk-cut__line">
                <span className="pk-cut__name">
                  {biggestCut.listing.make} {biggestCut.listing.model}
                  {biggestCut.listing.year ? ` ${biggestCut.listing.year}` : ""}
                </span>{" "}
                <s className="num pk-cut__old">{formatPrice(biggestCut.previous_price_lkr)}</s>{" "}
                <ArrowRight aria-hidden className="inline h-3.5 w-3.5" />{" "}
                <span className="num pk-cut__new">{formatPrice(biggestCut.new_price_lkr)}</span>
              </p>
            </Link>
          ) : (
            <p className="max-w-xl text-footnote text-white/80">
              {t("shell.picks.cutsEmpty", "No price cuts spotted in the last 7 days. They show up here when a seller lowers an asking price.")}
            </p>
          )}
        </div>
      </PageHero>

      {loading ? (
        <PageSection>
          <div role="status" aria-live="polite">
            <p className="mb-3 text-footnote font-medium text-label-2">{t("shell.picks.loading", "Finding the best-priced listings…")}</p>
            <PicksSkeleton />
          </div>
        </PageSection>
      ) : timedOut ? (
        <PageSection>
          <ErrorState
            title={t("shell.picks.timeoutTitle", "This is taking longer than usual")}
            body={t("shell.picks.timeoutBody", "We couldn't load deal picks just now. Try again, or browse all listings.")}
            onRetry={() => setReloadKey((k) => k + 1)}
            retryLabel={t("shell.picks.retry", "Try again")}
          />
        </PageSection>
      ) : error ? (
        <PageSection>
          <ErrorState body={error} onRetry={() => setReloadKey((k) => k + 1)} retryLabel={t("shell.picks.retry", "Try again")} />
        </PageSection>
      ) : picks.length === 0 ? (
        <PageSection>
          <EmptyPanel
            image={visuals.pageHomeHeroDusk}
            title={t("shell.picks.emptyTitle", "No standout deals right now")}
            body={t("shell.picks.emptyBody", "We only list vehicles priced clearly below similar ads. Check back after the next update, or browse everything.")}
            action={
              <Button onClick={() => navigate("/#market")}>{t("shell.picks.browse", "Browse all listings")}</Button>
            }
          />
        </PageSection>
      ) : (
        <>
          <PageSection
            id="top-pick"
            eyebrow={t("picks.cine.topPick", "Top pick")}
            actions={sortControl}
          >
            <div className="pk-filters" role="group" aria-label={t("picks.filterAria", "Filter picks")}>
              {BUDGETS.map((b) => (
                <button
                  key={b.key}
                  type="button"
                  className="pk-chip"
                  aria-pressed={budget === b.key}
                  onClick={() => setBudget(b.key)}
                >
                  {t(`picks.budget.${b.key}`, b.label)}
                </button>
              ))}
              {bodyTypes.length > 1
                ? bodyTypes.map((b) => (
                    <button
                      key={b}
                      type="button"
                      className="pk-chip"
                      data-kind="body"
                      aria-pressed={body === b}
                      onClick={() => setBody(body === b ? "all" : b)}
                    >
                      {vehicleTokenLabel("body", b, t)}
                    </button>
                  ))
                : null}
            </div>

            {featured ? (
              <BestPickHero listing={featured} showCashDown={sortMode === "affordability"} />
            ) : (
              <p className="text-footnote text-muted-foreground">
                {t("picks.noneInFilter", "No picks match these filters.")}{" "}
                <button type="button" className="lp-inline-link" onClick={() => { setBudget("all"); setBody("all"); }}>
                  {t("picks.clearFilters", "Clear filters")}
                </button>
              </p>
            )}
          </PageSection>

          {rest.length > 0 ? (
            <PageSection
              id="ranked"
              tone="surface"
              eyebrow={t("picks.shortlist", "The shortlist")}
              title={sortMode === "affordability" ? t("picks.lowestCashDown", "Lowest cash down") : t("picks.ranked", "Ranked picks")}
              actions={<Badge variant="neutral" className="num">{t("picks.more", "{n} more", { n: rest.length })}</Badge>}
            >
              <m.div
                inherit={false}
                initial="hidden"
                whileInView="show"
                viewport={{ once: true, amount: 0.05 }}
                variants={listStagger}
                className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
              >
                {rest.map((listing, idx) => (
                  <BestPickCard
                    key={listing.id}
                    listing={listing}
                    rank={idx + 2}
                    showCashDown={sortMode === "affordability"}
                    // Stagger the first 8; the rest arrive together.
                    variants={idx < 8 ? fadeUp : lateFade}
                  />
                ))}
              </m.div>
            </PageSection>
          ) : null}
        </>
      )}

      {/* Biggest cuts this week — powered by per-listing price history */}
      <PageSection
        id="picks-cuts-heading"
        eyebrow={t("picks.cutsEyebrow", "Price cuts")}
        title={t("picks.cutsTitle", "Biggest cuts this week")}
        description={t("shell.picks.cutsSubtitle", "Sellers who lowered their asking price in the last 7 days")}
      >
        {!dropsLoaded ? (
          <div className="space-y-2" role="status" aria-label={t("picks.cutsLoading", "Loading price cuts")}>
            {Array.from({ length: 4 }).map((_, i) => (
              <Skeleton key={i} shape="row" className="h-14 w-full" />
            ))}
          </div>
        ) : drops.length === 0 ? (
          <EmptyPanel
            image={visuals.pageHomeHeroDusk}
            title={t("picks.cutsEmptyTitle", "No price cuts this week")}
            body={t("shell.picks.cutsEmpty", "No price cuts spotted in the last 7 days. They show up here when a seller lowers an asking price.")}
          />
        ) : (
          <ul className="grid border-t border-border sm:grid-cols-2 sm:gap-x-8">
            {drops.map((drop) => (
              <li key={drop.listing.id} className="border-b border-border">
                <Link to={`/listing/${drop.listing.id}`} className="pk-cut-row group">
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-body font-semibold text-foreground transition-colors group-hover:text-primary">
                      {drop.listing.make} {drop.listing.model}
                      {drop.listing.year ? ` ${drop.listing.year}` : ""}
                    </span>
                    <span className="mt-0.5 flex flex-wrap items-baseline gap-x-2 text-footnote text-label-2">
                      <s className="num">{formatPrice(drop.previous_price_lkr)}</s>
                      <ArrowRight aria-hidden className="h-3 w-3 self-center" />
                      <span className="num font-semibold text-foreground">{formatPrice(drop.new_price_lkr)}</span>
                      <span>· {cleanDistrict(drop.listing.district) || drop.listing.source}</span>
                    </span>
                  </span>
                  <Badge variant="deal-good" className="num shrink-0">−{drop.drop_pct.toFixed(1)}%</Badge>
                </Link>
              </li>
            ))}
          </ul>
        )}
      </PageSection>

      <PageSection
        id="how"
        tone="surface"
        eyebrow={t("picks.how.eyebrow", "Method")}
        title={t("picks.how.title", "How picks are chosen")}
      >
        <FaqList
          items={[
            {
              q: t("picks.how.q1", "What makes a car a best pick?"),
              a: t("picks.how.a1", "Its asking price is clearly below the typical price for similar ads, and the gap is real, not a typo. Gaps of 35% or more are treated as suspicious and never ranked as picks."),
            },
            {
              q: t("picks.how.q2", "Does a low price mean a good car?"),
              a: t("picks.how.a2", "No. A low price is a reason to look, not a reason to pay. Check the ad's Trust Check and see the car before you pay anything."),
            },
            {
              q: t("picks.how.q3", "Where do the numbers come from?"),
              a: t("picks.how.a3", "Public ads, scanned daily, compared with similar cars by make, model, year and mileage. The full method is on the How we price page."),
            },
          ]}
        />
        <p className="mt-6">
          <Link to="/how-we-price" className="lp-inline-link">
            {t("picks.how.link", "Read how we price")} <ArrowRight aria-hidden className="h-3.5 w-3.5" />
          </Link>
        </p>
      </PageSection>

      {!fullAccess && !loading && !error && (hiddenPickCount > 0 || picks.length > 0) && (
        <PageSection>
          <UpgradePrompt title={t("plan.picksTitle", freePlanCopy.picksTitle)} body={t("plan.picksBody", freePlanCopy.picksBody)} />
        </PageSection>
      )}
    </div>
  );
}
