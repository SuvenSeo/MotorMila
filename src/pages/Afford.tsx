import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { RotateCcw, Search, SlidersHorizontal, Wallet } from "lucide-react";
import { CineHeader } from "@/components/CineHeader";
import { visuals } from "@/lib/visualAssets";
import { Button } from "@/components/ui/button";
import {
  AnimatedLkr,
  CheckRow,
  FormCard,
  NumberField,
  ResultCard,
  ResultRow,
  ResultRows,
  ToolGrid,
  ToolPage,
} from "@/components/tools/ToolKit";
import { formatPrice, getListings } from "@/services/api";
import { ListingRail } from "@/components/page";
import type { CarListing } from "@/types/car";
import { useAppPreferences } from "@/lib/appPreferences";
import {
  buildAffordableSearchUrl,
  computeAffordability,
  DEFAULT_AFFORDABILITY_ASSUMPTIONS,
  type AffordabilityAssumptions,
  type AffordabilityBreakdown,
} from "@/lib/affordability";

const STORAGE_KEY = "motormila.afford.v1";

function AffordResult({
  title,
  subtitle,
  result,
  condition,
  primary,
}: {
  title: string;
  subtitle: string;
  result: AffordabilityBreakdown;
  condition: "used" | "reconditioned";
  primary?: boolean;
}) {
  const { t } = useAppPreferences();
  const limitText =
    result.limitedBy === "monthly"
      ? t("afford.limitMonthly", "Your monthly budget is the limit here.")
      : result.limitedBy === "ltv"
        ? t("afford.limitLtv", "The loan cap (LTV) and your cash are the limit here.")
        : t("afford.limitCash", "Your cash is the limit here.");
  const fits = result.maxPriceLkr > 0;
  return (
    <ResultCard
      emphasis={primary}
      label={title}
      value={fits ? <AnimatedLkr value={result.maxPriceLkr} /> : "—"}
      caption={fits ? t("afford.maxPrice", "Highest asking price that fits") : t("tools.afford.nothingFits", "Nothing fits yet. Add cash or a monthly budget.")}
      footer={
        fits ? (
          <Button asChild variant={primary ? "primary" : "secondary"} className="w-full">
            <Link to={buildAffordableSearchUrl(result.maxPriceLkr, { condition })}>
              <Search aria-hidden />
              {t("afford.browse", "See cars up to {price}", { price: formatPrice(result.maxPriceLkr) })}
            </Link>
          </Button>
        ) : null
      }
    >
      <ResultRows>
        <ResultRow label={t("afford.down", "Down payment")} value={<AnimatedLkr value={result.downPaymentLkr} />} />
        <ResultRow label={t("afford.upfront", "Upfront costs")} value={<AnimatedLkr value={result.upfrontCostsLkr} />} />
        <ResultRow label={t("afford.loan", "Loan / lease")} value={<AnimatedLkr value={result.loanLkr} />} />
        <ResultRow label={t("afford.monthly", "Monthly")} value={<AnimatedLkr value={result.monthlyLkr} mode="monthly" />} />
      </ResultRows>
      <p className="mt-3 text-caption text-label-2">
        {subtitle}. {limitText}
      </p>
    </ResultCard>
  );
}

/**
 * The cars that fit, live: as the budget changes (after a short pause) the rail
 * reloads with real ads priced at or under the registered-car ceiling.
 */
function AffordRail({ maxPriceLkr }: { maxPriceLkr: number }) {
  const { t } = useAppPreferences();
  const [state, setState] = useState<{ listings: CarListing[]; total: number; loading: boolean }>({ listings: [], total: 0, loading: true });
  const ceiling = Math.round(maxPriceLkr / 50_000) * 50_000;

  useEffect(() => {
    if (!(ceiling > 0)) {
      setState({ listings: [], total: 0, loading: false });
      return;
    }
    let cancelled = false;
    setState((prev) => ({ ...prev, loading: true }));
    const timer = window.setTimeout(() => {
      getListings({ price_max: ceiling, condition: "used", sort: "best_match", page: 1 })
        .then(({ listings, total }) => !cancelled && setState({ listings, total, loading: false }))
        .catch(() => !cancelled && setState({ listings: [], total: 0, loading: false }));
    }, 450);
    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [ceiling]);

  if (!(ceiling > 0)) return null;
  return (
    <section className="mt-12" aria-labelledby="afford-rail-title" aria-live="polite">
      <div className="mb-4 flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="pg-eyebrow">{t("afford.rail.eyebrow", "Cars that fit")}</p>
          <h2 id="afford-rail-title" className="pg-section__title mt-2">
            {state.loading && !state.listings.length
              ? t("afford.rail.loading", "Finding cars up to {price}…", { price: formatPrice(ceiling) })
              : t("afford.rail.title", "{n} cars up to {price}", { n: state.total.toLocaleString("en-US"), price: formatPrice(ceiling) })}
          </h2>
        </div>
        <Button asChild variant="secondary" size="sm">
          <Link to={buildAffordableSearchUrl(ceiling, { condition: "used" })}>{t("trends.forSale.all", "See all on sale")}</Link>
        </Button>
      </div>
      {state.listings.length || state.loading ? (
        <ListingRail listings={state.listings} loading={state.loading} label={t("afford.rail.label", "Cars within your budget")} />
      ) : (
        <p className="text-footnote text-muted-foreground">{t("afford.rail.none", "No ads at or under this price right now.")}</p>
      )}
    </section>
  );
}

/** "Search by what I can afford": cash + monthly budget → price ceiling → filtered search. */
export default function Afford() {
  const { t } = useAppPreferences();
  const [cash, setCash] = useState(3_000_000);
  const [monthly, setMonthly] = useState(85_000);
  const [a, setA] = useState<AffordabilityAssumptions>(DEFAULT_AFFORDABILITY_ASSUMPTIONS);

  useEffect(() => {
    // Title/description come from RouteMeta (translated, matches the prerendered shell).
    try {
      const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || "null");
      if (saved && typeof saved === "object") {
        if (Number.isFinite(saved.cash)) setCash(saved.cash);
        if (Number.isFinite(saved.monthly)) setMonthly(saved.monthly);
        if (saved.a) setA({ ...DEFAULT_AFFORDABILITY_ASSUMPTIONS, ...saved.a });
      }
    } catch {
      /* ignore */
    }
  }, []);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({ cash, monthly, a }));
    } catch {
      /* ignore */
    }
  }, [cash, monthly, a]);

  const result = useMemo(() => computeAffordability(cash, monthly, a), [cash, monthly, a]);
  const setAssumption = <K extends keyof AffordabilityAssumptions>(k: K, v: AffordabilityAssumptions[K]) =>
    setA((prev) => ({ ...prev, [k]: v }));

  return (
    <ToolPage
      className="pt-8 lg:pt-10"
      header={
        <CineHeader
          compact
          eyebrow={t("afford.eyebrow", "Budget search")}
          lead={t("afford.cine.lead", "What can")}
          accent={t("afford.cine.accent", "I afford?")}
          body={t(
            "afford.description",
            "Enter the cash you have and what you can pay each month. We apply the CBSL loan-to-value caps, a lease rate and transfer costs, then show you the cars that fit.",
          )}
          image={visuals.pageHomeHeroCoastal}
          imagePosition="55% 65%"
        />
      }
    >
      <ToolGrid
        form={
          <>
            <FormCard icon={Wallet} title={t("afford.yourBudget", "Your budget")}>
              <div className="grid gap-4 sm:grid-cols-2">
                <NumberField id="afford-cash" label={t("afford.cash", "Cash available today")} value={cash} onChange={setCash} prefix="Rs" step={50_000} />
                <NumberField
                  id="afford-monthly"
                  label={t("afford.monthlyBudget", "Monthly instalment you can pay")}
                  value={monthly}
                  onChange={setMonthly}
                  prefix="Rs"
                  step={5_000}
                  hint={t("afford.monthlyHint", "Enter 0 to buy with cash only.")}
                />
              </div>
            </FormCard>

          </>
        }
        after={
          <>
            <FormCard
              icon={SlidersHorizontal}
              title={t("tools.afford.assumptionsTitle", "Assumptions")}
              description={t("tools.afford.assumptionsBody", "Edit these to match your lender.")}
              action={
                <Button variant="tertiary" size="sm" onClick={() => setA(DEFAULT_AFFORDABILITY_ASSUMPTIONS)}>
                  <RotateCcw aria-hidden />
                  {t("afford.reset", "Reset to defaults")}
                </Button>
              }
            >
              <div className="grid gap-4 sm:grid-cols-2">
                <NumberField
                  id="afford-ltv-reg"
                  label={t("afford.ltvReg", "Max financing, registered (%)")}
                  value={Math.round(a.ltvRegistered * 100)}
                  onChange={(v) => setAssumption("ltvRegistered", Math.min(90, Math.max(0, v)) / 100)}
                  suffix="%"
                />
                <NumberField
                  id="afford-ltv-unreg"
                  label={t("afford.ltvUnreg", "Max financing, unregistered (%)")}
                  value={Math.round(a.ltvUnregistered * 100)}
                  onChange={(v) => setAssumption("ltvUnregistered", Math.min(90, Math.max(0, v)) / 100)}
                  suffix="%"
                />
                <NumberField id="afford-rate" label={t("afford.rate", "Interest rate (yearly, reducing)")} value={a.annualRatePct} onChange={(v) => setAssumption("annualRatePct", Math.max(0, v))} suffix="%" step={0.5} />
                <NumberField id="afford-term" label={t("afford.term", "Term")} value={a.termYears} onChange={(v) => setAssumption("termYears", Math.min(10, Math.max(1, v)))} suffix={t("afford.years", "years")} />
                <NumberField id="afford-stamp" label={t("afford.stamp", "Stamp duty + lender fees (% of loan)")} value={a.stampDutyPct} onChange={(v) => setAssumption("stampDutyPct", Math.max(0, v))} suffix="%" step={0.5} />
                <NumberField id="afford-transfer" label={t("afford.transfer", "Ownership transfer fee")} value={a.transferFeeLkr} onChange={(v) => setAssumption("transferFeeLkr", Math.max(0, v))} prefix="Rs" step={500} />
              </div>
              <CheckRow id="afford-insurance" checked={a.includeInsurance} onCheckedChange={(v) => setAssumption("includeInsurance", v)} className="-mx-2">
                <span className="text-footnote">
                  {t("afford.insurance", "Include first-year comprehensive insurance in cash needed (about 1.2% of price, Rs 80k–250k)")}
                </span>
              </CheckRow>
            </FormCard>

            <p className="text-caption text-label-2">
              {t(
                "afford.disclaimer",
                "Indicative planning figures only, not a loan offer. Financing caps follow CBSL Directions No. 01 of 2026 (effective 25 May 2026): 40% for unregistered or under-1-year cars, 60% for cars registered over a year and for commercial vehicles. Lenders set their own rates, fees and eligibility. Check with your bank or leasing company before you commit.",
              )}
            </p>
          </>
        }
        result={
          <section aria-label={t("afford.results", "Results")} className="space-y-4">
            <AffordResult
              primary
              title={t("afford.registered", "Registered used car")}
              subtitle={t("afford.registeredSub", "First registered over a year ago: up to {ltv}% financing", { ltv: Math.round(a.ltvRegistered * 100) })}
              result={result.registered}
              condition="used"
            />
            <AffordResult
              title={t("afford.unregistered", "Unregistered / reconditioned")}
              subtitle={t("afford.unregisteredSub", "New, recon or under a year old: up to {ltv}% financing", { ltv: Math.round(a.ltvUnregistered * 100) })}
              result={result.unregistered}
              condition="reconditioned"
            />
          </section>
        }
      />
      <AffordRail maxPriceLkr={result.registered.maxPriceLkr} />
    </ToolPage>
  );
}
