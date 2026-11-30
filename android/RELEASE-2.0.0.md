# Motormila Android 2.0.0 — showroom v3

The app now speaks the website's language: photography first, paper and ink,
evidence over decoration. Everything below ships in `versionCode 25`.

## What changed

**A mobile page kit** (`ui/kit`) mirroring the site's page templates:

- `MmPhotoHero` — the full-bleed house photograph under a two-stop scrim, with
  dot eyebrow, two-tone display title, body copy, an optional slot for the
  search entry, actions, up to three sourced figures and a live caption about
  what the photo shows. `MmCompactHero` is the paper band for tools, accounts
  and documents, so the work starts on the first screen.
- `MmDotEyebrow`, `MmTwoToneHeading`, `MmSectionHeader`, `MmSection` — one
  label and heading language across every screen.
- `MmStatStrip` — two or three figures, each carrying its source and period,
  stacked automatically at large font scales so translations never clip.
- `MmSourceLedger`, `MmMethodBlock`, `MmResultPanel` (with a stacked
  breakdown bar), `MmChartCard` with a table view of the same numbers.
- `MmPhotoCard`, `MmFaqList`, `MmReportTabs`, `MmDocumentToc`,
  `MmToolLayout` (inputs first, floating summary jumps to the result),
  `MmPhotoEmptyPanel`.

**Tokens** now match the site exactly: the 8/10/12/16/24dp radius scale
replaces the old soft 24–32dp corners, and the two cool greys left over from
the previous token set are warm neutrals again. Glass survives only in the
floating tab bar.

**Photography** ships in the APK: the Colombo, Kandy, Galle and Gampaha house
photos plus the four hub cards. A place only ever shows its own photo — towns
we do not hold fall back to the paper hero rather than borrowing another
town's picture.

**Screens rebuilt on the kit:** Home (a full-bleed district carousel captioned
with that district's live ads, median asking and most-listed model, then the
market as evidence), search, best picks, district and make hubs, listing
detail (gallery over a sticky price panel, then the fair-price evidence),
compare, watchlist, alerts, the market desk (report tabs, chart cards with
tables), price index, official pulse, EV hub, permits, calculators,
valuation, auth, profile, settings, Pro and pricing, docs and legal, sell and
notifications.

**Website parity.** The eight pages the app was missing now exist natively,
reachable from the tools tab and by the site's deep links: what can I afford,
safe transfer (cost, checklist, sale agreement), how we price, cookies, the
Telegram bot page, listing removal, in-app account deletion, and the finance /
inspection / insurance lead forms. Password recovery is real too — request the
emailed link or set a new password from `motormila://reset-password?token=…` —
where the app previously showed a toast.

**Localisation:** every new string ships in English, Sinhala and Tamil with
placeholder parity.

## Reading the code

- `android/DESIGN-MOBILE-V3.md` — the design contract for this release.
- `ui/kit/` — the page kit; `ui/theme/` — tokens.
- `app/src/test/java/lk/motormila/app/ui/screenshots/ShowroomV3ScreenshotsTest.kt` — renders Home and the kit
  gallery in light and dark:
  `MM_SHOWROOM=1 ./gradlew :app:recordPaparazziDirectDebug --tests '*ShowroomV3ScreenshotsTest*'`
