import { Suspense, useState, useEffect, useRef, useCallback } from 'react';
import { lazyWithRetry } from '@/lib/lazyWithRetry';
import { DeferredSection } from '@/components/DeferredSection';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { useParams, useNavigate, useLocation, useNavigationType, Link } from 'react-router-dom';
import {
  ArrowLeft,
  MapPin,
  Calendar,
  Share2,
  Fuel,
  Gauge,
  Settings2,
  MessageCircle,
  Car as CarIcon,
  Zap,
  Sparkles,
  Clock,
  AlertTriangle,
  PlugZap,
  Scale,
} from 'lucide-react';
import { getListingGeo, getListingHistoryReport, getListingSafetyResearch, formatPrice, isSameListingAd } from '@/services/api';
import { peekListingSeed, peekRecentBundle, takeListingBundle, type ListingBundle } from '@/lib/listingHandoff';
import { TrustCheckPanel } from '@/components/TrustCheckPanel';
import { SnapshotModeNotice } from '@/components/SnapshotModeNotice';
import { getSourceAttribution } from '@/lib/sourceAttribution';
import { parseFlexibleTime } from '@/lib/parseTime';
import type { TrustRelatedListing } from '@/lib/trustSignals';
import type { EnrichmentEnvelope, ListingFmvDetail, SafetyResearchResponse } from '@/services/api';
import type { CarListing, PriceHistoryInfo, SellerTrustProfile } from '@/types/car';
import { fmvSummaryFromVerdict } from '@/lib/fmv';
import { isVerdictOk, priceFloorLkr, resolveListingVerdict } from '@/lib/priceVerdict';
import { plausibleEngineCc } from '@/lib/engineCapacity';
import { getListingImageList, pickVehicleImageUrl } from '@/lib/listingImage';
import { toast } from 'sonner';
import { NhtsaModelsCard } from '@/components/NhtsaModelsCard';
import { SafetyResearchCard } from '@/components/SafetyResearchCard';
import { listingVin } from '@/lib/dataSanity';
import { ListingGeoCard } from '@/components/ListingGeoCard';
import { useCompareTray } from '@/lib/compareTray';
import { useNoindexRoute } from '@/components/RouteMeta';
import { useWatchlist } from '@/lib/watchlist';
import { formatListedDateTime } from '@/lib/listing-card-meta';
import { vehicleTokenLabel } from '@/lib/vehicleTokens';
import { ListingHistoryReport } from '@/components/ListingHistoryReport';
import { UpgradePrompt } from '@/components/UpgradePrompt';
import { useAppPreferences } from '@/lib/appPreferences';
import { useAuth } from '@/lib/authContext';
import {
  FREE_SIMILAR_LIMIT,
  freePlanText,
  hasFullPlatformAccess,
} from '@/lib/planLimits';
import type { ImportFuelType } from '@/lib/importTaxModel';
import { motion } from 'motion/react';
import { supportsViewTransitions, viewTransitionInFlight } from '@/lib/viewTransition';
import { fadeIn, fadeUp, revealContainer, revealItem, useReducedMotionOrLowData } from '@/lib/motion';
import { SaveHeartIcon } from '@/components/listing/SaveHeart';
import { trackEvent } from '@/lib/analytics';
import { canonicalizeMake, canonicalizeModel } from '@/lib/makeNormalization';
import { ListingLeadActions } from '@/components/money/ListingLeadActions';
import { computeDealBadge, dealBadgeFromVerdict } from '@/lib/dealBadge';
import { detectListingLeaseTakeover } from '@/lib/leaseTakeover';
import { estimateListingMonthly } from '@/lib/listingFinance';
import type { DealWhyData } from '@/components/listing/DealBadge';
import { Button } from '@/components/ui/button';
import { buttonVariants } from '@/components/ui/button-variants';
import { cn } from '@/lib/utils';
import { BeforeYouPayStrip } from '@/components/listing/BeforeYouPayStrip';
import { ListingStickyBar } from '@/components/listing/ListingStickyBar';
import { PriceCheck } from '@/components/listing/PriceCheck';
import { ListingState } from '@/components/listing/ListingState';
import { PricePanel, type PricePanelProps } from '@/components/listing/PricePanel';
import { ListingGallery } from '@/components/listing/ListingGallery';
import { ListingSpecs, type SpecRow } from '@/components/listing/ListingSpecs';
import { ListingAreaPanel } from '@/components/listing/ListingAreaPanel';
import { OwnershipPlanning } from '@/components/listing/OwnershipPlanning';
import { ReportBlockHead } from '@/components/listing/ReportBlockHead';
import { ListingRail, ReportBlock, SectionTabs } from '@/components/page';
import { silhouetteFor } from '@/lib/vehicleSilhouette';
import '@/styles/cinematic-pages.css';
import '@/styles/listing-page.css';

// The price-timeline chart pulls in recharts (chart-vendor, ~115 kB gz). It sits
// below the fold, so it loads on its own chunk once the page has painted.
const loadPriceTimeline = () => import('@/components/ListingPriceTimeline');
const ListingPriceTimeline = lazyWithRetry(() => loadPriceTimeline().then((m) => ({ default: m.ListingPriceTimeline })));

export default function ListingDetail() {
  // Warm the chart chunk once the hero has painted (idle), so it is usually
  // ready by the time the price history scrolls into view.
  useEffect(() => {
    const ric = window.requestIdleCallback;
    if (typeof ric === "function") {
      const handle = ric(() => void loadPriceTimeline().catch(() => {}), { timeout: 4000 });
      return () => window.cancelIdleCallback?.(handle);
    }
    const timer = window.setTimeout(() => void loadPriceTimeline().catch(() => {}), 2500);
    return () => window.clearTimeout(timer);
  }, []);

  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const routerLocation = useLocation();
  const navType = useNavigationType();
  const navTypeRef = useRef(navType);
  navTypeRef.current = navType;
  const keyRef = useRef(routerLocation.key);
  keyRef.current = routerLocation.key;
  const motionCalm = useReducedMotionOrLowData();
  // Entered under a View Transition (card → listing morph, route cross-fade)
  // or by Back/forward: the page swaps in at rest. The stage reveal (opacity +
  // 12px rise, ~600ms spring) used to run inside the morph: a second fade on
  // top of the transition's, the hero sliding under its own flight, and the
  // live snapshot re-rasterised every frame. Without the API, RouteTransition's
  // fade + rise already animates an in-app open: one animation, not two.
  // Reduced motion / low data: the page is simply there.
  const [enterAtRest] = useState(
    () =>
      motionCalm ||
      navType === 'POP' ||
      viewTransitionInFlight() ||
      (!supportsViewTransitions() && routerLocation.key !== 'default'),
  );
  // Below-the-fold sections reveal once as they scroll in (opacity only when calm).
  const onScroll = {
    initial: 'hidden',
    whileInView: 'show',
    viewport: { once: true, margin: '0px 0px -8% 0px' },
    variants: motionCalm ? fadeIn : fadeUp,
  } as const;
  const { t, localeTag } = useAppPreferences();
  const { hasProAccess, isAdmin } = useAuth();
  const fullAccess = hasFullPlatformAccess({ hasProAccess, isAdmin });
  // A card tap hands over its listing + decoded photo (lib/listingHandoff):
  // the header and hero paint at once while the detail data loads.
  const [seed] = useState(() => peekListingSeed(id));
  // Back/forward onto a listing this tab just showed: its bundle, painted at once.
  // (Not on the first entry of a page load, which is also a POP.)
  const [kept] = useState(() => (navType === 'POP' && routerLocation.key !== 'default' ? peekRecentBundle(id) : null));
  const [listing, setListing] = useState<CarListing | null>(kept?.[0] ?? seed?.listing ?? null);
  /** The detail bundle (listing, similar, history, FMV) has arrived. */
  const [dataReady, setDataReady] = useState(!!kept);
  const [similar, setSimilar] = useState<CarListing[]>(kept?.[1] ?? []);
  const [sellerProfile, setSellerProfile] = useState<SellerTrustProfile | null>(null);
  const [priceHistory, setPriceHistory] = useState<PriceHistoryInfo | null>(kept?.[2] ?? null);
  const [fmvDetail, setFmvDetail] = useState<ListingFmvDetail | null>(kept?.[3] ?? null);
  const [safetyResearch, setSafetyResearch] = useState<SafetyResearchResponse | null>(null);
  const [listingGeo, setListingGeo] = useState<EnrichmentEnvelope | null>(null);
  /** Cross-site linked listings; null = history service unavailable. */
  const [relatedListings, setRelatedListings] = useState<TrustRelatedListing[] | null>(null);
  const [loading, setLoading] = useState(!seed && !kept);
  const [loadError, setLoadError] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);
  // The hero keeps a plate inside its frame until the entry photo decodes (or
  // the card's photo is already under it), so the stage is never a bare box.
  const [heroPaintedId, setHeroPaintedId] = useState<string | null>(null);
  const handleHeroPaint = useCallback(() => setHeroPaintedId(id ?? null), [id]);
  const heroPainted = heroPaintedId === id;
  const { toggle: toggleCompare, isPinned: isPinnedForCompare } = useCompareTray();
  const { ids: watchlistIds, toggle: toggleWatchlist } = useWatchlist();
  const watchlisted = !!listing && watchlistIds.includes(Number(listing.id));
  // Everything below the price waits for the detail data, then mounts one
  // section per frame (DeferredSection): the card → listing open used to
  // commit the whole below-the-fold as one 100–170 ms long task. The finance
  // planner (Radix slider measures on mount) and similar cars (Embla) mount
  // only near the viewport or once idle.
  const rest = listing !== null && dataReady;
  // The price/typical-price blocks exist twice (mobile flow, desktop sidebar)
  // and CSS hid one: render only the one this layout shows.
  const isDesktop = useMediaQuery('(min-width: 1024px)', true);
  const isMobileFlow = !isDesktop || typeof window === 'undefined' || typeof window.matchMedia !== 'function';

  // A 404'd id is a soft-404: the static shell served 200 + index,follow for
  // /listing/:id, so drop it from the index once "not found" is definitive.
  // Loading and loadError are not proof of anything, so they stay indexable.
  useNoindexRoute(!listing && !loading && !loadError);

  const handleWatchlistToggle = () => {
    if (!listing) return;
    const listingId = Number(listing.id);
    if (!Number.isFinite(listingId) || listingId <= 0) return;
    const { saved: nowSaved, blocked, error } = toggleWatchlist(listingId);
    if (blocked) {
      toast.error(t("listing.watchlistFull", "Watchlist is full — remove one first"));
      return;
    }
    if (error) {
      toast.error(t("listing.watchlistStorageError", "Couldn't save on this device. Check browser storage permissions and try again."));
      return;
    }
    toast.success(nowSaved
      ? t("listing.watchlistAdded", "Saved to your watchlist")
      : t("listing.watchlistRemoved", "Removed from your watchlist"));
  };

  const handleBack = () => {
    // location.key is "default" on the first in-app entry (landed from a search engine, a shared
    // link or a new tab): going back there would leave Motormila, so send the user to the market.
    if (routerLocation.key !== 'default' && window.history.length > 1) navigate(-1);
    else navigate('/');
  };
  const buildShareText = () => {
    if (!listing) return document.title;
    const name = [listing.year, listing.make, listing.model].filter(Boolean).join(' ');
    const price = Number(listing.price_lkr || 0);
    const priceText = Number.isFinite(price) && price >= 100_000 ? ` — ${formatPrice(price)}` : '';
    return `${name}${priceText} on Motormila`;
  };

  const handleShare = async () => {
    const text = buildShareText();
    if (navigator.share) {
      try {
        await navigator.share({ title: text, text, url: window.location.href });
        return;
      } catch {
        // User dismissed the sheet or share failed — fall through to clipboard.
      }
    }
    try {
      if (navigator.clipboard?.writeText) { await navigator.clipboard.writeText(window.location.href); toast.success(t("listing.copied", "Link copied")); }
      else toast.error(t("listing.copyUnavailable", "Copy unavailable"));
    } catch { toast.error(t("listing.clipboardBlocked", "Clipboard blocked")); }
  };

  const handleWhatsAppShare = () => {
    const text = `${buildShareText()}\n${window.location.href}`;
    window.open(`https://wa.me/?text=${encodeURIComponent(text)}`, '_blank', 'noopener,noreferrer');
  };

  const handleComparePin = () => {
    if (!listing) return;
    const price = Number(listing.price_lkr || 0);
    const priced = Number.isFinite(price) && price >= 100_000 && price <= 500_000_000;
    const pinVerdict = resolveListingVerdict(listing, fmvDetail);
    const result = toggleCompare({
      id: Number(listing.id),
      make: listing.make,
      model: listing.model,
      year: listing.year,
      price_lkr: priced ? price : null,
      fmv_lkr: isVerdictOk(pinVerdict) ? pinVerdict.referenceLkr : null,
      mileage_km: Number(listing.mileage_km) || null,
      district: listing.district,
      deal_score: isVerdictOk(pinVerdict) ? Math.round(-pinVerdict.gapPct * 10) / 10 : null,
    });
    if (result.atCap) toast.error(t("listing.compareFull", "Compare tray is full (max 4) — remove one first"));
    else if (result.pinned) toast.success(t("listing.compareAdded", "Pinned to compare tray"));
  };

  useEffect(() => {
    if (!id) return;
    // Peer links navigate mid-scroll: open each listing at the top. Back/forward
    // keeps the restored position (ScrollRestoration).
    if (navTypeRef.current !== 'POP') window.scrollTo(0, 0);
    let cancelled = false;
    setLoadError(false);
    // The card's listing is what the visitor tapped: a bundle row for the same
    // numeric id from the other database is a different vehicle, so it must
    // never overwrite it. (Live 598938 = Toyota Taisor, snapshot 598938 =
    // Micro Panda: the id alone does not identify the ad.)
    const expected = peekListingSeed(id)?.listing ?? kept?.[0] ?? null;
    const showBundle = ([detail, sim, history, fmv]: ListingBundle) => {
      const shown = detail && expected && !isSameListingAd(expected, detail) ? expected : detail;
      setListing(shown); setSimilar(sim); setPriceHistory(history); setFmvDetail(fmv); setLoading(false); setDataReady(true);
      if (shown) document.title = `${shown.title} — Motormila`;
      return shown;
    };
    setSellerProfile(null); setSafetyResearch(null); setListingGeo(null); setRelatedListings(null);
    // Back/forward onto a listing this tab just showed: paint it as it was (no
    // skeleton), so the scroll restore finds the similar car the visitor tapped.
    const back = navTypeRef.current === 'POP' && keyRef.current !== 'default' ? peekRecentBundle(id) : null;
    if (back) showBundle(back);
    else {
      const handed = peekListingSeed(id);
      if (handed) { setListing(handed.listing); setLoading(false); } else setLoading(true);
      setDataReady(false); setPriceHistory(null); setFmvDetail(null);
      // seller-profile is retired (410): seller contact happens on the source site.
      takeListingBundle(id)
        .then((bundle) => {
          // Ignore a slow response for a listing the user already navigated away from.
          if (cancelled) return;
          const shown = showBundle(bundle);
          if (shown) trackEvent("listing_viewed", { listing_id: shown.id, make: shown.make, model: shown.model, source: shown.source });
        }).catch(() => {
          if (cancelled) return;
          setLoading(false);
          setLoadError(true);
        });
    }
    getListingSafetyResearch(id).then((r) => { if (!cancelled) setSafetyResearch(r); }).catch(() => setSafetyResearch(null));
    getListingGeo(id).then((g) => { if (!cancelled) setListingGeo(g); }).catch(() => setListingGeo(null));
    getListingHistoryReport(id)
      .then((report) => { if (!cancelled) setRelatedListings(Array.isArray(report?.related_listings) ? report.related_listings : []); })
      .catch(() => { if (!cancelled) setRelatedListings(null); });
    return () => { cancelled = true; };
  }, [id, reloadKey, kept]);

  // Enrich the generic route JSON-LD (set by RouteMeta) with real vehicle data
  // once the listing loads — same script element, so there is only ever one.
  useEffect(() => {
    if (!listing) return;
    const script = document.getElementById('motormila-jsonld');
    if (!script) return;

    const price = Number(listing.price_lkr || 0);
    const image = pickVehicleImageUrl(
      [listing.thumbnail_url, ...(Array.isArray(listing.images) ? listing.images : [])],
      [listing.url, listing.detail_url, listing.external_url],
    );

    script.textContent = JSON.stringify({
      '@context': 'https://schema.org',
      '@type': 'Vehicle',
      name: [listing.year, listing.make, listing.model].filter(Boolean).join(' ') || listing.title,
      brand: listing.make ? { '@type': 'Brand', name: listing.make } : undefined,
      model: listing.model || undefined,
      vehicleModelDate: listing.year ? String(listing.year) : undefined,
      mileageFromOdometer:
        Number.isFinite(Number(listing.mileage_km)) && Number(listing.mileage_km) > 0
          ? { '@type': 'QuantitativeValue', value: Number(listing.mileage_km), unitCode: 'KMT' }
          : undefined,
      fuelType: listing.fuel_type || undefined,
      vehicleTransmission: listing.transmission || undefined,
      bodyType: listing.body_type || undefined,
      image: image || undefined,
      url: `https://motormila.pages.dev/listing/${listing.id}`,
      areaServed: listing.district
        ? { '@type': 'AdministrativeArea', name: `${listing.district}, Sri Lanka` }
        : undefined,
      offers:
        Number.isFinite(price) && price >= 100_000
          ? {
              '@type': 'Offer',
              price,
              priceCurrency: 'LKR',
              availability: 'https://schema.org/InStock',
              areaServed: listing.district || 'Sri Lanka',
            }
          : undefined,
    });
  }, [listing]);

  // ── Loading / error / not found ────────────────────────────
  if (loading) return <ListingState kind="loading" />;
  if (loadError) return <ListingState kind="error" onRetry={() => setReloadKey((key) => key + 1)} onHome={() => navigate('/')} />;
  if (!listing) return <ListingState kind="notFound" onHome={() => navigate('/')} />;

  // ── Derived data ───────────────────────────────────────────
  const attribution = getSourceAttribution(listing);
  const listingUrl = attribution.href;
  const displayMake = canonicalizeMake(listing.make) || listing.make;
  const displayModel = canonicalizeModel(listing.model) || listing.model;
  const displayName = `${displayMake} ${displayModel}`;
  // Full gallery for the carousel (primary photo first).
  const galleryImages = getListingImageList(listing);
  const listingPrice = Number(listing.price_lkr || 0);
  // Same floor as the verdict (bike 50k, three-wheeler 100k, car 300k): a Rs 85,000 bike is a price, not "Unlisted".
  const hasPrice = Number.isFinite(listingPrice) && listingPrice >= Math.min(100_000, priceFloorLkr(listing.vehicle_category)) && listingPrice <= 500_000_000;
  // Map the listing's fuel label onto the import-tax model's fuel classes.
  const fuelRaw = String(listing.fuel_type || '').toLowerCase();
  const importFuelType: ImportFuelType =
    fuelRaw.includes('hybrid') || fuelRaw.includes('phev') ? 'hybrid'
    : fuelRaw.includes('electric') || fuelRaw === 'ev' ? 'electric'
    : fuelRaw.includes('diesel') ? 'diesel'
    : 'petrol';

  const lease = detectListingLeaseTakeover(listing);
  // THE price verdict for this listing: computed once from the FMV estimate
  // (+ its comps/confidence) and handed to every panel below — deal badge,
  // FMV card, deal ladder, Trust Check, price timeline, compare pin, sticky
  // bar — so no two of them can contradict each other (src/lib/priceVerdict.ts).
  const verdict = resolveListingVerdict(listing, fmvDetail);
  const fmvLkr = isVerdictOk(verdict) ? verdict.referenceLkr : null;
  // null deal_score = rating suppressed server-side (thin cohort / old vehicle / extreme price / free plan)
  const ratingAllowed = fullAccess && listing.deal_score !== null && listing.deal_score !== undefined;
  // No deal call until the FMV is in (a seeded first paint has only the card's data).
  const deal: ReturnType<typeof computeDealBadge> = !dataReady
    ? { kind: 'none', gapLkr: 0, gapPctBelow: 0 }
    : dealBadgeFromVerdict(verdict, { isLeaseTakeover: lease.isLeaseTakeover, ratingAllowed });
  const dealWhy: DealWhyData = {
    fmvLkr,
    askingLkr: hasPrice ? listingPrice : null,
    compsCount: fmvDetail ? fmvDetail.sample_size : null,
    confidence: fmvDetail?.confidence ?? null,
    method: fmvDetail?.method ?? null,
  };
  const fmvSummary = hasPrice && !lease.isLeaseTakeover ? fmvSummaryFromVerdict(listingPrice, verdict, t) : null;
  const fmvKind: PricePanelProps['fmvKind'] = fmvSummary?.verify_first ? 'verify' : fmvSummary?.band === 'below' ? 'below' : fmvSummary?.band === 'above' ? 'above' : 'fair';
  const monthly = hasPrice
    ? estimateListingMonthly({
        priceLkr: listingPrice,
        condition: listing.condition,
        fuelType: listing.fuel_type,
        year: listing.year,
        isLeaseTakeover: lease.isLeaseTakeover,
      })
    : null;

  const visibleSimilar = fullAccess ? similar : similar.slice(0, FREE_SIMILAR_LIMIT);
  const sellerName = sellerProfile?.seller_name || listing.seller_name || null;
  const sellerType = sellerProfile?.seller_type || (listing.is_dealer ? 'dealer' : 'unknown');
  const sellerHeadline = sellerType === 'dealer' ? t("listing.dealer", "Dealer") : sellerType === 'private' ? t("listing.privateSeller", "Private Seller") : t("listing.sourceSeller", "Source Seller");
  const trackedDays = (() => { const ts = parseFlexibleTime(listing.first_seen_at); return ts !== null ? Math.max(1, Math.round((Date.now() - ts) / 86_400_000)) : null; })();
  const listedDateTime = formatListedDateTime(listing.first_seen_at);
  const peerAges = visibleSimilar.map((s) => { const ts = parseFlexibleTime(s.first_seen_at); return ts !== null ? Math.max(1, Math.round((Date.now() - ts) / 86_400_000)) : null; }).filter((v): v is number => v !== null);
  const avgPeerDays = peerAges.length ? Math.round(peerAges.reduce((a, b) => a + b, 0) / peerAges.length) : null;

  // Cross-source matches from the history service (confirmed/likely only).
  const otherSources = new Set(
    (relatedListings ?? [])
      .filter((r) => !r.confidence || r.confidence === 'confirmed' || r.confidence === 'likely')
      .map((r) => String(r.source || '').toLowerCase())
      .filter((s) => s && s !== String(listing.source || '').toLowerCase()),
  );
  const seenOnSites = otherSources.size > 0 ? otherSources.size + 1 : null;

  const engineCc = plausibleEngineCc(listing.engine_cc, listing.year);
  const keySpecs = [
    { label: t("common.year", "Year"), value: listing.year ? String(listing.year) : null, icon: Calendar },
    { label: t("common.mileage", "Mileage"), value: Number.isFinite(Number(listing.mileage_km)) && Number(listing.mileage_km) > 0 ? `${Number(listing.mileage_km).toLocaleString()} km` : null, icon: Gauge },
    { label: t("common.fuel", "Fuel"), value: vehicleTokenLabel("fuel", listing.fuel_type, t), icon: Fuel },
    { label: t("common.transmission", "Transmission"), value: vehicleTokenLabel("transmission", listing.transmission, t), icon: Settings2 },
    { label: t("listing.engine", "Engine"), value: engineCc ? `${Math.round(engineCc).toLocaleString()} cc` : null, icon: Zap },
    { label: t("common.condition", "Condition"), value: vehicleTokenLabel("condition", listing.condition, t), icon: Sparkles },
    { label: t("common.body", "Body"), value: vehicleTokenLabel("body", listing.body_type, t), icon: CarIcon },
  ].filter((s): s is { label: string; value: string; icon: typeof Calendar } => Boolean(s.value));
  // Specs shows only what we know: the car's own fields, then where it is and
  // when we first saw it.
  const specRows: SpecRow[] = [
    ...keySpecs,
    ...(listing.district ? [{ label: t("common.district", "District"), value: listing.district, icon: MapPin }] : []),
    ...(listedDateTime ? [{ label: t("listing.tab.listedRow", "First seen"), value: listedDateTime, icon: Clock }] : []),
  ];
  const sections = [
    { id: 'price-check', label: t("listing.tab.price", "Price check") },
    { id: 'specs', label: t("listing.tab.specs", "Specs") },
    { id: 'history', label: t("listing.tab.history", "History") },
    { id: 'area', label: t("listing.tab.area", "Area") },
    { id: 'similar', label: t("listing.tab.similar", "Similar") },
  ];

  const silhouette = silhouetteFor(listing);
  const heroPlaceholder = seed?.heroSrc && String(seed.listing.id) === String(listing.id) ? seed.heroSrc : null;
  const priceCut = priceHistory && priceHistory.cut_count > 0 ? priceHistory : null;

  // ── Blocks (some render in both the mobile flow and the desktop sidebar) ──
  const priceProps = {
    listing, hasPrice, listingPrice, fmvSummary, fmvKind, dataReady, verdict, lease, deal, dealWhy,
    monthly, priceCut, seenOnSites, engineCc, listingUrl, sourceName: attribution.sourceName,
  };

  // Pro upsell sits *below* the FMV card, never between price and valuation.
  // Only when this listing actually has a rating to unlock: "Deal scores are a
  // Pro signal" under a withheld verdict promises a score that doesn't exist.
  const renderProUpsell = () =>
    !fullAccess && !lease.isLeaseTakeover && dataReady && isVerdictOk(verdict) ? (
      <UpgradePrompt title={freePlanText(t, "scoresTitle")} body={freePlanText(t, "scoresBody")} variant="strip" />
    ) : null;

  const actionBtn = cn(
    "tap-44 flex h-9 w-9 items-center justify-center rounded-full text-muted-foreground",
    "transition-colors duration-short ease-standard hover:bg-white/10 hover:text-foreground",
    "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring [&_svg]:size-4",
  );

  // ── Render ─────────────────────────────────────────────────
  return (
    <motion.div
      initial={enterAtRest ? false : "hidden"}
      animate="show"
      variants={revealContainer}
      className="lp-page relative min-h-screen overflow-x-clip bg-background pb-44 lg:pb-0"
    >
      {/* Stage — "Showroom": the title and the filmstrip gallery sit on a band
          that follows the theme (ink at night, plaster in daylight). The stage's
          own theme class scopes every token inside it, so buttons, chips and
          muted copy flip with the band instead of the page. */}
      <motion.section
        variants={revealItem}
        className="lp-stage relative z-10 -mt-[var(--nav-offset)] pt-[var(--nav-offset)] text-foreground"
      >
        <div className="mx-auto flex max-w-[1360px] flex-col px-5 pt-3 sm:px-6 md:pt-4">
          <div className="flex items-center justify-between gap-3">
            <Button type="button" variant="ghost" size="sm" onClick={handleBack} className="group -ml-2 text-muted-foreground">
              <ArrowLeft aria-hidden className="transition-transform duration-short group-hover:-translate-x-0.5" /> {t("common.back", "Back")}
            </Button>
            <div className="lp-stage-rail flex items-center gap-0.5 rounded-full p-1">
              <button
                type="button"
                onClick={handleComparePin}
                aria-pressed={isPinnedForCompare(Number(listing.id))}
                aria-label={isPinnedForCompare(Number(listing.id)) ? t("listing.pinned", "Pinned ✓") : t("listing.addToCompare", "Add to compare")}
                title={t("listing.addToCompare", "Add to compare")}
                className={actionBtn}
              >
                <Scale aria-hidden className="h-4 w-4" />
              </button>
              <button type="button" onClick={handleWhatsAppShare} className={actionBtn} aria-label={t("listing.shareWhatsApp", "Share on WhatsApp")} title={t("listing.shareWhatsApp", "Share on WhatsApp")}>
                <MessageCircle aria-hidden className="h-4 w-4" />
              </button>
              <button type="button" onClick={handleShare} className={actionBtn} aria-label={t("listing.share", "Share")} title={t("listing.share", "Share")}>
                <Share2 aria-hidden className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={handleWatchlistToggle}
                aria-pressed={watchlisted}
                aria-label={watchlisted ? t("listing.saved", "Saved ✓") : t("listing.save", "Save")}
                title={watchlisted ? t("listing.saved", "Saved ✓") : t("listing.save", "Save")}
                className={`${actionBtn} ${watchlisted ? "!border-deal-high/30 !bg-deal-high/10 !text-deal-high-text dark:!text-deal-high-text" : ""}`}
              >
                <SaveHeartIcon saved={watchlisted} className="h-4 w-4" />
              </button>
            </div>
          </div>

          {/* Title — one editorial block above the photos at every width. */}
          <div className="max-w-4xl pb-6 pt-5 md:pb-8 md:pt-7">
            <p className="lp-eyebrow mb-4">
              {t("listing.listedOnSource", "Listed on {source}", { source: attribution.sourceName })}
              {attribution.checkedAgo ? ` · ${t("listing.lastChecked", "last checked {ago}", { ago: attribution.checkedAgo })}` : ''}
            </p>
            <SnapshotModeNotice className="mb-4 max-w-2xl" />
          {listing.is_active === false && (
            <div className="mb-4 flex max-w-2xl items-start gap-2.5 rounded-card border border-deal-caution/25 bg-deal-caution/10 p-3.5">
              <AlertTriangle aria-hidden className="mt-0.5 h-4 w-4 shrink-0 text-deal-caution-text" />
              <div>
                <p className="text-caption font-bold text-deal-caution-text">{t("listing.possiblySold", "Possibly sold or delisted")}</p>
                <p className="mt-0.5 text-caption font-medium leading-relaxed text-muted-foreground">
                  {parseFlexibleTime(listing.last_seen_at) !== null
                    ? t("listing.notSeenSince", "This ad has not been seen at {source} since {date}.", {
                        source: listing.source,
                        date: new Date(parseFlexibleTime(listing.last_seen_at)!).toLocaleDateString(localeTag, { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'Asia/Colombo' }),
                      })
                    : t("listing.notSeenRecently", "This ad has not been seen at {source} recently.", { source: listing.source })}{' '}
                  {t("listing.historicalPricing", "Pricing below is kept for market reference and may be historical.")}
                </p>
              </div>
            </div>
          )}

            <h1 className="lp-title text-foreground">
              {displayName}{listing.year ? <span className="text-muted-foreground"> · {listing.year}</span> : null}
            </h1>
            {listing.title && ![displayName, `${displayName} ${listing.year ?? ""}`.trim()].includes(listing.title.trim()) && (
              <p className="mt-4 max-w-2xl text-body font-medium leading-relaxed text-muted-foreground">{listing.title}</p>
            )}
          </div>

        </div>
      </motion.section>

      {/* Content */}
      <div className="relative z-10 mx-auto max-w-[1360px] px-5 pb-8 sm:px-6 lg:pb-16">
        <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_400px] lg:items-start lg:gap-10">

          {/* ── MAIN ──────────────────────────────────────────── */}
          {/* flex gap, not space-y: Tailwind's `space-y > :not([hidden]) ~ :not([hidden])`
              makes Chrome restyle the whole column on every child insert (~550
              elements, ~35 ms at 4× CPU per deferred section). */}
          <div className="flex min-w-0 flex-col gap-6">

            {/* 1. Photos — first in the main column, level with the price panel. */}
            <motion.div variants={revealItem}>
              <ListingGallery
                listing={listing}
                displayName={displayName}
                galleryImages={galleryImages}
                heroPlaceholder={heroPlaceholder}
                heroPainted={heroPainted}
                onHeroPaint={handleHeroPaint}
                silhouette={silhouette}
                sourceName={attribution.sourceName}
                listingUrl={listingUrl}
                trackedDays={trackedDays}
                listedDateTime={listedDateTime}
              />
            </motion.div>

            {/* 2. Price + badge (mobile flow; desktop shows it in the sidebar) */}
            {isMobileFlow && (
            <motion.div variants={revealItem} className="space-y-3 lg:hidden">
              <PricePanel placement="mobile" {...priceProps} />
              <BeforeYouPayStrip collapsible idSuffix="mobile" />
            </motion.div>
            )}

            {/* 3. Phones: the Pro upsell sits straight under the price panel. */}
            {rest && isMobileFlow && renderProUpsell() && (
              <DeferredSection minHeight={120}>
                <motion.div {...onScroll} className="lg:hidden">
                  {renderProUpsell()}
                </motion.div>
              </DeferredSection>
            )}

            {rest ? (
              <>
                {/* Report: sticky section tabs, then one block per question a buyer asks. */}
                <div className="pg-tabs-wrap">
                  <SectionTabs sections={sections} label={t("common.sections", "Sections")} />
                </div>

                <div className="lp-blocks">
                  {/* ── Price check ── */}
                  <ReportBlock id="price-check">
                    <ReportBlockHead
                      id="price-check"
                      title={t("listing.tab.price", "Price check")}
                      description={t("listing.block.price", "Is this a fair price? Here is where it sits against similar ads.")}
                    />
                    <DeferredSection minHeight={420}>
                      <motion.div {...onScroll} className="cv-section">
                        <PriceCheck
                          askingLkr={hasPrice ? listingPrice : null}
                          listing={listing}
                          verdict={verdict}
                          summary={fmvSummary}
                          fmv={fmvDetail}
                          comps={similar}
                          rowComps={visibleSimilar}
                          isLeaseTakeover={lease.isLeaseTakeover}
                        />
                      </motion.div>
                    </DeferredSection>
                    {hasPrice && (
                      <DeferredSection lazy minHeight={lease.isLeaseTakeover ? 140 : 520}>
                        <motion.div {...onScroll} className="mt-6">
                          <OwnershipPlanning
                            listing={listing}
                            priceLkr={listingPrice}
                            isLeaseTakeover={lease.isLeaseTakeover}
                            importFuelType={importFuelType}
                            engineCc={engineCc}
                          />
                        </motion.div>
                      </DeferredSection>
                    )}
                  </ReportBlock>

                  {/* ── Specs ── */}
                  <ReportBlock id="specs">
                    <ReportBlockHead
                      id="specs"
                      title={t("listing.tab.specs", "Specs")}
                      description={t("listing.block.specs", "What we know about this car, as the seller listed it.")}
                    />
                    <DeferredSection minHeight={420}>
                      <motion.div {...onScroll} className="cv-section">
                        <ListingSpecs
                          rows={specRows}
                          listing={listing}
                          description={listing.description}
                          sellerHeadline={sellerHeadline}
                          sellerName={sellerName}
                          sourceName={attribution.sourceName}
                        >
                          {listing.make && (
                            <div className="grid gap-5 md:grid-cols-2">
                              <SafetyResearchCard research={safetyResearch} vin={listingVin(listing)} />
                              <NhtsaModelsCard make={listing.make} model={listing.model ?? undefined} compact vin={listingVin(listing)} />
                            </div>
                          )}
                        </ListingSpecs>
                      </motion.div>
                    </DeferredSection>
                  </ReportBlock>

                  {/* ── History ── */}
                  <ReportBlock id="history">
                    <ReportBlockHead
                      id="history"
                      title={t("listing.tab.history", "History")}
                      description={t("listing.block.history", "How the price has moved, and whether the ad checks out.")}
                    />
                    <DeferredSection minHeight={420}>
                      <div className="space-y-6">
                        {priceHistory && priceHistory.points.length > 0 ? (
                          <motion.div {...onScroll}>
                            <Suspense fallback={<div className="h-56 rounded-card border border-border bg-surface-1 skeleton-shimmer" />}>
                              <ListingPriceTimeline
                                history={priceHistory}
                                marketMedianLkr={fmvLkr}
                                listingTitle={displayName}
                              />
                            </Suspense>
                          </motion.div>
                        ) : (
                          <p className="text-footnote leading-relaxed text-muted-foreground">
                            {t("listing.history.none", "No price changes recorded yet. We check this ad every day and will show any change here.")}
                          </p>
                        )}
                        <motion.div {...onScroll} className="cv-section">
                          <TrustCheckPanel
                            listing={listing}
                            verdict={dataReady ? verdict : null}
                            pricePoints={priceHistory?.points ?? null}
                            related={relatedListings}
                          />
                        </motion.div>
                        {listing.id != null && <ListingHistoryReport listingId={listing.id} />}
                      </div>
                    </DeferredSection>
                  </ReportBlock>

                  {/* ── Area ── */}
                  <ReportBlock id="area">
                    <ReportBlockHead
                      id="area"
                      title={t("listing.tab.area", "Area")}
                      description={t("listing.block.area", "How this model is priced where the car is.")}
                    />
                    <DeferredSection lazy minHeight={360}>
                      <motion.div {...onScroll} className="cv-section">
                        <ListingAreaPanel make={displayMake} model={displayModel} district={listing.district || null}>
                          <ListingGeoCard geo={listingGeo} />
                        </ListingAreaPanel>
                      </motion.div>
                    </DeferredSection>
                  </ReportBlock>

                  {/* ── Similar ── */}
                  <ReportBlock id="similar">
                    <ReportBlockHead
                      id="similar"
                      title={t("listing.tab.similar", "Similar")}
                      description={t("listing.block.similar", "Other cars you could call about instead.")}
                    />
                    <DeferredSection lazy minHeight={300}>
                      <motion.div {...onScroll} className="cv-section">
                        {visibleSimilar.length > 0 ? (
                          <ListingRail listings={visibleSimilar} label={t("listing.similarTitle", "Similar vehicles")} />
                        ) : (
                          <p className="text-footnote leading-relaxed text-muted-foreground">{t("listing.noPeers", "No active peers tracked.")}</p>
                        )}
                        {trackedDays && (
                          <p className="mt-4 text-caption leading-relaxed text-muted-foreground">
                            {trackedDays === 1
                              ? t("listing.insightLineOne", "Tracked for 1 day.")
                              : t("listing.insightLine", "Tracked for {days} days.", { days: trackedDays })}
                            {avgPeerDays ? ` ${t("listing.insightPeers", "Similar ads average {days} days.", { days: avgPeerDays })}` : ''}
                          </p>
                        )}
                      </motion.div>
                    </DeferredSection>
                  </ReportBlock>
                </div>

                <DeferredSection minHeight={150}>
                  <motion.div {...onScroll} className="cv-section">
                    <ListingLeadActions
                      listingId={listing.id ?? undefined}
                      vehicle={[listing.year, displayMake, displayModel].filter(Boolean).join(' ')}
                      priceLkr={hasPrice ? listingPrice : undefined}
                      district={listing.district ?? undefined}
                    />
                  </motion.div>
                </DeferredSection>
              </>
            ) : (
              <div aria-hidden className="min-h-[1200px]" />
            )}
          </div>

          {/* ── SIDEBAR (desktop) ─────────────────────────────── */}
          {isDesktop && (
          <aside className="hidden flex-col gap-6 lg:sticky lg:top-20 lg:flex">
            <motion.div variants={revealItem}><PricePanel placement="desktop" {...priceProps} /></motion.div>
            {rest && renderProUpsell() && <DeferredSection first><motion.div variants={revealItem}>{renderProUpsell()}</motion.div></DeferredSection>}
            <BeforeYouPayStrip idSuffix="desktop" />
            {importFuelType === 'electric' && (
              <Link
                to="/ev-hub"
                className={cn(buttonVariants({ variant: "secondary", size: "md" }), "w-full no-underline")}
              >
                <PlugZap aria-hidden className="h-3.5 w-3.5" /> {t("listing.chargersNearby", "Charging stations")}
              </Link>
            )}
          </aside>
          )}
        </div>
      </div>

      <ListingStickyBar
        priceLkr={hasPrice ? listingPrice : null}
        badge={deal}
        href={listingUrl}
        sourceName={attribution.sourceName}
        listingId={listing.id}
        source={listing.source}
      />
    </motion.div>
  );
}
