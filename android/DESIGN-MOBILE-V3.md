# Motormila mobile — design system v3 ("paper, ink and evidence")

The website's 27–29 November redesign is now the shared design language. This
document is its translation for the Android app: what the tokens are, which
component does which job, and the rules every screen keeps. Read it with
`android/NAV_CONTRACT.md` (screen signatures) and the web `DESIGN.md` (the
reasoning behind each rule).

The previous app language — liquid glass, 24–32dp corners, glow, decorative
stat bentos — is retired for content surfaces. Glass survives in one place
only: the floating tab bar that sits over scrolling content.

## What the site does, and what that means on a phone

| Site rule | Phone translation |
| --- | --- |
| Every page opens on a full-bleed house photograph with a scrim | `MmPhotoHero` — same photo set (`assets/hero`), same scrim, ivory type in both themes |
| Two-tone headline: ink lead, muted continuation, one face | `MmTwoToneHeading` (hero) / `MmPhotoHero(accent = …)` |
| Dot eyebrow above every block | `MmDotEyebrow` |
| Evidence over decoration: a number always carries a source and a period | `MmStatStrip` (≤ 3) · `MmSourceLedger` · `MmMethodBlock` |
| One flat action colour, quiet neutral surfaces, hairline borders | `MmButton` on `surfaceRaised`; borders are `MmColors.outline`, never shadows |
| Tighter geometry: 10px controls, 16px cards, 24px sheets | `MmShapes`: `sm` 10 · `md` 12 · `lg` 16 · `xl` 24 |
| Charts come with their table | `MmChartCard(table = …)` |
| Tools lead with the input, result stays close | `MmToolLayout` (floating summary bar jumps to the result) |
| Documents carry an "On this page" list | `MmDocumentToc` |
| Restrained motion; everything still under reduced motion | `MmMotion`; no entrance animation that hides copy |

## Colour

`MmColors` already carries the web values; v3 corrects the two cool greys that
leaked in from the old token set:

| Token | Light | Dark | Use |
| --- | --- | --- | --- |
| `background` | `#FAF8F6` | `#0C0A09` | Page ground (warm plaster / asphalt) |
| `surfaceRaised` | `#FDFDFB` | `#14110F` | Cards |
| `surface` | `#F4F2EE` | `#110E0D` | Bands, method blocks |
| `surfaceHigh` | `#F0EEEA` | `#221E1C` | Wells, unselected controls |
| `textPrimary` | `#1B1613` | `#F8F5F2` | Ink / ivory |
| `textSecondary` | `#69635D` | `#ACA39A` | Body support |
| `brand` | `#0067E6` | `#006AEB` | Fills only (white text ≥ 4.9:1) |
| `brandText` | `#0060D6` | `#5CA5FF` | Blue text and icons |
| `stage` | `#05060B` | `#05060B` | Photo ground, listing stage |

Deal bands are unchanged (great / good / fair / high / caution) and keep the
web contrast ratios; `caution` stays reserved for verify-first signals.

## Type

Cal Sans only, both tiers, exactly as the site: display cut for ≥ 24sp and
hero prices, Text cut for everything 11–20sp. Prices use tabular figures
(`MmType.price*`). Body copy is 15sp/22. Nothing readable below 11sp.

## Components (`lk.motormila.app.ui.kit`)

### Heroes — one per screen

```kotlin
MmPhotoHero(
    image = MmHeroArt.forDistrict(district),   // null → paper hero, never a wrong town
    title = "Kandy", accent = "live asking prices",
    eyebrow = "District", body = "…",
    caption = "412 ads · median Rs 8.4 Mn · most listed Toyota Aqua",
    size = MmHeroSize.Full,                    // Short for tools, accounts, documents
    topInset = statusBarHeight,
    stats = listOf(MmStat("Median asking", "Rs 8.4 Mn", "412 ads, 30 days")),
    slot = { /* the search entry, on Home and Search only */ },
)
```

`MmCompactHero(title, accent, eyebrow, body)` is the paper band for tools,
accounts and documents — no photo, because the work has to start on the first
screen.

### Sections and evidence

- `MmSection(title, eyebrow, description, actionLabel, onAction)` — one block
  of a page's argument. Keep the header to one line each.
- `MmStatStrip(items)` — two or three figures, each with `hint` (source and
  period). Never four.
- `MmSourceLedger(entries, total)` — the named marketplaces and their counts.
- `MmMethodBlock(title, steps)` — how a number was produced, numbered.
- `MmResultPanel(value, label, slices, rows)` — the answer, then the breakdown
  bar and the rows behind it.
- `MmChartCard(title, value, table, chart)` — chart with its own table view.
- `MmPhotoCard(image, eyebrow, title, meta)` — makes, districts, tools.
- `MmFaqList(items)` · `MmReportTabs(tabs)` · `MmDocumentToc(entries)` ·
  `MmToolLayout(...)` · `MmPhotoEmptyPanel(...)`.
- `MmHairline()`, `MmSurfaceBand { }` — rhythm without extra cards.

## Rules

1. **One hero per screen.** Hubs and marketing pages take the photo hero,
   tools and accounts the compact one. No screen adds its own scrim style.
2. **A place shows its own photo or none.** `MmHeroArt.forDistrict` returns the
   neutral yard for towns we do not hold; never caption one town's photo as
   another. District pages we do hold: Colombo, Kandy, Galle, Gampaha.
3. **Every price signal keeps its verdict and its method.** Asking vs typical
   asking, never "market value"; a score without its sample is not evidence.
4. **Numbers carry their context.** A figure without a source, period or
   sample size belongs in the body copy, not in a stat strip.
5. **No decorative surfaces.** No glow, no glass on cards, no gradients on
   controls, no rows of four stat cards, no italic accent words.
6. **Contrast and targets.** Body text ≥ 4.5:1, controls ≥ 3:1, tap targets
   ≥ 48dp, hero copy ≥ 4.5:1 over the scrim's darkest band.
7. **Light and dark parity.** Every screen is checked in both; photo heroes
   always take ivory type.
8. **Reduced motion.** Anything that moves honours `MmMotion.reduced`.
9. **Sinhala and Tamil.** New copy goes to `values/`, `values-si/` and
   `values-ta/` so key parity holds; long translations wrap, they never clip.
10. **Signatures hold.** `NAV_CONTRACT.md` screen composables keep their
    parameters; ViewModels keep their business logic.

## Where this shows up

Home (photo carousel over real districts, then the market in one search),
Search and the hubs (photo headers, filters above results), Listing detail
(photo gallery over a sticky price panel, then the fair-price evidence),
Compare, Prices / Trends / Index (report tabs, chart cards with tables),
Tools (compact heroes, inputs first, floating result summary), Account, and
the documents — each in light and dark.
