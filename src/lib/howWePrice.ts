/**
 * Public explainer for FMV / deal badges. Import the path constant from deal
 * badge popovers, FMV explainers and the footer so every "how is this
 * scored?" link lands on the same page.
 */
export const HOW_WE_PRICE_PATH = "/how-we-price";

/** Anchor ids on the page, for deep links from specific badges. */
export const HOW_WE_PRICE_ANCHORS = {
  fmv: "fmv",
  confidence: "confidence",
  askingVsSale: "asking-vs-sale",
  verifyFirst: "verify-first",
  sources: "sources",
  freshness: "freshness",
  limits: "limits",
} as const;

export type HowWePriceAnchor = keyof typeof HOW_WE_PRICE_ANCHORS;

export function howWePriceHref(anchor?: HowWePriceAnchor): string {
  return anchor ? `${HOW_WE_PRICE_PATH}#${HOW_WE_PRICE_ANCHORS[anchor]}` : HOW_WE_PRICE_PATH;
}

export const PRICING_EXAMPLE_MODEL = { make: "Toyota", model: "Aqua" };

export function methodPathCopy(t: ReturnType<typeof import("@/lib/appPreferences").useAppPreferences>["t"]) {
  return [
    {
      title: t("hwp.collect", "Collect"),
      body: t("hwp.collectBody", "We read public vehicle ads from Sri Lankan marketplaces and keep each ad's price history."),
      label: t("hwp.collectCount", "{make} {model} ads found", PRICING_EXAMPLE_MODEL),
    },
    {
      title: t("hwp.compare", "Compare"),
      body: t("hwp.compareBody", "We match ads by model, year, mileage, registration status and, where there are enough ads, district."),
      label: t("hwp.compareCount", "Comparable ads"),
    },
    {
      title: t("hwp.explain", "Explain"),
      body: t("hwp.explainBody", "We show the typical asking price, the gap and the sample size, and say when the data is thin."),
      label: t("hwp.explainCount", "Ads behind the estimate"),
    },
  ];
}
