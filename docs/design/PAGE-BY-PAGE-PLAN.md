# MotorMila: page-by-page redesign plan

*28 November 2026. Companion to [REDESIGN-PLAN.md](REDESIGN-PLAN.md), which has the phases, and [DESIGN.md](../../DESIGN.md), which has the tokens and templates.*

Every page gets a full redesign: the hero, and every section, card, chart, form and empty state below it. **Price trends is the reference build** (done 28 November). Each later page follows its pattern.

---

## 1. What "high end" means here

Before designing, we looked at how the best price and market products present numbers:

| Product | What it does well | What we take |
| --- | --- | --- |
| **Apple Stocks / Weather** | One huge number, one sentence of context, then detail on demand. The chrome disappears. | One answer per hero, in Cal Sans and large. Detail sits in sections below. |
| **Zillow Zestimate / Redfin** | A value, its range and "how we got it", with comparables right underneath. | Every price shows its range, its basis and real comparables. |
| **CarGurus / Autotrader UK** | Deal labels against the market, on every card. | A verdict chip on every listing card (already in `ListingRail`). |
| **Kelley Blue Book / Edmunds** | Calm, stepped valuation forms with one question per step. | Estimate and Sell become stepped flows with a live answer. |
| **Stripe / Linear docs** | A readable column, a sticky "On this page" list, no decoration. | The Document template for legal pages, docs and methodology. |
| **ikman / Riyasewana (local)** | Dense, ad-first and noisy. This is what Sri Lankan buyers are used to. | Our contrast: the same market, but calm, sourced and explained. |

**The rules every page follows**:

1. **One answer above the fold.** The hero states the page's single most useful fact, live: a median, a value, a count or a deadline.
2. **The photo is the page's place, not decoration.** It's a real Sri Lankan scene that matches the page's subject (see the photo map in section 4).
3. **Numbers always carry their basis.** Each figure shows its source, period and sample size, and there are never more than 3 headline stats.
4. **Spend the boldness in one place per page.** Trends puts the lane picker on glass over the photo. Each page below names its one signature moment, and everything else stays quiet.
5. **Every state is designed.** Each page has a loading state, an empty state with a next step, an error state with a retry, and a free-plan lock that still teaches something.
6. **Reuse before inventing.** Pages are built from the kit in `src/components/page/`. Page CSS goes in one file per page (like `trends.css`), and no page adds its own hero, scrim or card.
7. **Hand-picked components stay**: the pushpin tear-off footer, ThemeToggle, BorderBeam, HeroFlipWords, AnimatedNumber/NumberTicker, Auth11, PricingPlansShowcase, MorphSlider, MorphingDialog, Marquee and the kibo ticker.
8. **Motion**: one moment per page (the hero rise, a chart drawing in, columns growing as they scroll into view). There's no fade-up on every card, and every animation is still under reduced motion.
9. **Pass bar**: at 375 px and 1280 px, in light and dark, in English, Sinhala and Tamil; no sideways scroll; visible keyboard focus; tests updated; 0 untranslated strings.

---

## 2. The reference build: Price trends ✅

**Job:** tell a buyer or seller which way a model's asking prices are moving, and why.

| Part | What it is |
| --- | --- |
| Hero (full photo) | The lane picker (make, model, condition, district) on a glass bar over the Colombo street photo. Under it: the live median in large type, plus one sentence ("Toyota Vitz asking prices are down 17.2% since Aug 2026"). |
| Sticky tabs | History · Districts · For sale · Whole market · Hybrid tax · Import eras |
| History | The trend chart, with a "Monthly figures" table built from the same data, and the free-plan prompt. |
| Districts | Where the model is listed: districts ranked by ads, with a share bar, average asking price and a "Lowest average" tag. Each row links to the district page. |
| For sale | A rail of the newest real ads for the lane, with deal verdicts and "See all on sale". |
| Whole market | The MotorMila price index (base month = 100) and an index for each make, with the current make highlighted. This puts the held price index live on the site. |
| Hybrid tax | Three price columns on an engine-size axis, with the 1,500 cc cliff drawn where it falls. Free users see the cliff explainer, and the band chart is Pro. |
| Import eras | The existing pre/post-freeze section. |
| About these prices | 3 plain answers, with FAQ structured data for search. |

Files: `src/pages/Trends.tsx`, `src/components/trends/*`, `src/styles/trends.css`.

---

## 3. Every other page

Each entry gives the page's job, the hero answer, the sections in order, the signature moment and the main risks. **Template** refers to the kit in `src/components/page/`.

### A. Buying (highest traffic, built first)

#### Listing detail `/listing/:id`
- **Job:** decide whether this car is worth calling about.
- **Hero:** the gallery is the hero (MorphSlider is kept). Beside it, a sticky price panel shows the asking price, the verdict against the fair value and its range, and Call / WhatsApp / Save / Compare.
- **Sections (tabs):** Price check · Specs · History · Area · Similar.
  - **Price check:** where this ad sits on a range bar against the cars it was compared with, the comparable ads themselves, and the confidence level.
  - **Specs:** only fields we actually know, in two columns.
  - **History:** the ad's own price changes, plus the ListingHistoryReport (Phase 3 go-live).
  - **Area:** the district's median and how quickly cars sell there.
  - **Similar:** a ListingRail.
- **Signature:** the price panel's range bar, with this ad's dot sliding into place.
- **Risks:** the hotlinked photo credit, phones (the price panel becomes a bottom bar), the 1,042-line file (split it into `components/listing/*`).

#### Make page `/cars/:make`
- **Job:** what this make costs in Sri Lanka, and which of its models to look at.
- **Hero (full photo, a used-car yard):** the make's median price, its ad count and its index change against last month (from the index segments).
- **Sections:**
  - **Models:** a photo-card grid of the top models, each with its median and ad count, plus a search box for the rest.
  - **Price by model:** one horizontal bar chart of model medians that can switch to a table.
  - **Districts:** the same ranked list as Trends.
  - **For sale:** a rail of current ads.
  - **FAQ:** an FAQ for this make.
- **Signature:** the model grid uses real listing photos (the best-rated photo per model), not icons.

#### Model page `/cars/:make/:model(/:year)`
- **Job:** the fair price for this model, by year of manufacture.
- **Hero:** the median price and its range, with year-of-manufacture chips (all, 2015, 2016…) on glass.
- **Sections:**
  - **Price by year:** columns per year of manufacture (from `cross_section_by_yom`).
  - **Mileage vs price:** the existing scatter chart, restyled.
  - **History:** a mini trend chart that links to Trends.
  - **Districts.**
  - **For sale:** a rail of current ads.
  - **US safety research,** when we have it.
  - **FAQ.**
- **Signature:** the price-by-year columns. Choosing a year also filters the rail.

#### District page `/locations/:district`
- **Job:** what cars cost here, and what people here buy.
- **Hero (the real place for Colombo, Kandy, Galle and Gampaha; a neutral yard otherwise):** the district median, its ad count and how fast cars sell, compared with the national figure.
- **Sections:**
  - **Popular here:** the top models, with medians compared to the national figures.
  - **Sri Lanka map:** the district price landscape, with this district picked out.
  - **For sale:** a rail of current ads.
  - **Nearby districts:** photo cards.
- **Signature:** "X% below the national median" written as one sentence and shown on a ±% bar.

#### Best picks `/best-picks`
- **Job:** the cars most clearly below the market this week.
- **Hero (dusk photo):** the single biggest real price cut this week, as a large number ("Rs 1.2 Mn cut on a 2018 Aqua").
- **Sections:**
  - **Top pick:** one featured card at twice the size.
  - **Ranked picks:** uniform cards, with filter chips for budget and body type.
  - **Biggest cuts this week:** a list of cuts, each with its before → after price.
  - **How picks are chosen:** a short explainer that links to How we price.
- **Free plan:** the 3 newest picks, with deal scores marked Pro.
- **Signature:** the top pick's price shown struck through, then the new price.

#### Compare `/compare`
- **Job:** choose between 2 to 4 cars.
- **Hero (short, yard photo):** the cars being compared, as photo chips you can remove, plus an "Add a car" search.
- **Body:** a sticky header row of the cars, then grouped rows (Price & value · Running costs · Specs · History). The best value in each row is highlighted. A "Differences only" switch hides rows where the cars match.
- **Signature:** the "Differences only" switch, which collapses identical rows with a spring.
- **Empty:** the photo, "Add two cars to compare" and suggested pairs (Aqua vs Prius, Vitz vs Swift).

### B. Selling and value

#### Estimate `/estimate`
- **Job:** a free, honest value for my car in under a minute.
- **Hero (short):** "What's your car really worth?" with step 1 (make and model) already on the glass.
- **Body (Tool template):** a stepped form on the left (car → year and mileage → condition → district). On the right, a live value panel shows a range bar that narrows as each answer comes in.
- **Result:** the value range with its confidence, comparable ads, how fast this car sells, and "List it" / "Get alerts".
- **Signature:** the range bar tightening step by step.
- **Risks:** stay honest when there aren't enough comparable ads (show the reason and the national median).

#### Sell `/sell`
- **Job:** list a car in minutes and price it right.
- **Hero (full, driveway photo):** "Your car, in its best light." plus the 3 steps and "Free to list".
- **Body:** a stepped flow (car → price → photos → contact → review) with a live preview card of the ad as buyers will see it. The price step embeds the Estimate range and warns when the price is far off the market.
- **Signature:** the live ad preview that updates as you type.
- **Done:** a success state with the review timeline and a share link.

#### Pricing `/pricing`
- **Job:** understand Free, Pro and Dealer, and trust the price.
- **Hero (dusk photo):** "Free while we're in beta." with a single "See the plans" button.
- **Sections:**
  - **Plans:** PricingPlansShowcase (kept).
  - **Compare plans:** a feature table with sticky plan headers.
  - **For dealers:** stock-sized plans.
  - **FAQ.**
- **Signature:** PricingPlansShowcase, with no other competing visuals.

#### Pro preview `/pro-preview`
- **Job:** show exactly what Pro adds, on real data.
- **Hero (dealer office photo):** the planned price, and "Notify me".
- **Sections:**
  - **A sample lane, fully open:** Trends' district and hybrid sections, unlocked for one lane.
  - **Locked views:** blurred real screenshots with lock captions.
  - **Reports.**
  - **Next step.**
- **Signature:** the unlocked sample lane, the same components Pro users get.

### C. Price intelligence

#### Price index `/price-index` *(goes live in Phase 3)*
- **Job:** the market's overall direction, by make and segment.
- **Hero (split hero, chart on the right):** the index value, its change against last month and since the base month.
- **Sections:**
  - **Index chart:** a full chart with the per-make lines toggleable.
  - **By make:** a table.
  - **Method:** a short note that links to How we price.
- Add a "Price index" entry under Prices in the menu, and link to it from Trends' "Whole market" section.

#### Official pulse `/official-pulse` (+ signal detail and guides)
- **Job:** government and import signals that move car prices, explained.
- **Hero (port photo):** the latest signal as a headline, with its date and source.
- **Sections:**
  - **Latest signals:** a timeline (date rail on the left, cards on the right).
  - **Signal guides:** photo cards.
  - **Vehicle and policy headlines.**
- **Detail pages:** Document template (Why it matters · How we read it · Related signals).
- **Signature:** the dated timeline rail.

#### Permits `/permits`
- **Job:** what a vehicle permit costs right now.
- **Hero (paperwork photo):** the current indicative permit price and its change.
- **Sections:**
  - **Permit price index:** chart plus table.
  - **What a permit is:** a short explainer.
  - **From permit to landed cost:** a link into the Calculator.
- **Risk:** admin-seeded data; label the source and date clearly.

#### How we price `/how-we-price`
- **Job:** earn trust in the numbers.
- **Hero (full photo):** "How we score prices." plus a worked example card (one real ad and how it was scored).
- **Body (Document template):**
  - What fair value means.
  - Confidence levels, shown as 3 visual examples.
  - Why asking prices aren't sale prices.
  - Data sources, with live counts.
  - How often the data updates.
  - Limitations.
- **Signature:** the worked example, with each step highlighted as you read.

#### EV hub `/ev-hub` and EV chargers `/ev-chargers`
- **EV hub job:** should I buy an EV here?
  - **Hero (charger photo):** the EV share of ads and the median EV price.
  - **Sections:** Top EV models (photo cards) · Cost of owning against petrol (ResultPanel with a breakdown bar) · Buyer checks (battery health, charging fit, duty) · For sale (rail).
- **EV chargers job:** chargers near me.
  - **Hero:** the number of chargers and the largest network.
  - **Body:** a map panel with radius controls, then a station list that can be filtered.
  - **Signature:** the radius control redrawing the map's range ring.

### D. Tools (Tool template: inputs left, sticky result right, a result bar on phones)

| Page | Hero answer | Result panel | Signature |
| --- | --- | --- | --- |
| **Import calculator** `/calculator` | Landed cost for the default import (live) | A tax stack with a bar for each tax (duty, surcharge, excise, SSCL, VAT) and a shareable link | The tax stack building as you type the CIF price |
| **Afford** `/afford` | "Cars you can afford: N" | Your budget against the CBSL LTV cap, then a rail of matching ads | The ad rail filtering live as the budget changes |
| **Safe transfer** `/safe-transfer` | Your 14-day deadline, counting down | A checklist progress rail, the cost estimate and the sale agreement PDF | The deadline date and a progress ring |
| **Finance / Inspection / Insurance** `/finance`, … | What you'll get, and when | The request form, with a "What happens next" timeline | The timeline of who calls you and when |

### E. Account (Account template: calm single column)

| Page | Plan |
| --- | --- |
| **Sign in / up / reset** | Auth11 (kept). Only copy and spacing get polished. |
| **Alerts** `/alerts` | Short photo hero with "N alerts · M new matches". Alert cards show the criteria as chips, the cheapest match and a "See matches" rail. The empty state has a photo and a "Create your first alert" button with examples. |
| **Saved / Profile (My listings)** | Short photo hero. Listing rows with status pills (In review · Live · Removed), with views and the price against the market. |
| **Settings** | Short photo hero. Grouped settings (Appearance with a live theme preview, Language, Compare tray, Units, Low-data mode, Feedback, About). |
| **Checkout return** | Short photo hero with the payment status, the next step and a receipt link. |

### F. Documents (Document template)

| Page | Plan |
| --- | --- |
| **Privacy · Terms · Cookies · Delete account · Bot** | Short photo hero (tea-country mist). A 68-character column with the sticky "On this page" list and the effective date. Cookies gets a clean table. |
| **Remove a listing** | Short photo hero. A two-path chooser ("Remove a listing" or "Remove my data") and a form with the 72-hour promise as a timeline. |
| **Docs** | Short photo hero. A three-column card index (Data · Scores · Workspaces · Plans), then sticky-list articles. |
| **Android app** | Keeps its own hero (the phone and screenshots); no full-bleed photo (owner decision, 28 Nov). Real screenshots in a scroll-snapped device row, an install guide with numbered steps (a true sequence), trust details (signature, SHA-256) and an FAQ. |
| **404** | Full photo hero (done). Search plus 4 popular destinations. |

### G. Pro and dealer workspace (Phase 7, after all public pages)

A full redesign: a left navigation rail, a workspace overview (stock, demand, price gaps), inventory against the market, district demand, lead flow and exports. It gets its own plan when we reach it.

---

## 4. Photo map

| Photo | Pages |
| --- | --- |
| Colombo street, late afternoon | Trends, Model page, How we price |
| Used-car yard (Axio and Allion) | Make page, Compare, Estimate, Inspection, district fallback |
| Districts (Colombo, Kandy, Galle, Gampaha) | District pages for those places |
| Galle Face at dusk | Pricing, Best picks, Checkout |
| Colombo port at dusk | Calculator, Official pulse (+ detail, guides) |
| Driveway Aqua | Sell, Profile |
| Mall-park charger | EV hub, EV chargers |
| Paperwork and key | Permits, Finance |
| Registration book and handshake | Safe transfer, Insurance, Remove a listing |
| Dealer office at night | Pro preview, Dealer |
| Mirissa beach road | Afford, Settings |
| Tea-country mist / Negombo coast / Colombo lane at night | Legal pages / Docs / Alerts |
| Rural fork at night | 404 |

**Still worth generating** (prompts go in IMAGE_PROMPTS.md when we reach each page): Kurunegala and Jaffna district photos, a Best picks "deal" photo, and a Compare photo of two cars side by side in a showroom.

---

## 5. Build order and status (updated 28 Nov 2026)

Legend: ✅ rebuilt on the page kit · ◐ already on the Tool/Document template, one signature moment added · ⬜ not started.

1. ✅ **Price trends** (reference build)
2. ✅ **Listing detail**: Price check · Specs · History · Area · Similar as sticky-tab blocks; "AI Value" is now "Fair price" (`components/listing/*`, `lib/priceCheck.ts`). Open: "how quickly cars sell" in Area (the API has no per-model velocity figure yet) and splitting the price panel and gallery out of the ~970-line page.
3. ✅ **Make**, **Model** and **District** pages: photo heroes with live figures, model tiles with real ad photos, price-by-model and price-by-year bars (chart/table toggle), year chips on the model hero, district-against-country sentence on a ± bar, FAQ with structured data (`components/hub/*`, `styles/hubs.css`).
4. ✅ **Best picks** (biggest-cut hero, budget and body filters, "how picks are chosen") and **Compare** (photo chips, grouped rows, designed empty state).
5. ✅ **Pricing** (kit hero, FAQ with structured data; PricingPlansShowcase untouched) and **Pro preview** (kit sections; the sample lane stays the one open item).
6. ◐ **Estimate**: already a stepped quiz with a sticky summary and range bar; no change needed beyond the kit.
7. ◐ **How we price**: worked example added (one real ad scored step by step, reusing Price check). ◐ **EV hub**: model tiles use real EV ad photos. ◐ **Official pulse**: dated timeline rail. ◐ **Afford**: live rail of cars that fit. ◐ **Safe transfer**: 14-day countdown ring.
8. ✅ **Price index** is live at `/price-index` (hero with the index and change, line chart with up to four makes beside it, chart/table toggle, by-make table, method); "Price index" is in the Prices menu. ✅ **Permits** rebuilt (hero with top price, count and last-updated date, proportional bars, "what a permit is"). ◐ **Sell** (already a stepped flow with a live ad preview), **EV chargers** (the radius control already redraws the range ring) and **Calculator** (already a per-tax stack) needed no change.
9. ⬜ **Lead pages**, **Account** pages (alerts, saved, profile, settings, checkout return; behind sign-in, so not reviewed visually) and **Documents** pages (legal pages already use the readable column with a photo hero; removal, docs, mobile app not reworked).
10. ⬜ **Pro and dealer workspace** (own plan) and **homepage refinement**.

Each step ships as its own reviewable change, checked at 375 px and 1280 px, in light and dark, and in all three languages, with tests updated.
