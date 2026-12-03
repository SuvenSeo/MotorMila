import { memo } from "react";
import { ArrowUpRight, Calculator, Gauge, LineChart, Receipt, Zap } from "lucide-react";
import { PrefetchLink } from "@/components/PrefetchLink";
import { useAppPreferences } from "@/lib/appPreferences";
import { HOW_WE_PRICE_PATH } from "@/lib/howWePrice";
import { MaskLine } from "@/components/home/showroom/SrReveal";

/**
 * "How the fair price works" — the trust section, set as a ledger.
 * Three steps that mirror the published method (/how-we-price): collect,
 * compare, explain. Every sentence here is something that page documents.
 */
export const HomeMethod = memo(function HomeMethod({
  sourceCount,
  example,
}: {
  sourceCount: number;
  example?: { name: string; asking: string | null; typical: string | null } | null;
}) {
  const { t } = useAppPreferences();
  const steps = [
    {
      no: "01",
      spec: t("showroom.method.spec1", "Marketplaces · every ad, re-read daily"),
      title: t("home.method.collectTitle", "Collect"),
      body:
        sourceCount > 0
          ? t(
              "home.method.collectBody",
              "We read vehicle ads from {n} Sri Lankan marketplaces and keep each ad's price history, so a price cut or a relisting doesn't go unnoticed.",
              { n: sourceCount },
            )
          : t(
              "home.method.collectBodyGeneric",
              "We read vehicle ads from Sri Lanka's marketplaces and keep each ad's price history, so a price cut or a relisting doesn't go unnoticed.",
            ),
    },
    {
      no: "02",
      spec: t("showroom.method.spec2", "Same model · near year · near mileage"),
      title: t("home.method.compareTitle", "Compare"),
      body: t(
        "home.method.compareBody",
        "Each ad is matched with comparable ads: the same model, a close manufacture year, similar mileage and the same registration status, by district where there are enough ads.",
      ),
    },
    {
      no: "03",
      spec: t("showroom.method.spec3", "Range · distance from median · sample size"),
      title: t("home.method.explainTitle", "Explain"),
      body: t(
        "home.method.explainBody",
        "You see the typical asking price, how far the ad sits from it and how much data it rests on. When there's too little data we say so instead of guessing.",
      ),
    },
  ];

  return (
    <section aria-labelledby="home-method-title" className="sr-section sr-method cv-auto">
      <div className="sr-shell">
        <div className="sr-method__head">
          <p className="sr-eyebrow sr-section-head__index">
            <span className="sr-section-head__num">04</span>
            {t("home.method.eyebrow", "How the fair price works")}
          </p>
          <h2 id="home-method-title" className="sr-method__title">
            <MaskLine>{t("home.method.title", "A price check you can audit.")}</MaskLine>
          </h2>
          <div className="sr-method__lead">
            <p>
              {t(
                "home.method.lead",
                "No black box. Every estimate is built from ads you can open yourself, and the method is written down in plain language.",
              )}
            </p>
            <PrefetchLink to={HOW_WE_PRICE_PATH} className="sr-link-arrow">
              {t("home.method.cta", "Read the full method")}
              <ArrowUpRight aria-hidden className="h-3.5 w-3.5" />
            </PrefetchLink>
          </div>
        </div>

        {example ? (
          <p className="sr-method__example">
            <span className="sr-method__example-label">{t("showroom.method.example", "Worked example")}</span>
            <span>{example.name}</span>
            {example.asking ? (
              <>
                <span aria-hidden className="sr-method__example-dot" />
                <span>{t("showroom.method.asking", "asking")} <b>{example.asking}</b></span>
              </>
            ) : null}
            {example.typical ? (
              <>
                <span aria-hidden className="sr-method__example-dot" />
                <span>{t("showroom.method.typical", "typical")} <b>{example.typical}</b></span>
              </>
            ) : null}
          </p>
        ) : null}

        <ol className="sr-ledger">
          {steps.map((step) => (
            <li key={step.no} className="sr-ledger__step">
              <span aria-hidden className="sr-ledger__no">{step.no}</span>
              <p className="sr-ledger__spec">{step.spec}</p>
              <h3 className="sr-ledger__title">{step.title}</h3>
              <p className="sr-ledger__body">{step.body}</p>
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
});

type Tool = { to: string; icon: typeof Gauge; title: string; body: string };

/**
 * Tools — an index, not a card grid. Five rows, numbered, with the one job
 * each tool does; the row is the link.
 */
export const HomeTools = memo(function HomeTools() {
  const { t } = useAppPreferences();
  const tools: Tool[] = [
    {
      to: "/estimate",
      icon: Gauge,
      title: t("shell.nav.valueMyVehicle", "What's my vehicle worth?"),
      body: t("home.tools.estimateBody", "A typical asking price for your make, model, year and mileage."),
    },
    {
      to: "/trends",
      icon: LineChart,
      title: t("shell.nav.priceTrends", "Price trends"),
      body: t("home.tools.trendsBody", "Monthly medians for a model, so you can see where prices are heading."),
    },
    {
      to: "/calculator",
      icon: Calculator,
      title: t("shell.nav.importTax", "Import tax calculator"),
      body: t("home.tools.taxBody", "Duty, surcharge and VAT on an import, worked out from the current gazette."),
    },
    {
      to: "/ev-hub",
      icon: Zap,
      title: t("shell.nav.electric", "Electric & hybrid"),
      body: t("home.tools.evBody", "EV and hybrid prices, battery questions and charger locations."),
    },
    {
      to: "/official-pulse",
      icon: Receipt,
      title: t("shell.nav.officialUpdates", "Tax & customs updates"),
      body: t("home.tools.pulseBody", "Gazettes and customs notices that move vehicle prices, summarised."),
    },
  ];

  return (
    <section aria-labelledby="home-tools-title" className="sr-section sr-tools cv-auto">
      <div className="sr-shell">
        <div className="sr-tools__head">
          <p className="sr-eyebrow sr-section-head__index">
            <span className="sr-section-head__num">05</span>
            {t("shell.nav.tools", "Tools")}
          </p>
          <h2 id="home-tools-title" className="sr-tools__title">
            <MaskLine>{t("home.tools.title", "Tools for the next question.")}</MaskLine>
          </h2>
        </div>

        <ul className="sr-index">
          {tools.map(({ to, icon: Icon, title, body }, i) => (
            <li key={to}>
              <PrefetchLink to={to} className="sr-index__row">
                <span aria-hidden className="sr-index__no">{String(i + 1).padStart(2, "0")}</span>
                <span aria-hidden className="sr-index__icon"><Icon /></span>
                <span className="sr-index__title">{title}</span>
                <span className="sr-index__body">{body}</span>
                <ArrowUpRight aria-hidden className="sr-index__arrow" />
              </PrefetchLink>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
});
