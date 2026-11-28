import { useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { ArrowRight, Bell } from "lucide-react";
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { getDistrictPrices, getListings, formatPrice } from "@/services/api";
import { EMPTY_FILTERS } from "@/lib/searchUrlState";
import { visuals } from "@/lib/visualAssets";
import { chartColor } from "@/components/ui/chart-theme";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Slider } from "@/components/ui/slider";
import {
  AccountLayout,
  ChartCard,
  DocumentLayout,
  EmptyPanel,
  FaqList,
  ListingRail,
  PageHero,
  PageSection,
  PhotoCard,
  ReportBlock,
  ReportLayout,
  ResultPanel,
  StatStrip,
  ToolLayout,
} from "@/components/page";
import colombo from "../../assets/hero/hero-colombo.webp";
import colomboSm from "../../assets/hero/hero-colombo-sm.webp";
import kandy from "../../assets/hero/hero-kandy.webp";
import kandySm from "../../assets/hero/hero-kandy-sm.webp";
import galle from "../../assets/hero/hero-galle.webp";
import galleSm from "../../assets/hero/hero-galle-sm.webp";
import gampaha from "../../assets/hero/hero-gampaha.webp";
import gampahaSm from "../../assets/hero/hero-gampaha-sm.webp";

const DISTRICT_PHOTOS: Record<string, { src: string; srcSm: string }> = {
  Colombo: { src: colombo, srcSm: colomboSm },
  Kandy: { src: kandy, srcSm: kandySm },
  Galle: { src: galle, srcSm: galleSm },
  Gampaha: { src: gampaha, srcSm: gampahaSm },
};

const SECTIONS = [
  { id: "heroes", label: "Heroes" },
  { id: "cards", label: "Photo cards" },
  { id: "chart", label: "Chart" },
  { id: "rail", label: "Listing rail" },
  { id: "tool", label: "Tool" },
  { id: "faq", label: "FAQ" },
  { id: "states", label: "Empty state" },
  { id: "account", label: "Account" },
  { id: "document", label: "Document" },
];

const rupees = (n: number) => `Rs ${Math.round(n).toLocaleString()}`;

/** Monthly payment for a reducing-balance loan. */
function monthlyPayment(principal: number, annualRatePct: number, years: number): number {
  const n = years * 12;
  const r = annualRatePct / 100 / 12;
  if (principal <= 0 || n <= 0) return 0;
  if (r === 0) return principal / n;
  return (principal * r) / (1 - (1 + r) ** -n);
}

/**
 * Phase 0 showcase (local development only, /design-system): every page
 * template and shared section from src/components/page, on real snapshot
 * data, so the system is judged on real content before pages move onto it.
 */
export default function DesignSystem() {
  const districtsQuery = useQuery({ queryKey: ["district-prices"], queryFn: getDistrictPrices });
  const listingsQuery = useQuery({ queryKey: ["listings", EMPTY_FILTERS], queryFn: () => getListings(EMPTY_FILTERS) });
  const districts = useMemo(() => [...(districtsQuery.data ?? [])].sort((a, b) => b.listing_count - a.listing_count), [districtsQuery.data]);
  const totalAds = districts.reduce((a, d) => a + d.listing_count, 0);
  const colomboStats = districts.find((d) => d.district === "Colombo");

  const [price, setPrice] = useState(8_500_000);
  const [depositPct, setDepositPct] = useState(40);
  const [rate, setRate] = useState(14);
  const [years, setYears] = useState(5);
  const deposit = Math.round((price * depositPct) / 100);
  const loan = price - deposit;
  const monthly = monthlyPayment(loan, rate, years);
  const interest = Math.max(0, monthly * years * 12 - loan);

  const chartData = districts.slice(0, 8).map((d) => ({ district: d.district, median: Math.round((d.median_price ?? d.avg_price) / 100_000) / 10 }));

  return (
    <ReportLayout
      sections={SECTIONS}
      hero={
        <PageHero
          variant="photo"
          image={visuals.pageHomeHeroDusk}
          eyebrow="Design system · Phase 0"
          title="Every page,"
          accent="one language."
          body="The six page templates and shared sections that every Motormila page is built from, shown on live market data."
          stats={[
            { label: "Templates", value: "6", hint: "Photo, split, compact, tool, report, document" },
            { label: "Live ads in view", value: totalAds ? totalAds.toLocaleString() : "—", hint: "From the district snapshot" },
          ]}
          caption="Colombo seafront at golden hour"
          actions={
            <Button asChild size="lg">
              <a href="#heroes">
                Explore the templates <ArrowRight aria-hidden />
              </a>
            </Button>
          }
        />
      }
    >
      <ReportBlock id="heroes">
        <PageSection eyebrow="Templates" title="Split hero" description="Copy left, a rounded photo or a live chart right, on the page surface. For price and insight pages.">
          <div className="overflow-hidden rounded-[1.5rem] border border-border">
            <PageHero
              variant="split"
              eyebrow="Colombo"
              title="Colombo's market,"
              accent="priced every day."
              body="What vehicles in Colombo are asking right now, how that compares with last month, and the models that move fastest."
              image={{ src: colombo, srcSm: colomboSm }}
              caption="Galle Face at twilight"
              stats={
                colomboStats
                  ? [
                      { label: "Vehicles", value: colomboStats.listing_count.toLocaleString(), hint: "Live ads" },
                      { label: "Median asking", value: formatPrice(colomboStats.median_price ?? colomboStats.avg_price), hint: "All vehicle types" },
                    ]
                  : undefined
              }
            />
          </div>
        </PageSection>
        <PageSection title="Compact hero" description="A short band for tools and flows, so the inputs start high on the page.">
          <div className="overflow-hidden rounded-[1.5rem] border border-border">
            <PageHero variant="compact" eyebrow="Tools" title="Import tax calculator" body="Duty, surcharge, excise and VAT on an import, from the current gazette." />
          </div>
        </PageSection>
      </ReportBlock>

      <ReportBlock id="cards">
        <PageSection
          tone="surface"
          eyebrow="Sections"
          title="Photo cards"
          description="Real photographs with the caption on them, captioned with live numbers. For districts, makes, categories and tools."
          actions={<StatStrip items={[{ label: "Districts", value: districts.length || "—" }]} className="!mt-0" />}
        >
          <div className="pg-grid">
            {districts
              .filter((d) => DISTRICT_PHOTOS[d.district])
              .map((d) => (
                <PhotoCard
                  key={d.district}
                  to={`/locations/${d.district.toLowerCase()}`}
                  image={DISTRICT_PHOTOS[d.district]}
                  eyebrow="District"
                  title={d.district}
                  meta={`${d.listing_count.toLocaleString()} vehicles · median ${formatPrice(d.median_price ?? d.avg_price)}`}
                />
              ))}
          </div>
        </PageSection>
      </ReportBlock>

      <ReportBlock id="chart">
        <PageSection eyebrow="Sections" title="Chart card" description="One chart style, a headline number, and a table view of the same figures.">
          <ChartCard
            title="Median asking price by district"
            subtitle="Top 8 districts by ads · Rs millions"
            value={chartData[0] ? `Rs ${chartData[0].median} Mn` : undefined}
            table={{ columns: ["District", "Median (Rs Mn)"], rows: chartData.map((d) => [d.district, d.median.toFixed(1)]) }}
          >
            <div className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData} margin={{ top: 8, right: 8, bottom: 0, left: -12 }}>
                  <CartesianGrid vertical={false} stroke={chartColor.grid} />
                  <XAxis dataKey="district" tickLine={false} axisLine={false} tick={{ fill: chartColor.axis, fontSize: 12 }} />
                  <YAxis tickLine={false} axisLine={false} tick={{ fill: chartColor.axis, fontSize: 12 }} />
                  <Tooltip cursor={{ fill: "hsl(var(--foreground) / 0.04)" }} />
                  <Bar dataKey="median" fill={chartColor.primary} radius={[8, 8, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </ChartCard>
        </PageSection>
      </ReportBlock>

      <ReportBlock id="rail">
        <PageSection
          tone="surface"
          eyebrow="Sections"
          title="Listing rail"
          description="A row of real listings with the fair-price verdict. Snaps on touch, pages with arrows on desktop."
          actions={
            <Button asChild variant="secondary" size="sm">
              <Link to="/#market">All vehicles</Link>
            </Button>
          }
        >
          <ListingRail label="Latest vehicles" listings={(listingsQuery.data?.listings ?? []).slice(0, 12)} loading={listingsQuery.isPending} />
        </PageSection>
      </ReportBlock>

      <ReportBlock id="tool">
        <PageSection eyebrow="Templates" title="Tool" description="Inputs left, a live result right that stays in view. On phones a floating bar keeps the answer in reach.">
          <div className="rounded-[1.5rem] border border-border">
            <ToolLayout
              hero={<PageHero variant="compact" eyebrow="Tools" title="What will it cost a month?" body="A leasing estimate for any asking price. Rates vary by lender." />}
              summary={{ label: "Monthly payment", value: rupees(monthly) }}
              result={
                <ResultPanel
                  label="Estimated monthly payment"
                  value={rupees(monthly)}
                  sub={`Over ${years} years at ${rate}% a year`}
                  rows={[
                    { label: "Deposit", value: deposit, display: formatPrice(deposit) },
                    { label: "Loan", value: loan, display: formatPrice(loan) },
                    { label: "Total interest", value: interest, display: formatPrice(Math.round(interest)) },
                  ]}
                  actions={
                    <Button size="sm" variant="secondary">
                      <Bell aria-hidden /> Alert me at this budget
                    </Button>
                  }
                  note="Planning figure only. Leasing companies set their own rates and the CBSL loan-to-value cap applies."
                />
              }
            >
              <div className="pg-card grid gap-6 p-5 sm:p-6">
                <label className="grid gap-2">
                  <span className="text-footnote font-semibold text-foreground">Vehicle price (Rs)</span>
                  <Input
                    inputMode="numeric"
                    value={price.toLocaleString()}
                    onChange={(e) => setPrice(Number(e.target.value.replace(/[^\d]/g, "")) || 0)}
                    className="num"
                  />
                </label>
                <div className="grid gap-3">
                  <span className="flex justify-between text-footnote font-semibold text-foreground">
                    Deposit <span className="num text-muted-foreground">{depositPct}%</span>
                  </span>
                  <Slider value={[depositPct]} min={10} max={90} step={5} onValueChange={(v) => setDepositPct(v[0])} aria-label="Deposit percentage" />
                </div>
                <div className="grid gap-3">
                  <span className="flex justify-between text-footnote font-semibold text-foreground">
                    Interest rate <span className="num text-muted-foreground">{rate}%</span>
                  </span>
                  <Slider value={[rate]} min={6} max={24} step={0.5} onValueChange={(v) => setRate(v[0])} aria-label="Interest rate" />
                </div>
                <div className="grid gap-3">
                  <span className="flex justify-between text-footnote font-semibold text-foreground">
                    Term <span className="num text-muted-foreground">{years} years</span>
                  </span>
                  <Slider value={[years]} min={1} max={7} step={1} onValueChange={(v) => setYears(v[0])} aria-label="Term in years" />
                </div>
              </div>
            </ToolLayout>
          </div>
        </PageSection>
      </ReportBlock>

      <ReportBlock id="faq">
        <PageSection tone="surface" eyebrow="Sections" title="Questions and answers" description="Native disclosures that animate open, plus structured data for search.">
          <FaqList
            schema={false}
            items={[
              { q: "Where do the prices come from?", a: "From vehicle ads on Sri Lanka's marketplaces. Motormila compares each ad with similar ads to work out a typical asking price." },
              { q: "Is a typical price the same as a sale price?", a: "No. These are asking prices on listing sites; final sale prices are often negotiated lower." },
              { q: "How fresh is the data?", a: "Every page shows when the data it uses was last checked, and flags it when it is out of date." },
            ]}
          />
        </PageSection>
      </ReportBlock>

      <ReportBlock id="states">
        <PageSection eyebrow="Sections" title="Empty state" description="A photograph, one sentence, one action.">
          <EmptyPanel
            image={visuals.authShowroom}
            title="No saved vehicles yet"
            body="Tap the heart on any listing to keep it here. We'll tell you when its price drops."
            action={
              <Button asChild>
                <Link to="/#market">Browse vehicles</Link>
              </Button>
            }
          />
        </PageSection>
      </ReportBlock>

      <ReportBlock id="account">
        <PageSection tone="surface" eyebrow="Templates" title="Account" description="One calm column for sign-in, saved items, profile and settings.">
          <div className="overflow-hidden rounded-[1.5rem] border border-border bg-background">
            <AccountLayout eyebrow="Settings" title="Your preferences" description="Language, theme and the alerts we send you.">
              <div className="pg-card p-5">
                <p className="text-body font-semibold text-foreground">Price-drop alerts</p>
                <p className="mt-1 text-footnote text-muted-foreground">Email me when a saved vehicle drops by 3% or more.</p>
              </div>
              <div className="pg-card p-5">
                <p className="text-body font-semibold text-foreground">Language</p>
                <p className="mt-1 text-footnote text-muted-foreground">English, සිංහල or தமிழ் — the whole site follows.</p>
              </div>
            </AccountLayout>
          </div>
        </PageSection>
      </ReportBlock>

      <ReportBlock id="document">
        <PageSection eyebrow="Templates" title="Document" description="A readable column with an 'On this page' list and the last-updated date.">
          <div className="overflow-hidden rounded-[1.5rem] border border-border">
            <DocumentLayout
              hero={<PageHero variant="compact" eyebrow="Legal" title="Terms of Use" />}
              toc={[
                { id: "doc-using", title: "Using Motormila" },
                { id: "doc-prices", title: "About prices" },
                { id: "doc-contact", title: "Contact" },
              ]}
              updated="Last updated 28 November 2026"
            >
              <h2 id="doc-using">Using Motormila</h2>
              <p>Motormila shows vehicle ads from other websites. We don't sell vehicles and we aren't a party to any sale.</p>
              <h2 id="doc-prices">About prices</h2>
              <p>Typical prices are estimates from similar ads. Check the vehicle, its papers and its history before you pay.</p>
              <h2 id="doc-contact">Contact</h2>
              <p>
                Questions about these terms: <a href="mailto:hello@ardenostudio.com">hello@ardenostudio.com</a>.
              </p>
            </DocumentLayout>
          </div>
        </PageSection>
      </ReportBlock>
    </ReportLayout>
  );
}
