import { lazy, Suspense, useCallback, useEffect, useId, useMemo, useRef, useState } from "react";
import { m, motion } from "motion/react";
import useEmblaCarousel from "embla-carousel-react";
import { Camera, ChevronLeft, ChevronRight, Expand } from "lucide-react";
import { VehicleThumbnail } from "@/components/VehicleThumbnail";
import { PhotoRail } from "@/components/listing/PhotoRail";
import { useMediaQuery } from "@/hooks/useMediaQuery";
import { getGalleryImageProxyUrl } from "@/lib/galleryProxy";
import { useAppPreferences } from "@/lib/appPreferences";
import { formatSourceName } from "@/lib/sourceAttribution";
import { spring, useReducedMotionOrLowData } from "@/lib/motion";
import { viewTransitionInFlight } from "@/lib/viewTransition";
import type { Silhouette } from "@/lib/vehicleSilhouette";

// MorphSlider loads ogl + gsap; defer so cards/home routes never pull WebGL into shared bundles.
const MorphSlider = lazy(() => import("@/components/MorphSlider"));

// Lightbox JS + CSS load only when someone taps a photo (low-end Android first).
const ListingLightbox = lazy(() => import("@/components/listing/ListingLightbox"));

interface ListingImageCarouselProps {
  images: string[];
  alt: string;
  listingId?: number;
  /** "card" keeps tap-to-open intact (arrows/dots only); "detail" adds swipe, keyboard, thumbs, lightbox. */
  variant?: "card" | "detail";
  className?: string;
  /** Extra classes applied to every slide image (e.g. the card hover-zoom). */
  imageClassName?: string;
  /** First-screen images should load eagerly to protect LCP. */
  priority?: boolean;
  /** Source marketplace, shown on the branded placeholder and as photo credit. */
  source?: string | null;
  /** No-photo plate: a vehicle-type silhouette instead of the branded SVG. */
  silhouette?: Silhouette;
  /** Detail filmstrip: per-slide sizing (replaces the full-width basis). */
  slideClassName?: string;
  /** Detail filmstrip: classes on the slide track. */
  trackClassName?: string;
  /** Classes for the photo viewport (default full height of the region). */
  frameClassName?: string;
  /** Report the active detail photo's proportions to its surrounding frame. */
  onPhotoAspectRatio?: (ratio: number | null) => void;
  /**
   * Detail hero: called once the entry photo has decoded (or fallen back), so
   * the page can drop its loading plate. The melt slider paints no <img> at
   * all, which is why this is reported from here rather than read off the DOM.
   */
  onHeroPaint?: () => void;
  /**
   * Detail hero: GPU melt morph between photos (React Bits MorphSlider,
   * ogl + gsap) instead of the Embla filmstrip. Cards, single-photo
   * listings and the lightbox/thumbs/counter chrome are unaffected. If any
   * photo fails to load as a WebGL texture (source CDNs send no CORS
   * headers) the gallery falls back to the Embla filmstrip.
   */
  morph?: boolean;
}

/** Listing grid: 1 column < 768px, 2 columns to 1279px, then 3 columns in a ≤1560px frame. */
const CARD_SIZES = "(max-width: 767px) 100vw, (max-width: 1279px) 50vw, 520px";

/**
 * Photo each card was left on, per listing (this tab). A card that remounts —
 * Back from the listing — shows the same photo, so the hero flies back into
 * the picture the visitor tapped and nothing swaps under them.
 */
const CARD_SLIDES = new Map<number, number>();

function stop(e: React.SyntheticEvent) {
  e.stopPropagation();
  e.preventDefault();
}

/**
 * Multi-photo carousel for listings (Embla). Single-photo listings render a
 * plain image with no carousel JS work. Photos are hotlinked from the source
 * marketplace with credit; nothing is re-hosted.
 */
export function ListingImageCarousel({
  images,
  alt,
  listingId,
  variant = "card",
  className,
  imageClassName,
  priority = false,
  source,
  silhouette,
  slideClassName,
  trackClassName,
  frameClassName,
  onPhotoAspectRatio,
  onHeroPaint,
  morph = false,
}: ListingImageCarouselProps) {
  const { t } = useAppPreferences();
  const count = images.length;
  const multi = count > 1;
  const isDetail = variant === "detail";
  // Wide enough for the vertical rail beside the hero: the rail replaces the
  // horizontal filmstrip thumbs there (page CSS reserves its column).
  const mdUp = useMediaQuery("(min-width: 768px)");
  const railShown = isDetail && multi && mdUp;
  const calm = useReducedMotionOrLowData();
  const reduced = calm;
  const ringId = useId();
  // Detail hero: Embla starts after the card → listing View Transition. Its
  // init measure (which runs on construction, even inactive) forced a style + layout of the whole incoming page inside the
  // route commit (~40 ms at 4× CPU); slide 0 renders statically until then.
  // Cards: Embla starts on first intent (pointer over / focus / arrow or dot
  // tap). Building one engine per card on mount measured every slide of
  // every card (~200 ms of forced layout at 4× CPU on the home grid); until
  // then slide 0 renders statically and arrows/dots queue their target.
  const [initialSlide] = useState(() => {
    const saved = CARD_SLIDES.get(listingId) ?? 0;
    return saved > 0 && saved < count ? saved : 0;
  });
  const [carouselLive, setCarouselLive] = useState(false);
  const [pendingSlide, setPendingSlide] = useState<number | null>(null);
  const wake = useCallback(() => {
    if (multi && !isDetail) setCarouselLive(true);
  }, [multi, isDetail]);
  useEffect(() => {
    if (carouselLive || !multi || !isDetail) return;
    let raf = 0;
    let timer = 0;
    const go = () => {
      if (viewTransitionInFlight()) timer = window.setTimeout(go, 50);
      else raf = window.requestAnimationFrame(() => setCarouselLive(true));
    };
    timer = window.setTimeout(go, 0);
    return () => {
      window.clearTimeout(timer);
      window.cancelAnimationFrame(raf);
    };
  }, [carouselLive, multi, isDetail]);
  const [emblaRef, emblaApi] = useEmblaCarousel({
    active: multi,
    // Detail: no loop so the first/last photo rubber-bands against the edge
    // (Embla's built-in edge resistance); cards keep looping arrows.
    loop: multi && !isDetail,
    // Cards: arrows/dots only so a tap still opens the listing.
    watchDrag: isDetail && multi,
    // Momentum: a flick carries to the next snap on Embla's scroll physics.
    dragThreshold: 6,
    skipSnaps: false,
    duration: reduced ? 1 : isDetail ? 26 : 22,
    startIndex: initialSlide,
  });
  const [lightboxOrigin, setLightboxOrigin] = useState<{ x: number; y: number } | null>(null);
  const [index, setIndex] = useState(initialSlide);
  // Morph mode (detail hero only): the melt slider owns the frame; the
  // Embla track, its arrows and its keyboard handling stay out of the way.
  // drift is 0 so a photo sits unaltered at rest — the melt only warps
  // mid-transition (source-fidelity rule).
  const [morphFailed, setMorphFailed] = useState(false);
  // The melt slider draws nothing until its first texture is up; the real
  // photo stands in over the canvas until then, so the frame is never empty.
  const [morphReady, setMorphReady] = useState(false);
  const morphMode = isDetail && multi && morph && !morphFailed;
  const [morphJump, setMorphJump] = useState(initialSlide);
  const morphItems = useMemo(
    () =>
      images.map((src, i) => ({
        // WebGL textures need CORS the marketplaces don't send: route the
        // photo through the same-origin /img proxy. Any proxy refusal fails
        // the texture and the gallery falls back to the filmstrip.
        image: getGalleryImageProxyUrl(src) ?? src,
        caption: t("listingImage.photoLabel", "Photo {current} of {total}", {
          current: String(i + 1),
          total: String(count),
        }),
      })),
    [images, count, t],
  );
  const morphGoTo = useCallback(
    (i: number) => {
      const next = ((i % count) + count) % count;
      setMorphJump(next);
      setIndex(next);
    },
    [count],
  );
  const regionRef = useRef<HTMLDivElement>(null);
  const reportPhotoAspect = useCallback(() => {
    if (!onPhotoAspectRatio || morphMode) return;
    const img = regionRef.current?.querySelector<HTMLImageElement>(`[data-photo-index="${index}"] .cine-gallery__img`);
    if (img?.complete && img.naturalWidth && img.naturalHeight && img.dataset.placeholder !== "true") {
      onPhotoAspectRatio(img.naturalWidth / img.naturalHeight);
    } else if (!img || img.dataset.placeholder === "true") {
      onPhotoAspectRatio(null);
    }
    // Still loading: keep the ratio we have (the card's, handed over with the
    // tap). Clearing it here dropped the frame to the fixed-height fallback
    // until the photo landed, so the hero box jumped ~30px right after the
    // card → listing morph had flown into it. onLoadCapture reports again.
  }, [index, onPhotoAspectRatio, morphMode]);
  useEffect(() => { reportPhotoAspect(); }, [reportPhotoAspect, images]);
  // Report the entry photo's decode exactly once: the page keeps a plate inside
  // the frame until then, so the stage never shows a bare rectangle.
  const heroPaintedRef = useRef(false);
  const reportHeroPaint = useCallback(() => {
    if (heroPaintedRef.current) return;
    heroPaintedRef.current = true;
    onHeroPaint?.();
  }, [onHeroPaint]);
  // The filmstrip carries real <img>s: their load event says the hero landed.
  const onRegionLoad = useCallback(
    (e: React.SyntheticEvent<HTMLDivElement>) => {
      reportPhotoAspect();
      if ((e.target as HTMLImageElement).dataset?.listingHero !== undefined) reportHeroPaint();
    },
    [reportPhotoAspect, reportHeroPaint],
  );
  // Morph mode has no hero <img>, so decode the entry photo once here (the
  // proxy copy is what the melt canvas textures, and it reads the same bytes).
  const heroSrc = images[initialSlide];
  useEffect(() => {
    if (!isDetail || !morphMode || !onHeroPaint || heroPaintedRef.current || !heroSrc) return;
    const probe = new Image();
    // Only a decode counts: a refused proxy copy fails the texture and the
    // gallery falls back to the filmstrip, whose own <img> reports instead.
    probe.onload = reportHeroPaint;
    probe.src = getGalleryImageProxyUrl(heroSrc) ?? heroSrc;
    return () => {
      probe.onload = null;
    };
  }, [isDetail, morphMode, onHeroPaint, heroSrc, reportHeroPaint]);
  // A cached hero finishes before React attaches its load listener.
  useEffect(() => {
    if (!isDetail || !onHeroPaint) return;
    const img = regionRef.current?.querySelector<HTMLImageElement>("img[data-listing-hero]");
    if (img?.complete) reportHeroPaint();
  }, [index, isDetail, onHeroPaint, reportHeroPaint]);
  // Morph mode has no <img> in the DOM for reportPhotoAspect to measure, so
  // report the active photo's proportions from a plain preload instead
  // (reading naturalWidth/Height needs no CORS — the pixels never touch a canvas).
  useEffect(() => {
    if (!morphMode || !onPhotoAspectRatio) return;
    let cancelled = false;
    const img = new Image();
    img.onload = () => {
      if (!cancelled && img.naturalWidth && img.naturalHeight) {
        onPhotoAspectRatio(img.naturalWidth / img.naturalHeight);
      }
    };
    img.src = images[index] ?? "";
    return () => {
      cancelled = true;
    };
  }, [morphMode, index, images, onPhotoAspectRatio]);
  const [lightboxOpen, setLightboxOpen] = useState(false);
  const [lightboxIndex, setLightboxIndex] = useState(initialSlide);
  const [lightboxRequested, setLightboxRequested] = useState(false);
  const sourceName = formatSourceName(source);
  // Only mount the photos someone can see or is about to: the current slide,
  // plus its neighbours once the carousel is touched/hovered (cards) or right
  // away (detail). Every card used to download all of its slides up front —
  // ~50 full-size photos (≈8 MB) on the home grid.
  const [mounted, setMounted] = useState<ReadonlySet<number>>(() => new Set(isDetail && multi ? [initialSlide, (initialSlide + 1) % count, (initialSlide - 1 + count) % count] : [initialSlide]));
  const prime = useCallback(
    (center: number, from?: number) => {
      if (!multi) return;
      setMounted((cur) => {
        const want = [center, (center + 1) % count, (center - 1 + count) % count];
        // An animated thumbnail jump passes through every intervening slide.
        if (isDetail && from !== undefined) {
          for (let i = Math.min(from, center); i <= Math.max(from, center); i++) want.push(i);
        }
        if (want.every((i) => cur.has(i))) return cur;
        const next = new Set(cur);
        want.forEach((i) => next.add(i));
        return next;
      });
    },
    [multi, count, isDetail],
  );
  useEffect(() => {
    if (index !== 0) prime(index);
  }, [index, prime]);

  useEffect(() => {
    if (!emblaApi) return;
    const onSelect = () => {
      const i = emblaApi.selectedScrollSnap();
      setIndex(i);
      if (!isDetail && listingId != null) {
        if (i > 0) CARD_SLIDES.set(listingId, i);
        else CARD_SLIDES.delete(listingId);
      }
    };
    onSelect();
    emblaApi.on("select", onSelect);
    emblaApi.on("reInit", onSelect);
    return () => {
      emblaApi.off("select", onSelect);
      emblaApi.off("reInit", onSelect);
    };
  }, [emblaApi, isDetail, listingId]);

  const goTo = useCallback(
    (i: number) => {
      prime(i, emblaApi?.selectedScrollSnap() ?? index);
      if (emblaApi) emblaApi.scrollTo(i, reduced);
      else {
        setPendingSlide(i);
        wake();
      }
    },
    [emblaApi, reduced, wake, prime, index],
  );
  const prev = useCallback(() => {
    if (emblaApi) emblaApi.scrollPrev(reduced);
    else {
      setPendingSlide((pending) => isDetail ? Math.max(0, (pending ?? index) - 1) : ((pending ?? index) - 1 + count) % count);
      wake();
    }
  }, [emblaApi, reduced, isDetail, wake, index, count]);
  const next = useCallback(() => {
    if (emblaApi) emblaApi.scrollNext(reduced);
    else {
      setPendingSlide((pending) => isDetail ? Math.min(count - 1, (pending ?? index) + 1) : ((pending ?? index) + 1) % count);
      wake();
    }
  }, [emblaApi, reduced, isDetail, wake, index, count]);
  // An arrow/dot tapped before the engine existed plays once it is up.
  useEffect(() => {
    if (!emblaApi || pendingSlide === null) return;
    prime(pendingSlide, emblaApi.selectedScrollSnap());
    emblaApi.scrollTo(pendingSlide, reduced);
    setPendingSlide(null);
  }, [emblaApi, pendingSlide, reduced, prime]);

  // Reset when the listing changes.
  const imagesKey = images.join("|");
  const lastImagesKey = useRef(imagesKey);
  useEffect(() => {
    // Only a new photo set resets. The engine coming up (lazy init) must not
    // snap back over a queued arrow/dot tap.
    if (lastImagesKey.current === imagesKey) return;
    lastImagesKey.current = imagesKey;
    setIndex(0);
    setPendingSlide(null);
    setLightboxOpen(false);
    setLightboxIndex(0);
    setMorphJump(0);
    setMorphFailed(false);
    heroPaintedRef.current = false;
    setMounted(new Set(isDetail && multi ? [0, 1, count - 1] : [0]));
    emblaApi?.reInit();
    emblaApi?.scrollTo(0, true);
    // eslint-disable-next-line react-hooks/exhaustive-deps -- reset only on a new photo set
  }, [imagesKey, emblaApi]);

  useEffect(() => {
    const region = regionRef.current;
    if (!region || !isDetail || !multi || lightboxOpen || morphMode) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.defaultPrevented || e.altKey || e.ctrlKey || e.metaKey || e.shiftKey) return;
      const target = e.target as HTMLElement;
      if (target.closest('input, textarea, select, [contenteditable="true"], [role="slider"]')) return;
      if (e.key === "ArrowLeft" || e.key === "ArrowRight") {
        e.preventDefault();
        if (e.key === "ArrowLeft") prev();
        else next();
      }
    };
    region.addEventListener("keydown", onKey);
    return () => region.removeEventListener("keydown", onKey);
  }, [isDetail, multi, lightboxOpen, morphMode, prev, next]);

  const openLightbox = (from?: Element | null, photoIndex = index) => {
    setLightboxIndex(photoIndex);
    const r = from?.getBoundingClientRect();
    setLightboxOrigin(r && r.width > 0 ? { x: r.left + r.width / 2, y: r.top + r.height / 2 } : null);
    setLightboxRequested(true);
    setLightboxOpen(true);
  };

  if (count === 0) {
    // No usable photo: the vehicle-type silhouette plate (or the branded SVG).
    const plate = (
      <VehicleThumbnail
        src={null}
        alt={alt}
        source={source}
        priority={priority}
        silhouette={silhouette}
        className={`h-full w-full object-cover${imageClassName ? ` ${imageClassName}` : ""}`}
      />
    );
    if (!slideClassName) return plate;
    return (
      <div className={className}>
        <div className={`flex w-full justify-center ${frameClassName ?? "h-full"} ${trackClassName ?? ""}`} data-single="">
          <div className={slideClassName}>{plate}</div>
        </div>
      </div>
    );
  }

  const label = (i: number) =>
    t("listingImage.photoLabel", "Photo {current} of {total}", {
      current: String(i + 1),
      total: String(count),
    });

  const arrowClass =
    "vt-overlay tap-44 pointer-events-auto absolute top-1/2 z-30 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-full border border-border bg-black/55 text-white opacity-0 transition-opacity hover:bg-black/80 focus-visible:opacity-100 group-hover:opacity-100 max-sm:opacity-100";

  return (
    <div
      ref={regionRef}
      role="region"
      aria-roledescription="carousel"
      aria-label={alt ? `${t("listingImage.carousel", "Listing photos")} — ${alt}` : t("listingImage.carousel", "Listing photos")}
      className={className}
      onLoadCapture={onRegionLoad}
      onPointerEnter={multi ? () => { prime(index); wake(); } : undefined}
      onFocus={multi ? () => { prime(index); wake(); } : undefined}
    >
      <div data-gallery-viewport className={`relative w-full overflow-hidden ${frameClassName ?? "h-full"}`}>
        {/* Morph mode: the melt slider owns the frame (gated on carouselLive
            so it never paints over the card → listing View Transition — the
            card's photo placeholder shows through until then). Otherwise the
            Embla filmstrip, as before. */}
        {morphMode && carouselLive ? (
          <Suspense fallback={null}>
            <MorphSlider
              key={imagesKey}
              items={morphItems}
              startIndex={morphJump}
              transition="melt"
              intensity={0.55}
              aberration={0.35}
              drift={0}
              radius={0}
              autoplay={false}
              showCaptions={false}
              showIndicators={false}
              labels={{
                region: t("listingImage.carousel", "Listing photos"),
                prev: t("listingImage.prev", "Previous photo"),
                next: t("listingImage.next", "Next photo"),
                slides: t("listingImage.slides", "Slides"),
                slide: t("listingImage.slideNumber", "Go to slide {n}"),
              }}
              onIndexChange={setIndex}
              onReady={() => setMorphReady(true)}
              onTextureError={(i) => {
                if (import.meta.env.DEV) console.warn(`[gallery] morph fell back to the filmstrip (${i === -1 ? "no WebGL engine" : `photo ${i + 1} failed as a texture`})`);
                setMorphFailed(true);
              }}
              className="h-full w-full"
            />
          </Suspense>
        ) : null}
        {/* Same photo, same cover fit as the canvas, so the hand-over is seamless. */}
        {morphMode && !morphReady && images[index] ? (
          <img
            src={images[index]}
            alt=""
            aria-hidden
            referrerPolicy="no-referrer"
            decoding="async"
            className="pointer-events-none absolute inset-0 z-[1] h-full w-full object-cover"
          />
        ) : null}
        {!morphMode && (
        <>
        {/* Embla attaches only when it has work to do: it builds its engine (and
            measures every slide, forcing a style + layout of the page) on
            construction even with `active: false`, so single-photo listings and
            the detail hero before the card → listing transition get no viewport ref. */}
        <div ref={multi && carouselLive ? emblaRef : undefined} className="h-full w-full overflow-hidden">
          {/* A remounted card starts on its saved photo. The transform is set
              once (constant prop) so React never fights Embla over it later. */}
          <div
            className={`flex h-full w-full touch-pan-y${trackClassName ? ` ${trackClassName}` : ""}${!multi && slideClassName ? " justify-center" : ""}`}
            data-single={multi ? undefined : ""}
            style={initialSlide > 0 ? { transform: `translate3d(${-initialSlide * 100}%, 0, 0)` } : undefined}
          >
            {images.map((src, i) => (
              <div
                key={`${src}-${i}`}
                data-photo-index={i}
                className={slideClassName ?? "h-full w-full min-w-0 shrink-0 grow-0 basis-full"}
                aria-hidden={multi && i !== index}
              >
                {!mounted.has(i) ? (
                  <div className="h-full w-full bg-muted" />
                ) : isDetail ? (
                  <button
                    type="button"
                    className="relative isolate block h-full w-full cursor-zoom-in"
                    aria-label={t("listingImage.openPhoto", "Open {label} full screen", { label: label(i) })}
                    tabIndex={i === index ? 0 : -1}
                    onClick={(e) => {
                      if (!e.defaultPrevented) openLightbox(e.currentTarget, i);
                    }}
                  >
                    <VehicleThumbnail
                      src={src}
                      listingId={listingId}
                      alt={i === 0 ? alt : `${alt} — ${label(i)}`}
                      source={source}
                      priority={priority && i === 0}
                      sizes="(max-width: 767px) 100vw, 800px"
                      marker={i === initialSlide ? "hero" : undefined}
                      silhouette={silhouette}
                      fadeIn
                      className={`${slideClassName ? "cine-gallery__img " : ""}h-full w-full object-cover${imageClassName ? ` ${imageClassName}` : ""}`}
                    />
                  </button>
                ) : (
                  <VehicleThumbnail
                    src={src}
                    listingId={listingId}
                    alt={i === 0 ? alt : `${alt} — ${label(i)}`}
                    source={source}
                    priority={priority && i === 0}
                    sizes={CARD_SIZES}
                    marker="card"
                    silhouette={silhouette}
                    fadeIn
                    className={`h-full w-full object-cover${imageClassName ? ` ${imageClassName}` : ""}`}
                  />
                )}
              </div>
            ))}
          </div>
        </div>
        </>
        )}

        {multi && (
          <>
            {/* MorphSlider ships its own arrows; the Embla ones would double up. */}
            {!morphMode && (
              <>
            <button
              type="button"
              aria-label={t("listingImage.prev", "Previous photo")}
              onClick={(e) => {
                stop(e);
                prev();
              }}
              className={`${arrowClass} left-2`}
            >
              <ChevronLeft aria-hidden className="h-4 w-4" />
            </button>
            <button
              type="button"
              aria-label={t("listingImage.next", "Next photo")}
              onClick={(e) => {
                stop(e);
                next();
              }}
              className={`${arrowClass} right-2`}
            >
              <ChevronRight aria-hidden className="h-4 w-4" />
            </button>
              </>
            )}
            {/* Cards: top-centre (bottom corners carry price / deal / source
                overlays). Detail: bottom-right corner of the single photo frame. */}
            <span
              className={`vt-overlay pointer-events-none absolute z-30 flex items-center gap-1 rounded-full border border-border bg-black/60 px-2 py-0.5 text-caption font-semibold tabular-nums text-white ${
                isDetail ? "cine-gallery__count bottom-3 right-3" : "left-1/2 top-2.5 -translate-x-1/2"
              }`}
            >
              <Camera aria-hidden className="h-3 w-3" />
              {index + 1}/{count}
            </span>
          </>
        )}

        {multi && !isDetail && (
          <span className="vt-overlay pointer-events-auto absolute bottom-12 left-1/2 z-30 flex -translate-x-1/2 items-center gap-1">
            {/* Each 24px target has a 4px gap; the active dot stays centred. */}
            {index < 8 && (
              <m.span
                aria-hidden
                className="pointer-events-none absolute left-0 top-1/2 z-10 h-1.5 w-1.5 -mt-[3px] rounded-full bg-white shadow-[0_0_0_1.5px_rgba(0,0,0,0.45)]"
                initial={false}
                animate={{ x: index * 28 + 9 }}
                transition={calm ? { duration: 0 } : spring.snappy}
              />
            )}
            {images.slice(0, 8).map((_, i) => (
              <button
                key={i}
                type="button"
                aria-label={label(i)}
                aria-current={i === index}
                onClick={(e) => {
                  stop(e);
                  goTo(i);
                }}
                className="relative flex h-6 w-6 items-center justify-center rounded-full focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white after:h-1.5 after:w-1.5 after:rounded-full after:bg-white after:opacity-60 hover:after:opacity-100"
              />
            ))}
          </span>
        )}

        {isDetail && (
          <button
            type="button"
            aria-label={t("listingImage.expand", "View fullscreen")}
            onClick={(e) => {
              stop(e);
              openLightbox(e.currentTarget.parentElement);
            }}
            className="cine-gallery__expand vt-overlay tap-44 absolute right-2.5 top-2.5 z-30 flex h-9 w-9 items-center justify-center rounded-full border border-border bg-black/55 text-white transition-colors hover:bg-black/80"
          >
            <Expand aria-hidden className="h-4 w-4" />
          </button>
        )}
      </div>

      {railShown && (
        <PhotoRail
          images={images}
          index={index}
          listingId={listingId}
          source={source}
          label={label}
          onSelect={(i) => (morphMode ? morphGoTo(i) : goTo(i))}
          onOpenAll={(from) => openLightbox(from ?? regionRef.current, index)}
        />
      )}

      {isDetail && multi && !railShown && (
        <div className="mt-2 flex gap-2 overflow-x-auto px-1 pb-1" role="group" aria-label={t("listingImage.thumbs", "Photo thumbnails")}>
          {images.map((src, i) => (
            <button
              key={`thumb-${src}-${i}`}
              type="button"
              aria-pressed={i === index}
              aria-label={label(i)}
              onClick={() => (morphMode ? morphGoTo(i) : goTo(i))}
              className={`relative h-14 w-20 shrink-0 overflow-hidden rounded-xl transition-opacity ${
                i === index ? "" : "opacity-60 hover:opacity-100"
              }`}
            >
              <VehicleThumbnail src={src} listingId={listingId} alt="" source={source} sizes="80px" className="h-full w-full object-cover" />
              {i === index && (
                // Active ring glides between thumbnails (shared layout id).
                <motion.span
                  aria-hidden
                  layoutId={`thumb-ring-${ringId}`}
                  transition={calm ? { duration: 0 } : spring.snappy}
                  className="pointer-events-none absolute inset-0 rounded-xl border-2 border-primary"
                />
              )}
            </button>
          ))}
        </div>
      )}

      {isDetail && lightboxRequested && (
        <Suspense fallback={null}>
          <ListingLightbox
            open={lightboxOpen}
            index={lightboxIndex}
            images={images}
            alt={alt}
            sourceName={sourceName}
            origin={lightboxOrigin}
            creditLabel={sourceName ? t("listingImage.credit", "Photo: {source}", { source: sourceName }) : undefined}
            onClose={() => {
              // Synchronize once, without running the page carousel behind the
              // viewer on every swipe (which could feed a stale index back).
              // Morph mode has no Embla engine: jump the melt slider instead.
              if (morphMode) morphGoTo(lightboxIndex);
              else {
                prime(lightboxIndex);
                if (emblaApi) emblaApi.scrollTo(lightboxIndex, true);
                else setPendingSlide(lightboxIndex);
              }
              setLightboxOpen(false);
            }}
            onIndexChange={setLightboxIndex}
          />
        </Suspense>
      )}
    </div>
  );
}
