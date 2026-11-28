# Motormila: full-site redesign plan (everything except the homepage)

28 November 2026. The homepage, the header, the photo set and the motion system are done. This plan covers the remaining 40 or so public routes, then the Pro/dealer workspace. After all of it ships, we come back and refine the homepage.

**Owner decisions (28 Nov 2026):**
- **Price index goes live in Phase 3**, built on the new template (route, nav entry and the listing-history report on the listing page).
- **The Pro and dealer workspace comes after all public pages** (Phase 7) and gets a full redesign, not a reskin.

**Fixed rules (from the owner):** Cal Sans everywhere. Keep every hand-picked component (pushpin footer, neumorphic ThemeToggle, BorderBeam, HeroFlipWords, AnimatedNumber/NumberTicker, Auth11, PricingPlansShowcase, MorphSlider, MorphingDialog, Marquee, kibo ticker). Real photography from the house set or real listing photos only. Motion comes from `premium-motion.css`.

---

## The approach: build the patterns, then move pages onto them

Most pages look generic for the same few reasons: the same `CineHeader` band, the same card stack, long single columns and text walls. Redesigning 40 pages one by one would repeat that work 40 times and drift. Instead:

1. **Phase 0** builds six page templates and a small kit of shared sections.
2. **Phases 1–6** move pages onto those templates, in order of traffic and revenue, redesigning each page's content and flow as it moves.

Every page that adopts a template inherits the photography, type, spacing, motion, light/dark behaviour and phone layout in one go.

---

> **Per-page detail:** see [PAGE-BY-PAGE-PLAN.md](PAGE-BY-PAGE-PLAN.md). Price trends is rebuilt as the reference page (28 Nov 2026).

## Phase 0: Foundation — DONE 28 Nov 2026

> Built in `src/components/page/` + `src/styles/page-templates.css`, documented in `DESIGN.md` ("Page templates"), demoed together on the dev-only `/design-system` page, unit-tested in `src/test/pageTemplates.test.tsx`. Pages adopt the templates from Phase 1 on.

### Six page templates (`src/components/page/`)

| Template | For | Shape |
| --- | --- | --- |
| **Photo hero** | Hub and marketing pages (makes, districts, EV, pricing) | A full-bleed photo like the homepage, with title, one-line promise, a live-data caption and a primary action. The header runs transparent over it. |
| **Split hero** | Price and insight pages (trends, pulse, permits, how we price) | Title and summary on the left, photo or live chart on the right, key numbers underneath. |
| **Tool** | Calculators and flows (calculator, afford, estimate, safe transfer, sell, lead forms) | Compact header, input column on the left, a sticky **live result panel** on the right (bottom sheet on phones), a stepper when the flow has steps. |
| **Report** | Long data pages (listing detail lower sections, trends deep-dive, district reports) | A sticky in-page tab bar (sections), numbered sections and a "jump to" menu on phones. |
| **Account** | Sign in/up, alerts, profile, settings | Calm paper surface, one column, Auth11 on auth pages, clear empty states with a photo. |
| **Document** | Docs, legal, removal, bot info | A readable 68-character column, a side table of contents on desktop and last-updated stamps. |

These replace `CineHeader` and the ad-hoc stage bands, so the old `cinematic*.css` can be retired page by page.

### Shared sections kit

- **Stat strip:** 2–3 live numbers with labels and sources (never a row of four decorative stats).
- **Photo card and category tile:** a real photo, scrim and caption (used for makes, districts and tools).
- **Live chart card:** one chart style (recharts with the theme) with an accessible table toggle.
- **Listing rail:** a horizontal row of real listing cards ("Similar vehicles", "In this district").
- **FAQ:** an accordion with structured data for SEO.
- **Empty state:** a photo, one sentence and one action.
- **Result panel:** a sticky number with a breakdown bar and share/save actions.
- **Footer link grid:** a compact grid above the pushpin footer (kept), for scanning and SEO.

**Done when:** the templates are built, documented in `DESIGN.md`, demoed on one page each, and tested at 375 px and 1440 px in both themes and all three languages.

---

## Phase 1: Buying funnel and SEO hubs (highest traffic, about 2–3 rounds)

| Page | Route | Redesign | Template | Size |
| --- | --- | --- | --- | --- |
| **Listing detail** | `/listing/:id` | Finish what's started. Price check, history, ownership and seller become tabs; a sticky mini price bar appears on scroll (desktop too); "AI Value" is renamed to "Fair price"; the score chips ("Sell speed", "Ad health") get "?" explanations; add a Similar vehicles rail; make the Trust Check scannable (pass/warn rows). The gallery morph is kept. | Report | L |
| **Make hub** | `/cars/:make` | A photo hero (best real listing photo of that make), live stats (ads, median, price trend), a model grid with real photos, a price-by-year chart, a listings rail, FAQ. A big SEO surface. | Photo hero | M |
| **Model / year hub** | `/cars/:make/:model(/:year)` | The same pattern, deeper: price by year and mileage, fair-price ranges, best-value listings, the trend and common questions. | Photo hero + Report | M |
| **District hub** | `/locations/:district` | A district photo (the house set: Colombo, Kandy, Galle and Gampaha are done; more needed), live market numbers, top models, a price map and a listings rail. | Photo hero | M |
| **Best picks** | `/best-picks` | A ranked list of listings below fair price with the reason shown on each, filter chips and a "why this is a deal" explainer. | Split hero | M |
| **Compare** | `/compare`, `/compare/:slug` | Show an example comparison when empty; a side-by-side table with aligned rows and the better value highlighted; a sticky vehicle header with photos; a share link. | Tool | M |

## Phase 2: Selling and valuing (conversion, about 2 rounds)

| Page | Route | Redesign | Template | Size |
| --- | --- | --- | --- | --- |
| **Sell** | `/sell` | A 3-step wizard (vehicle → price → photos and contact) with a live **fair asking price meter** beside it using the existing price logic, a cover photo preview that is the user's own photo, and trust notes next to the action. | Tool | L |
| **Estimate** | `/estimate` | A quick stepper, then a results page: a large price range, how confident it is, comparable ads with photos, "list it" and "set an alert" actions, and a shareable card. | Tool | M |
| **Pricing** | `/pricing` | Keep PricingPlansShowcase. A photo hero with one statement, then "what you get today vs Pro", FAQ and trust (sources, method). Remove the template-style highlighted word. | Photo hero | M |
| **Pro preview** | `/pro-preview` | Product tour: 3–4 real screenshots of Pro features with captions and a waitlist action. | Split hero | S |

## Phase 3: Price intelligence (authority and SEO, about 2 rounds)

| Page | Route | Redesign | Template | Size |
| --- | --- | --- | --- | --- |
| **Trends** | `/trends` | A model picker first, one large chart with the headline change, district and hybrid-tax sections as tabs, and "what moved prices" annotations. Retire the particle map. | Split hero + Report | L |
| **Official pulse** | `/official-pulse` (+ `/:id`, `/guide/:key`) | A card grid by category (DMT, customs, tax) with dates and impact tags, a timeline view, and readable detail pages using the Document template. Drop the fake-italic "*pulse.*". | Split hero + Document | M |
| **Permits** | `/permits` | Live permit price chart, how permits work (visual steps), latest trades table. | Split hero | S |
| **How we price** | `/how-we-price` | Diagram-led: an annotated example listing showing how comparable ads are chosen and how confidence is set, with the full text below and FAQ. | Document | M |
| **Price index** (approved) | `/price-index` | Ship the built and held feature on the Split hero: index line, segments and method. Re-add the route, the "Price index" entry in the Prices menu and the `ListingHistoryReport` section on the listing page. | Split hero | M |

## Phase 4: Tools (about 1–2 rounds)

| Page | Route | Redesign | Template | Size |
| --- | --- | --- | --- | --- |
| **Import tax calculator** | `/calculator` | Inputs on the left; a result panel with a stacked breakdown bar (CIF → duty → surcharge → excise → VAT → total); gazette source and date; presets for popular models. | Tool | M |
| **Afford** | `/afford` | Budget and monthly sliders driving a live list of matching real listings, with leasing assumptions shown. | Tool | M |
| **Safe transfer** | `/safe-transfer` | Numbered visual checklist with progress, a deadline card, a cost card and a printable agreement. | Tool | S |
| **Finance / inspection / insurance** | `/finance`, `/inspection`, `/insurance` | One lead-form pattern: a photo, what happens next (3 steps), a short form, consent and status. | Tool | S |
| **EV hub** | `/ev-hub` | EV model cards with real photos, a running-cost calculator first, battery FAQ and a charger map link. | Photo hero | M |
| **EV chargers** | `/ev-chargers` | Map first, a list with filters, and a charger detail sheet. | Tool | S |

## Phase 5: Account and app (about 1 round)

| Page | Route | Redesign | Template | Size |
| --- | --- | --- | --- | --- |
| **Sign in / up / forgot / reset / verify** | auth routes | Keep Auth11. Use the house photos (rain street, coast, tea hills). The form renders instantly; a short "why sign in" list (alerts, saved cars). | Account | S |
| **Alerts (saved)** | `/alerts` | Saved vehicles as cards with price-change badges, saved searches with match counts, and an empty state with a photo. | Account | M |
| **Profile / my listings** | `/profile` | My ads with status, views and a fair-price check per ad; edit and renew actions. | Account | M |
| **Settings** | `/settings` | Grouped settings (appearance, language, notifications, data), with the account deletion link in a danger zone. | Account | S |
| **Mobile app** | `/mobile-app` | Keeps its own hero: the real app screenshot on the phone, QR and APK details, a feature strip and release notes. No full-bleed photo (owner decision, 28 Nov 2026). | Own layout | S |
| **Checkout return** | `/checkout/return` | A clear success/failure state and next steps. | Account | S |

## Phase 6: Documents and utility (about 1 round)

Docs, Privacy, Terms, Cookies, Removal request, Account deletion, Bot info and 404 all move to the **Document** template (the 404 keeps the night-junction photo and search). These are small and fast once the template exists.

## Phase 7: Pro and dealer workspace (full redesign, after all public pages, about 2–3 rounds)

`/pro` and `/dealer` are tools people work in for hours, so they get an **app workspace** look, not marketing pages: a left sidebar, dense tables, keyboard shortcuts, saved views, export. Same tokens and type, calmer surfaces, no hero photos. Owner decision: a full redesign of both workspaces (layout, navigation, every panel and chart), not a reskin. The admin console stays last (internal only).

## Then: back to the homepage

With every page on the new system, refine the homepage against it: a "Shop by type" photo band, a popular-models rail, a visual method section and a final pass on the hero copy and motion.

---

## Photos still needed (ChatGPT, same house style)

- **District hubs:** Kurunegala, Kalutara, Matara, Jaffna, Ratnapura, Anuradhapura, Badulla and Negombo (one each, 16:9, with a car in the right third).
- **Make hubs:** use real listing photos (best-rated photo per make); no generation needed.
- **Category tiles (home band):** car, SUV, bike, three-wheeler, van.
- **Sell wizard:** three small step illustrations or photos (details, price, photos).
- **Pro preview and dealer:** real screenshots (I'll capture them).

I'll write the exact prompts when each phase starts.

## Done when (every page)

- 375 px and 1440 px, light and dark, English, Sinhala and Tamil: no overflow, no invisible text, no content waiting on an animation.
- Keyboard and screen-reader pass: one `h1`, landmarks, focus visible.
- Real data and loading, empty and error states designed.
- Tests updated, typecheck and lint clean, and checked in the browser before it ships.
