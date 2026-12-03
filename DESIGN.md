# MotorMila design guide

MotorMila helps people in Sri Lanka find vehicles across marketplaces and understand the asking price before they contact a seller. Every public page should make the buyer’s current task easy to identify and complete. This guide supplies the shared design rules. The approved homepage direction is recorded under "Approved direction" below. [Mockup review](docs/design/homepage-directions.html) · [Desktop preview](docs/design/homepage-preview.jpg)

## Live references

Captured in Chrome at 1440 × 1000 on 26 November 2026. Type sizes describe the captured desktop pages. The screenshots are reference material for internal review.

| Reference | Layout, type, color and spacing | Apply to MotorMila |
| --- | --- | --- |
| [AutoTempest](https://www.autotempest.com/) · [Screenshot](docs/design/references/autotempest.jpg) | A photo masthead gives way to a centered search panel around 920px wide. Source Sans 3 has a clear 40px headline and compact 16px navigation. White fields and a flat orange action share a 56px height, with a source-logo row close to the search. | Put search and clearly named listing sources in the same visual area. Align the filters and give the primary action one solid color. |
| [PCARMARKET](https://www.pcarmarket.com/) · [Screenshot](docs/design/references/pcarmarket.jpg) | A large centered vehicle photo sits next to a partial neighboring image across a 24px gap. Heavy DM Sans, warm off-white and deep green support the photo. The model, bid, time and location stay together under the image. The category links below get a generous band of whitespace. | Give a meaningful local vehicle feature room to breathe. Attach its model, district and pricing context directly to the photo. |
| [PistonHeads](https://www.pistonheads.com/buy/search) · [Screenshot](docs/design/references/pistonheads.jpg) | A desktop filter rail sits beside a three-column results area. Neutral gray and white separate the controls from the stock. An 18px bold asking price starts the caption under each 3:2 photo. Cards use roughly 16px inner spacing. PistonHeads uses Inter. | Give every listing the same positions for price, specs and seller. Keep filters visible on desktop and put one clear filter action above the mobile results. |
| [ikman](https://ikman.lk/en/ads/sri-lanka/cars) · [Screenshot](docs/design/references/ikman.jpg) | A green masthead, pale green-gray page and white result panel frame a left category rail and side-thumbnail rows. Open Sans stays compact. Prices are green and quick filters fit in compact 36px controls. | Use familiar district and category terms. Keep mileage and LKR close to the model title, especially in compact list mode. |
| [Cazoo](https://www.cazoo.co.uk/) · [Screenshot](docs/design/references/cazoo.jpg) | A narrow white search panel and a wider editorial photo share a saturated red-orange header area. Its branded sans gives the form a compact 20px title. Filter rows and button spacing are consistent. The saved-vehicle area returns to a quiet white canvas. | Keep the form readable beside a promotional story. Use a calmer surface where shoppers compare or save stock. |
| [Carwow](https://www.carwow.co.uk/) · [Screenshot](docs/design/references/carwow.jpg) | The campaign sits across a near-black masthead with a 56px condensed South East headline, GT Walsheim body text and a cyan action. A centered search comes before a compact line of category shortcuts. Lower sections have wider margins and a different background. | Feature one story at a time and keep everyday shopping links legible as a group underneath it. |
| [Porsche Finder](https://finder.porsche.com/us/en-US) · [Screenshot](docs/design/references/porsche-finder.jpg) | A centered 33px Porsche Next heading, a white canvas and black labels give way to a roomy two-column model selector. Images use consistent profile angles and sizes. Roughly 30px between heading groups holds the page together with very little decoration. | Use consistent vehicle scale, crop and label placement when people are choosing a model or body style. |
| [Bring a Trailer](https://bringatrailer.com/) · [Screenshot](docs/design/references/bring-a-trailer.jpg) | A charcoal search header and a separate white navigation bar sit above a centered 940px editorial column. Open Sans uses 22px section titles and 18px listing titles. The feature photo sits beside the summary and the latest bids start immediately below. | Give a lead vehicle a useful caption. Put market activity close enough to scan without navigating away. |
| [Motorway](https://motorway.co.uk/) · [Screenshot](docs/design/references/motorway.jpg) | A two-part hero pairs an oversized sans headline and registration form with a clean vehicle cutout. Yellow establishes the selling entry point against a white canvas. The short action and reassurance share a compact cluster with generous outer space. | On Sell, start with the vehicle and a concrete next action. Place the terms and trust evidence close to that action. |
| [Gooding Christie’s](https://www.goodingco.com/) · [Screenshot](docs/design/references/gooding-christies.jpg) | Full-width photography leads into white catalog sections. A condensed uppercase sans heading and short white copy sit in the darker part of the photo, roughly 80px from the left edge. The frame and catalog have enough separation for each to stand on its own. | Reserve broad photo treatments for a meaningful editorial subject. Choose the crop for legibility before placing text over the image. |

## Rules for every page

- **Hierarchy.** Give each route a plain-language heading, a primary task and a clear next action. Keep a real listing, a useful price example or the core input within the first desktop screen on buying and pricing routes. Keep introductions short enough that the main content remains easy to reach at 375px.
- **Type.** Use a single sans family across heading and body roles, with a supported Sinhala and Tamil fallback. Use sentence case, mostly 400–700 weights and tabular numerals for aligned prices or mileage. Keep body copy around 16px and secondary labels at 14px where practical.
- **Color.** Use one flat action color and quiet neutral surfaces per theme. Use semantic colors for states and pair every price signal with a readable label. Check WCAG AA text contrast and visible keyboard focus in the selected palette.
- **Spacing.** Start with a 4px base and standard 8, 12, 16, 24, 32, 48 and 64px gaps. Align page headings, filters, content and footers to the same column. Use about 40px side gutters on large layouts and 16px at 375px. Give controls and tap targets at least 44px.
- **Photography.** Favor actual seller or marketplace photography for published listings. Use a stable 3:2 crop in search results, preserve a vehicle’s full image in detail galleries and keep captions attached to the image they describe. Keep image placeholders at the same aspect ratio.
- **Pricing and trust.** Put LKR asking price beside an estimated fair-price range and explain the estimate’s source or method. Keep district, listing source and data freshness close to the evidence. Label empty, stale or partial data in plain language.
- **Visual exclusions.** No Inter, purple gradients, glowing buttons, isolated italic serif headline words, or rows of four stat cards. Use restrained borders and purposeful feedback motions. Respect reduced-motion preferences.

| Surface | Layout rule |
| --- | --- |
| Home and search | Maintain one clear starting point. Put useful stock immediately after the search on Home. Keep sort, applied filters and total results together on Search. |
| Vehicle detail and compare | Keep the photo, asking price, fair-value explanation and next step in the first content block. Align comparable values in the same order and keep vehicle labels visible. |
| Prices, trends and tools | Lead with the output or the input required to obtain it. Show units, timeframe, sample size where useful and accessible chart labels. |
| Sell, account and help | Use clear form labels and inline errors. Keep the next step, relevant terms and the request’s status in the same reading flow. |

## First-impression review

A reviewer assessed only the [current homepage screenshot](docs/design/current-homepage.jpg) and the screenshots from AutoTempest, PCARMARKET and PistonHeads. The homepage scored **6/10**. The headline and blue Search action are easy to spot. These issues are ordered by severity.

1. The staged showroom car dominates the frame without a connection to the everyday models named in search. It has no visible price, district or link to a listing.
2. The hero occupies about 880 pixels of the 1,000px screenshot. Shoppers see a mostly cropped toolbar and no LKR price or listing photo.
3. The `Nº 01` marker, italic blue headline word, glowing field and rows of pills compete for attention. “12 sources” and “AI VALUE” leave the provenance and price benefit abstract.

The reviewer’s three changes to reach 9 were to surface listed vehicles and useful filters on the first desktop screen, give the feature an actual locally relevant listing with a district and direct route, and replace decorative counters with named sources and one concrete, explained fair-price comparison.

## Approved direction (27 November 2026): "the live market as evidence"

The owner asked for a high-end, trustworthy overhaul that **keeps Cal Sans** and **keeps every hand-picked component**. The selected direction is close to A (search first). It also borrows the Ardeno studio's own language: paper and ink, the dotted motif, and the card fan from the studio website's hero. It applies these rules:

- **Imagery-led, grounded in data (hero v3, 27 Nov).** The home hero is a full-bleed district photo slideshow (`src/components/home/HeroSlideshow.tsx`, `src/styles/home-photo-hero.css`). Each slide is captioned with that district's live ads, median price and most-listed model, and links to a filtered search. Photos come only from the house-style set in `docs/design/IMAGE_PROMPTS.md` (slots in `assets/hero/` and `assets/nav/`; the current files are stand-ins). It marks itself `data-nav-stage="photo"` so the header runs transparent over it.
- **Header (rebuilt from scratch).** `src/components/header/SiteHeader.tsx` + `src/styles/site-header.css`: destinations with a sliding ink underline, a live-count search box that opens the command palette, mega panels (photo card plus links), solid with a blur after scroll, and a full-screen phone menu. The old Navbar, NavMegaMenu, NavMoreMenu and navFit are deleted.
- **Listing page:** photos and the sticky price panel share the first screen. The WebGL melt morph is kept: it renders on demand, loads the current photo first, and shows the real photo until its texture is ready (see `docs/design/SITE-AUDIT-2026-11.md`).
- **Two-tone headline, same face.** Ink lead plus a muted-grey continuation, both upright Cal Sans Display. No synthetic italic, no blue accent word, no `Nº 01` markers.
- **Evidence over decoration.** A live status pill, named marketplaces in the body copy, a source ledger with real counts, and a method section that mirrors `/how-we-price`. Every claim on the page is something the product does.
- **No locked stubs on Home.** Free visitors never see "Pro · coming soon" placeholders. Pro-only blocks render for Pro or admin users only, and one quiet upgrade strip under the grid remains.
- **Hand-picked components stay, with a job each.** BorderBeam lights the search only while it has focus. HeroFlipWords cycles real model names in the empty search field. AnimatedNumber shows the live ad count. The layoutId pill marks the active category. The pushpin tear-off footer, the neumorphic ThemeToggle, Auth11 and PricingPlansShowcase are untouched.
- **Warm neutrals.** Light-theme secondary, muted, accent, border and input tokens use hue 24–36 to sit on the plaster canvas, replacing the cool #f5f5f7 greys.
- **Home styles** live in `src/styles/home.css` (`.home-hero*`, `.home-fan*`, `.home-ledger*`, `.home-method*`, `.home-tool*`, `.home-eyebrow`).

The previous uncommitted search-first attempt (26 November) removed hand-picked components. It is kept on the branch `backup/wip-2026-11-26-search-first` and in a stash entry.

## Approved-direction handoff

Document the type scale, colors, spacing and component variants of any further direction here before applying it across the product. Use shadcn/ui primitives and variants for product components. Use Magic UI only for small feedback or state transitions, with a still state under reduced motion. Check each changed page at 375px and at desktop width for overflow, long translations, keyboard focus, touch spacing, alignment and pointer hover. Include loading, no-results and unavailable-data states in the pass.

## Page templates (Phase 0, 28 November 2026)

Every page other than the homepage is built from the kit in `src/components/page/` (import from `@/components/page`). Styles live in `src/styles/page-templates.css` under the `pg-` prefix. You can see every piece with real snapshot data at `/design-system`, which only exists in dev and is noindexed.

**Heroes** (`PageHero`): all variants take `eyebrow`, `title`, `accent` (the second, muted half of a two-tone h1), `body`, `actions` and `stats`.

- `variant="photo"` takes `image`, `imagePosition` and `caption`. It goes full-bleed under the header and sets `data-nav-stage="photo"`, so the header turns transparent with white type. Use it for hubs and marketing pages.
- `variant="split"` takes `image` or `media` (for example a live chart) and `caption`. Use it for price and insight pages.
- `variant="compact"` is a plain header for tools, accounts and documents.

**Layouts**

- `ToolLayout({hero, result, summary})` puts the inputs on the left and a sticky result on the right. On phones the result follows the inputs, and a floating bar shows `summary` with a "See details" jump to it.
- `ReportLayout({hero, sections})` with `ReportBlock id=…` gives a long page sticky pill tabs whose indicator follows the section in view.
- `AccountLayout({eyebrow, title, description})` is one calm column.
- `DocumentLayout({hero, toc, updated})` is a 68-character `.pg-prose` column with a sticky "On this page" list on desktop and a collapsible list on phones.

**Sections**

- `PageSection` takes `eyebrow`, `title`, `description`, `actions` and `tone="surface"`.
- `StatStrip` shows at most 3 items, each with a source.
- `PhotoCard` is a real photo with a scrim and caption.
- `ChartCard` wraps one chart and has a Chart/Table toggle built from the same figures.
- `ResultPanel` shows a polite live value, a stacked breakdown bar and rows.
- `ListingRail` is a scroll-snap row of real listings with deal verdicts.
- `FaqList` uses native disclosures and emits escaped FAQPage JSON-LD.
- `EmptyPanel` shows a photo, one sentence and one action.

The site-wide `FooterLinkGrid` sits above the pushpin footer and is built from `lib/siteNav`, so it always matches the header.

**Rules**

- No page adds its own hero, scrim or card styles. Extend `page-templates.css` instead.
- `CineHeader` and `cinematic*.css` are retired page by page as each page moves onto a template.
- Motion comes from the kit (hero copy rise, photo parallax, `view()` card reveals). All of it stays still under reduced motion.

### Every page opens on a full-bleed photo (28 November 2026)

The owner chose the full-bleed photo hero for the whole site. All three legacy header APIs now render `PageHero variant="photo"`:

- `CineHeader` maps `compact` to the short size.
- `PageHeader` does the same when it is given an `image`: `large` becomes full height and `compact` becomes short.
- `LegalPageShell` always shows the misty tea-country road.

The hero carries `.theme-photo`, which always takes the dark tokens, so anything a page puts in the hero (pickers, live figures, buttons) reads correctly in light mode too. Hubs and marketing pages use the full height. Tools, accounts and documents use the short size, so the work starts on the first screen.

The one exception is `/mobile-app`, which keeps its own hero built around the phone and real screenshots (owner decision, 28 November 2026).

Photo choices: district pages use the real place when we have it (`districtVisual`: Colombo, Kandy, Galle, Gampaha) and a neutral used-car yard otherwise. Never show one town as another.

## Showroom (2 December 2026): the market as an instrument

The homepage was rebuilt around one idea: **Motormila is a measuring device for the
island's car market**, so the page behaves like precision hardware rather than a
dealer brochure. Photography is a night plate under a scrim; type does the
shouting; data is set in hairlines and tabular figures with the same rules
everywhere.

**Surfaces and colour.** Two palettes, one system. Marketing sections use
neutral anodised ink (`#05070a` ground, `#0a0c10` plates) with `--sr-fg` ivory
text, `--sr-dim` for body and `--sr-faint` for labels. The brand blue
(`#0A7AFF`) is reserved for signal: the active index number, the gauge band,
sampled ad dots, focus rings and one call to action per screen. Deal green and
ember only mark price position. Light theme is the same system on paper
(`#f3efe8` ground, `#f6f3ef` plates, ink type), never an inversion. The
inventory keeps the product's own tokens, re-pointed inside `.sr-lot` so cards,
filters and chips share the neutral greys.

**Type.** Cal Sans only, unchanged. Display roles run at `clamp(2.9rem, 6.95vw,
7rem)` with −0.033em tracking and 0.94 line height; section titles
`clamp(2.1rem, 4.4vw, 4rem)`; micro labels are 9.5–11px, 600–700 weight, 0.14–
0.28em tracking, uppercase (Latin only — Sinhala and Tamil drop the tracking and
sit at 12.5px mixed case). Figures always use tabular numerals.

**Structure and spacing.** A 1440px shell with one gutter
(`clamp(1.25rem, 4vw, 4rem)`) shared by hero copy, lot header and every section.
Sections are separated by a single hairline and `clamp(4.5rem, 8vw, 8rem)`
vertical space. Chrome is one system: 1px rules, corner ticks, 3px radii on
plates, no shadows except the floating header capsule and the mega panel.

**Motion.** Scroll-linked parallax on the hero plate only, mask-reveal
headlines once per section, a single light sweep and film grain on the hero,
count-up figures, and hover-only magnetic nudges. Everything degrades to a
still page under `prefers-reduced-motion` and low-data mode.

**Components** live in `src/components/home/showroom/` with styles in
`src/styles/showroom.css` (prefix `.sr-`):

- `ShowroomHero` — night plate, masked headline, live readout floor. Phones get
  their own composition: copy and search on solid ink, the vehicle in a plate
  beneath, metrics two-up with freshness on its own row.
- `MarketTicker` — the live feed as a trading tape; hidden below 600px.
- `VerdictStage` — one real ad plotted against every priced comparable on a
  single axis (band, median, sample dots, marker). When our copy of the ad has no
  photo it shows a spec rail that points to the original ad instead of a
  stand-in vehicle.
- `DistrictAtlas` — the 25 district outlines, generated at build time by
  `scripts/build-district-map.mjs` into `src/lib/districtMap.ts`, shaded by
  median asking price with live ad counts; districts without ads are dashed.
- `RoadBand` — the editorial break: a blue-hour road, one statement, three
  facts that each have a page behind them.
- `HomeMethod` / `HomeTools` — the method ledger (with a worked example) and the
  tool index, both built from the same ruled-row grid.

The header (`SiteHeader` + `site-header.css`) became an instrument rail: cells
divided by hairlines, a sliding ink underline, and a mega panel whose body is a
solid plate. Once the page scrolls it lifts into an opaque capsule; the panel is
keyboard reachable from its caret and closes on Escape.
