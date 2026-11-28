# Motormila: full site audit and redesign plan (27 November 2026)

Checked on the live site (motormila.pages.dev) and the local build at 1440 × 900 and 375 × 812, in both themes. **Done** means it is fixed in the working tree (not deployed yet). The rest is the plan, in priority order.

## Already done in this round

| Area | What changed |
| --- | --- |
| **Header** | Rebuilt from scratch (`src/components/header/SiteHeader.tsx`, `src/styles/site-header.css`). It has a search box with the live ad count that opens the command palette (Ctrl/⌘ K), mega panels with a photo card and the section's links, transparent white type over a photo hero that turns solid with a blur on scroll, and a full-screen phone menu. The old capsule navbar and about 450 lines of its CSS are gone. |
| **Home hero** | A full-bleed photo slideshow (`HeroSlideshow.tsx`, `home-photo-hero.css`): one district per slide, captioned with that district's live ads, median price and most-listed model, with a "See vehicles in …" shortcut. Only the first photo loads up front; it pauses off screen and for reduced motion. The build preloads the first slide, not the old Porsche. |
| **Listing gallery** | The WebGL melt morph is kept and fixed. (1) The frame showed **nothing** until every photo had downloaded through the proxy; the real photo now stands in until the morph is ready. (2) The engine redrew at **60 fps forever**, even when idle (the lag); it now draws only during a transition or drag (measured: 0 idle draws, about 38 per transition). (3) It now loads the current photo first, then its neighbours, two at a time. (4) Clicking "next" before a photo arrived used to melt into black; a late photo now lands mid-transition. (5) The rail's last thumbnail no longer gets sliced; it fades and snaps instead. (6) There is a dev-only `/img` proxy, so the morph can be tested locally. |
| **Listing layout** | On desktop the photos and the sticky price panel share the first screen (price, verdict and "View on source" without scrolling). |
| **Inner page titles** | The page header's entrance animation started at `opacity: 0`, so on a slow phone, a slow load or a background tab, **every inner page's title was missing**. It now only slides, and is visible from the first frame. |
| **Light-mode invisible text** | Panels marked `theme-dark` follow the page into light mode, but several pages hard-coded white text inside them ("No cars selected yet" on Compare, the How-we-price confidence table, EV, Permits, Safe transfer…), which showed as white on white. One rule now maps it to the theme's ink. |

## Page by page

| Page | What's wrong now | Redesign plan | Needs photos | Priority |
| --- | --- | --- | --- | --- |
| **Home, below the hero** | Listings, market pulse, method and tools are solid. The fuel-mix and signals strips are dense and text-heavy, and the footer pushpin is a hand-picked signature to keep. | Add an image-led "Shop by type" band (cars, SUVs, bikes, three-wheelers, vans) with real-looking category photos, and a "Popular models" strip using real listing photos. Make the method section visual, with three small photos or illustrations. | 5 category photos | 1 |
| **Listing detail** | Lower panels (Trust Check, ownership planning, description, seller) are a long column of same-looking cards. "AI Value" naming with a sparkle icon. "45 Sell speed / 71 Ad health" with no explanation. | Group into tabs or anchored sections (Price check · History · Ownership · Seller), with a sticky mini price bar on scroll for desktop too. Rename "AI Value" to "Fair price". Add "?" explanations to the score chips. Add a "Similar vehicles" carousel with real photos. | None (real listing photos) | 1 |
| **Trends** | Particle-map header (decorative), stacked KPI cards, long page. | Lead with a model picker and one large chart; add a photo header from the set; group district and hybrid sections in tabs. | `price_intelligence_bg` | 2 |
| **Pricing** | The headline sits in a highlighted box ("business") over a faded photo; it reads like a template. | Keep your PricingPlansShowcase. Replace the header with a clean statement plus a real photo, and add an FAQ and "what you get today vs Pro" comparison. | `page_home_hero_dusk` | 2 |
| **Sell** | The header is a dark render of a headlight; the form is long. | Use the driveway photo; turn the form into a 3-step wizard with a live "fair asking price" meter beside it (you already have the price logic). | `auth_showroom` | 1 |
| **Compare** | The empty state was invisible in light mode (fixed). Otherwise a big empty panel. | Show an example comparison (two real popular cars) when empty, so the page explains itself. | Optional | 2 |
| **Estimate / valuation** | Washed-out photo header; the stepper is OK. | Keep the stepper; result screen with a large price range, comparable listings with photos, and a share card. | `page_compare_hero` | 2 |
| **Import tax calculator** | Dense but useful. | Keep the logic; visual breakdown bar (CIF → duty → surcharge → VAT → total), and a photo header. | `page_home_hero_night` | 3 |
| **Official pulse** | Text only, with the fake-italic "*pulse.*" accent. | Remove the italic accent; card grid with category icons and dates; a timeline view. | None | 3 |
| **How we price** | Long wall of text; title hidden (fixed). | Diagram-led: an annotated example listing showing how the comparable ads are picked; keep the full text below. | 1 diagram (I can build it in code) | 2 |
| **EV hub / chargers** | Washed header; faint card text (fixed). | EV model cards with photos, a running-cost calculator first, map below. | `alt2_page_features_bg` | 3 |
| **Sign in / Sign up** | Half-screen AI night photo; the form side looked empty in testing. | Keep Auth11 (hand-picked). Use the real photo set with a short "why sign in" list (alerts, saved cars); verify the form renders immediately. | `auth_night_*` | 2 |
| **Mobile app** | Nearly blank on first paint (entrance animations); phone mockups. | Real app screenshots in a device frame; a QR code and APK info up top; the lifestyle photo. | Screenshots + 1 photo | 3 |
| **Safe transfer, Permits, Afford** | Fine functionally; washed photo headers. | Photo headers from the set; checklists as numbered visual steps. | Listed in prompts | 3 |
| **404** | Plain but clear. | Use the three-wheeler-at-a-fork photo; keep the search. | `page_404_night` | 3 |
| **Footer** | Your pushpin tear-off footer (kept). | Keep it; add a compact link grid above it (sections, tools, legal) for scanning and SEO. | None | 2 |

## System-wide rules going forward

1. **Never hide content behind an animation.** Entrances may move things, but text and controls are visible from the first frame.
2. **Never hard-code `text-white` on a surface that follows the theme.** Use `text-foreground` / `text-muted-foreground`; white is only for type on photos (wrap those in `.cine-on-photo`).
3. **Photos:** only from the house-style set in `IMAGE_PROMPTS.md`, or real listing photos. No supercars, no foreign skylines.
4. **Decoration must carry information.** Captions show live data, slides link to filtered searches, charts have numbers.
