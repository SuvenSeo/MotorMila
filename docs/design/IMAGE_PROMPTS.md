# Motormila photo set: ChatGPT image prompts

Every image slot below is already wired into the site. To replace a stand-in, overwrite the file at the path given (same name), plus its `-sm` copy where one is listed. No code change is needed. The slots currently hold temporary AI renders, which are the reason parts of the site still look generic.

## House style (paste this before every prompt)

> Photorealistic documentary photograph, shot on a full-frame camera with a 35mm lens at f/4, natural light only, true-to-life colour, gentle film contrast, a little atmospheric haze, no HDR, no lens flare, no neon, no glossy CGI reflections, no text, no logos, no readable number plates (plates out of focus, turned away or blank), no faces in focus. Sri Lanka, 2026. It should feel like a real photo from a good travel magazine, not an advert or a render.

**Why these rules:** AI images look fake when they are *too* perfect: supercars, wet showroom floors, orange-and-teal grading, symmetrical skylines. Ordinary Sri Lankan cars in real Sri Lankan places are what make the site feel trustworthy.

**Cars to use:** Toyota Aqua, Axio, Prius, Vitz, Land Cruiser Prado, Honda Vezel and Fit, Suzuki Wagon R and Alto, Nissan Leaf, plus three-wheelers. Avoid supercars and Range Rovers.

**Checklist before you send an image:** 4 wheels and 2 mirrors, wheels round, no melted badges, no garbled signs, correct left-side-of-road driving (Sri Lanka drives on the left, so cars are right-hand drive), sensible shadows.

---

## Priority 1: Home hero slideshow (3 photos, the most important)

**Slots:** `assets/hero/hero-colombo.webp`, `assets/hero/hero-kandy.webp`, `assets/hero/hero-galle.webp`
**Size:** 1920 × 1080 (16:9), plus a 960 × 540 copy named `-sm` (for example `hero-colombo-sm.webp`).
**Composition (important):** the headline and search sit over the **left half**, so keep the left 50% calm and darker (sky, road, shade, water). Put the car and the main interest on the **right third**. The caption sits in the bottom right, so keep the lower right corner from being too busy.

**1. Colombo:** `hero-colombo.webp`
> [house style] Golden-hour view along Galle Road beside the sea in Colombo, a white Toyota Aqua and a silver Honda Vezel driving in light traffic on the right side of the frame, the Lotus Tower small and soft in the far distance, warm low sun from the right, palm trees and the ocean on the left in soft shadow, calm and real, slightly hazy evening air, wide 16:9 composition.

**2. Kandy (hill country):** `hero-kandy.webp`
> [house style] Early morning on a winding road through tea estates in Sri Lanka's hill country, a white Toyota Land Cruiser Prado (or a silver Toyota Axio) on the road on the right third of the frame, rows of tea bushes, mist in the valley on the left, soft grey-green light, a small tea pluckers' path, no people in focus, wide 16:9.

**3. Galle (south coast):** `hero-galle.webp`
> [house style] Late-afternoon aerial-style view from a low hill of the coastal road near Galle, a silver Toyota Prius driving on the road on the right, coconut palms and rocks along the turquoise sea, the old Galle Fort lighthouse small and soft in the distance, gentle warm light, the left half mostly sea and sky, wide 16:9.

*Optional extra slides* (tell me and I'll add the slots): **Gampaha / Negombo lagoon** (a Suzuki Wagon R on a lagoon causeway at sunrise, with fishing boats), **Kurunegala** (a Honda Fit on a rural road with Ethagala rock behind).

---

## Priority 2: Navigation mega panels (4 photos)

**Slots:** `assets/nav/nav-buy.webp`, `nav-prices.webp`, `nav-tools.webp`, `nav-sell.webp`
**Size:** 1280 × 800 (16:10). White text sits over the **bottom third**, so keep it darker and simple.

**Buy:** `nav-buy.webp`
> [house style] A row of everyday used cars at an open-air vehicle sale yard in Sri Lanka (white Toyota Aqua, silver Axio, blue Suzuki Wagon R, grey Vezel), price boards turned away from camera, colourful bunting overhead, bright overcast daylight, shot at eye level from the end of the row, depth of field falling off.

**Prices:** `nav-prices.webp`
> [house style] Close-up over a person's shoulder holding a phone showing a simple price line chart (screen softly out of focus, no readable numbers), a white Toyota Aqua parked out of focus in the background on a Colombo side street, warm afternoon light.

**Tools:** `nav-tools.webp`
> [house style] A wooden desk with a calculator, a Sri Lankan vehicle registration book (no readable details), car keys on a Toyota key ring and a pen, soft window light from the left, calm and practical, shot from a slight angle above.

**Sell:** `nav-sell.webp`
> [house style] A clean silver Toyota Axio parked in a Sri Lankan home driveway behind a low painted gate, morning light, potted plants and a red-tiled roof edge, a hand holding a phone up to photograph the car (phone screen not visible), the car on the right half of the frame.

---

## Priority 3: Page headers (replace the remaining AI renders)

**Size:** 2400 × 1350 (16:9), plus a 1200 px wide `-sm` copy. Keep the **left 45%** calm, because page titles sit there.

| Slot (in `assets/`) | Used on | Prompt |
| --- | --- | --- |
| `price_intelligence_bg.webp` | Price trends | [house style] Late-afternoon view down a busy Colombo street lined with parked everyday cars and a moving three-wheeler, shot from a pedestrian bridge, long shadows, telephoto compression, left half mostly road and sky. |
| `page_home_hero_dusk.webp` | Pricing, Best picks | [house style] Blue hour on Galle Road beside the sea in Colombo, a few cars with headlights on, Galle Face Green and the ocean horizon on the left, calm sky gradient, street lamps, slight motion blur. |
| `auth_showroom.webp` | Sell, Sign in, Sign up | [house style] A white Toyota Aqua in a Sri Lankan home driveway behind a low painted gate, morning light, potted plants, a hand holding a phone taking a photo of the car (screen not visible), car on the right third. |
| `auth_night_city.webp` | Sign in (rotation) | [house style] Evening in a quiet Colombo residential lane, a grey Honda Vezel parked under a street lamp, warm windows of nearby houses, light rain just stopped, wet road reflecting lamp light, calm dark left side. |
| `auth_night_coast.webp` | Sign in (rotation), sign-in sheet | [house style] Dusk on the coastal road near Negombo, a silver Toyota Prius pulled over beside palm trees, pink-orange sky over the sea, car small on the right, wide calm sky on the left. |
| `auth_night_hills.webp` | Sign in (rotation) | [house style] Early morning mist on a winding road through tea estates near Nuwara Eliya, a white Land Cruiser Prado in the distance on the right, soft grey-green light. |
| `page_home_hero_night.webp` | Import tax calculator | [house style] Colombo Port at dusk from a distance, rows of newly imported cars on a terminal yard under tall floodlights, cranes and containers, cars small and orderly on the right, calm water and sky on the left. |
| `page_compare_hero.webp` | Estimate, Compare | [house style] A silver Toyota Axio and a white Toyota Allion side by side at an open-air used-car yard in Sri Lanka, price boards turned away, bunting overhead, overcast daylight, cars on the right half. |
| `page_home_hero_coastal.webp` | Afford | [house style] A blue Suzuki Wagon R parked by a quiet beach road near Mirissa in late afternoon, palm shade, relaxed and modest, car on the right, sea and sky on the left. |
| `alt2_page_features_bg.webp` | EV hub | [house style] A white Nissan Leaf charging at a public charger in a Colombo mall car park, charging cable visible, daylight from an open side, concrete pillars, car on the right third. |
| `trust_verification.webp` | Ownership transfer kit | [house style] Close-up on a desk: a Sri Lankan vehicle registration book (no readable details), car keys and a pen, two hands about to shake in soft focus behind, warm office daylight, objects on the right. |
| `alt2_page_insurance_finance.webp` | Permits | [house style] A neat stack of paper documents and a calculator beside a car key on a wooden table, a window behind showing a parked white car out of focus, morning light, subject on the right. |
| `dark_garage_silhouette.webp` | Pro preview | [house style] A small, tidy Sri Lankan car dealer's office at night, a laptop showing a price chart (screen out of focus), window behind with cars on a lit forecourt, desk on the right third, dark wall on the left. |
| `page_404_night.webp` | 404 page | [house style] A three-wheeler stopped at a fork in a quiet rural road at night under a single street lamp, two blank road signs pointing different ways, small subject on the right, dark open sky on the left. |

---

## Priority 4: Mobile app page (real screenshots beat any render)

The Android page shows **real screenshots** of the app (home, search, listing, alerts, compare), not generated phones. **Decision (28 Nov 2026): the page keeps its own hero (the phone and the screenshots) and does not get a full-bleed photo.** No lifestyle photo is needed.

---

## Priority 5: Photos the page redesign still needs (28 Nov 2026)

These unlock the last placeholders in the redesign. Until a photo exists the page uses the neutral used-car yard, never another town passed off as the right one. Size for all of them: 2400 × 1350 (16:9), plus a 1200 px wide `-sm` copy, left 45% calm for titles. Slot names below are suggestions: tell me when they are in and I will wire each one (district photos need a one-line change in `lib/visualAssets.ts`).

### District hubs (8 photos)

Each district page shows its own photo when we have one. Right now only Colombo, Kandy, Galle and Gampaha have one, so the other 20 districts show the neutral yard.

**Kurunegala:** `assets/district-kurunegala.webp`
> [house style] A silver Honda Fit on a quiet rural road in the Kurunegala district, the great granite rock of Ethagala rising soft and hazy behind paddy fields on the left, mid-morning light, the car on the right third of the frame.

**Kalutara:** `assets/district-kalutara.webp`
> [house style] A white Toyota Axio crossing a low bridge over the Kalu Ganga near Kalutara at golden hour, the white stupa of the Kalutara Bodhiya small and soft on the left bank, palms along the water, the car on the right third.

**Matara:** `assets/district-matara.webp`
> [house style] A blue Suzuki Wagon R on the coast road near Matara in the late afternoon, the sea and the small Parevi Duwa island soft on the left, warm low sun from the right, calm and real, the car on the right third.

**Jaffna:** `assets/district-jaffna.webp`
> [house style] A silver Toyota Vitz parked on a wide flat road in Jaffna, palmyra palms in a row on the left under a big pale sky, a whitewashed low wall, early morning light, the car on the right third.

**Ratnapura:** `assets/district-ratnapura.webp`
> [house style] A white Toyota Prado on a rain-wet road through green hills near Ratnapura, low cloud and rubber and tea slopes on the left, soft grey-green light, a roadside gem-seller's stall small and out of focus, the car on the right third.

**Anuradhapura:** `assets/district-anuradhapura.webp`
> [house style] A grey Honda Vezel on a dusty road beside the great white dagoba of Anuradhapura, small and soft in the distance on the left, hazy dry-zone morning light, a few trees, the car on the right third.

**Badulla:** `assets/district-badulla.webp`
> [house style] A silver Toyota Axio on a mountain road near Badulla with terraced tea hills and morning mist on the left, a small waterfall far away, soft cool light, the car on the right third.

**Negombo:** `assets/district-negombo.webp`
> [house style] A white Suzuki Alto on the causeway beside the Negombo lagoon at sunrise, outrigger fishing boats on the water on the left, a church spire small and soft, pink-gold light, the car on the right third.

### Page photos (2)

**Best picks, "the deal":** `assets/page_best_picks_deal.webp`
> [house style] A well-kept silver Toyota Aqua at a Sri Lankan used-car yard with a plain hand-lettered price board turned away from camera, a buyer's hand resting on the bonnet (no face), late-afternoon light, the car on the right third. It should feel like a good find, not an advert.

**Compare, two cars side by side:** `assets/page_compare_pair.webp`
> [house style] Two ordinary used cars parked side by side at a clean Sri Lankan dealer's forecourt, a white Toyota Aqua and a silver Toyota Prius, both facing the camera at the same angle, soft overcast light, the pair centred but the left 45% kept calm and darker for the title.

### Category tiles for the home band (5 photos)

Square-ish tiles (1200 × 900, 4:3), one vehicle each, plain real setting, no text:

- `assets/category-car.webp`: a white Toyota Axio parked in a Sri Lankan residential street.
- `assets/category-suv.webp`: a grey Honda Vezel on a coastal road.
- `assets/category-bike.webp`: a red TVS or Bajaj motorbike on a village road with the rider's back out of focus.
- `assets/category-three-wheeler.webp`: a yellow Bajaj tuk-tuk parked at a roadside tea kiosk.
- `assets/category-van.webp`: a white Toyota KDH van outside a Colombo shopfront.

### Sell wizard (3 small step photos, optional)

800 × 600 each: `assets/sell-step-details.webp` (hands filling in a form on a clipboard beside a car's registration book, nothing readable), `assets/sell-step-price.webp` (a pen and a calculator on a desk with a car key), `assets/sell-step-photos.webp` (a hand holding a phone up to photograph a car in a driveway, screen not visible).

---

## After you generate

1. Overwrite each file at its exact path, with its `-sm` copy where listed.
2. Tell me which ones are in, and I'll check every page at desktop and phone width in both themes before anything ships.
3. If an image looks even slightly synthetic (melted wheels, extra mirrors, warped text, plastic sheen, left-hand-drive cars), regenerate it. One fake photo undoes the trust the rest of the page earns.
