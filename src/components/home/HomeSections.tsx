import { memo } from "react";
import { ArrowRight, ArrowUpRight, Calculator, Gauge, LineChart, Receipt, Zap } from "lucide-react";
import { PrefetchLink } from "@/components/PrefetchLink";
import { useAppPreferences } from "@/lib/appPreferences";
import { HOW_WE_PRICE_PATH } from "@/lib/howWePrice";

/**
 * "How the fair price works" — the trust section. Three plain steps that
 * mirror the published method (/how-we-price): collect, compare, explain.
 * Every sentence here is something that page documents; nothing is a claim
 * the product doesn't back.
 */
export const HomeMethod = memo(function HomeMethod({ sourceCount }: { sourceCount: number }) {
  const { t } = useAppPreferences();
  const steps = [
    {
      no: "01",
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
      title: t("home.method.compareTitle", "Compare"),
      body: t(
        "home.method.compareBody",
        "Each ad is matched with comparable ads: the same model, a close manufacture year, similar mileage and the same registration status, by district where there are enough ads.",
      ),
    },
    {
      no: "03",
      title: t("home.method.explainTitle", "Explain"),
      body: t(
        "home.method.explainBody",
        "You see the typical asking price, how far the ad sits from it and how much data it rests on. When there's too little data we say so instead of guessing.",
      ),
    },
  ];

  return (
    <section aria-labelledby="home-method-title" className="home-method cv-auto">
      <div className="mx-auto grid max-w-[1320px] gap-10 px-5 py-16 sm:px-6 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)] lg:gap-16 lg:px-10 lg:py-24">
        <div className="max-w-md">
          <p className="home-eyebrow">{t("home.method.eyebrow", "How the fair price works")}</p>
          <h2 id="home-method-title" className="mt-3 font-display text-title1 font-semibold tracking-tight text-foreground sm:text-large">
            {t("home.method.title", "A price check you can audit.")}
          </h2>
          <p className="mt-4 text-callout leading-relaxed text-muted-foreground">
            {t(
              "home.method.lead",
              "No black box. Every estimate is built from ads you can open yourself, and the method is written down in plain language.",
            )}
          </p>
          <PrefetchLink
            to={HOW_WE_PRICE_PATH}
            className="group/method mt-6 inline-flex min-h-11 items-center gap-2 rounded-full border border-border bg-card px-5 text-footnote font-semibold text-foreground no-underline shadow-e1 transition-colors hover:border-foreground/25"
          >
            {t("home.method.cta", "Read the full method")}
            <ArrowRight aria-hidden className="h-4 w-4 transition-transform group-hover/method:translate-x-0.5" />
          </PrefetchLink>
        </div>

        <ol className="home-method__steps">
          {steps.map((step) => (
            <li key={step.no} className="home-method__step">
              <span aria-hidden className="home-method__no num">{step.no}</span>
              <div className="min-w-0">
                <h3 className="font-display text-title3 font-semibold text-foreground">{step.title}</h3>
                <p className="mt-2 max-w-xl text-body leading-relaxed text-muted-foreground">{step.body}</p>
              </div>
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
});

/**
 * Tools grid — the five free tools as cards with a one-line job each,
 * replacing the old row of pills.
 */
export const HomeTools = memo(function HomeTools() {
  const { t } = useAppPreferences();
  const tools = [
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
    <section aria-labelledby="home-tools-title" className="cv-auto border-t border-border">
      <div className="mx-auto max-w-[1320px] px-5 py-16 sm:px-6 lg:px-10 lg:py-24">
        <p className="home-eyebrow">{t("shell.nav.tools", "Tools")}</p>
        <h2 id="home-tools-title" className="mt-3 max-w-2xl font-display text-title1 font-semibold tracking-tight text-foreground sm:text-large">
          {t("home.tools.title", "Free tools for the questions that come next.")}
        </h2>
        <ul className="mt-10 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          {tools.map(({ to, icon: Icon, title, body }) => (
            <li key={to}>
              <PrefetchLink to={to} className="home-tool group/tool">
                <span aria-hidden className="home-tool__icon">
                  <Icon className="h-4 w-4" />
                </span>
                <span className="mt-6 block text-body font-semibold text-foreground">{title}</span>
                <span className="mt-1.5 block text-footnote leading-relaxed text-muted-foreground">{body}</span>
                <ArrowUpRight aria-hidden className="home-tool__arrow" />
              </PrefetchLink>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
});
