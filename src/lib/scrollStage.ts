import { useEffect, useRef, useState } from "react";

/* ══════════════════════════════════════════════════════════════════════════
 * THE SCROLL ENGINE — one rAF loop per pinned section.
 *
 * Every scroll-driven section on the site sits on this file (the method is
 * Scrolltide's patterns/engine.md). One thing runs per frame: the section
 * reads its own progress and writes styles straight onto its elements.
 * Nothing goes through React state while scrolling, and a section that is
 * off screen runs no loop at all.
 *
 * Rules
 * - A pinned stage is a tall section (200svh and up) whose child is
 *   `position: sticky; top: 0; height: 100svh`. Never put `overflow: hidden`
 *   on an ancestor of that child, or the pin stops pinning.
 * - Write only what the scroll changes, and never put a CSS transition on a
 *   property the loop writes every frame — the two fight and the motion lags.
 * - Discrete beats (a step index) are the one thing that may go through
 *   state, and only when the index actually changes.
 * - Reduced motion / low data: pass `enabled: false` and render the final
 *   state without a mapping. The section still scrolls; only the choreography
 *   stops.
 * ════════════════════════════════════════════════════════════════════════ */

export const clamp01 = (v: number) => Math.min(1, Math.max(0, v));
/** Where v sits between a and b, clamped to 0–1. The unit every beat is written in. */
export const rangeOf = (v: number, a: number, b: number) => clamp01((v - a) / (b - a));
export const lerp = (a: number, b: number, t: number) => a + (b - a) * t;
export const smoothstep = (t: number) => t * t * (3 - 2 * t);
export const easeOutCubic = (t: number) => 1 - (1 - t) ** 3;

/** The q-th quantile of a sorted array (0.5 is the median). 0 when empty. */
export function quantile(sorted: number[], q: number): number {
  if (!sorted.length) return 0;
  const pos = (sorted.length - 1) * q;
  const base = Math.floor(pos);
  const rest = pos - base;
  return sorted[base + 1] !== undefined
    ? sorted[base] + rest * (sorted[base + 1] - sorted[base])
    : sorted[base];
}

/**
 * Progress through a tall section whose child is position: sticky.
 * 0 when the section's top meets the viewport top, 1 when the pinned child is
 * about to unpin.
 */
export function pinProgress(el: HTMLElement): number {
  const rect = el.getBoundingClientRect();
  return clamp01(-rect.top / Math.max(1, rect.height - window.innerHeight));
}

/**
 * Run `render(progress)` for one pinned section, only while it is on screen
 * and only when its progress actually moved. Returns the frame id it owns, so
 * a caller can stop it. Prefer `useScrollStage`.
 */
export function driveSection(
  el: HTMLElement,
  render: (p: number) => void,
  onLeave?: () => void,
): () => void {
  let raf = 0;
  let onScreen = false;
  let last = -1;

  const frame = () => {
    raf = 0;
    if (!onScreen) return;
    const p = pinProgress(el);
    if (Math.abs(p - last) > 0.0005) {
      last = p;
      render(p);
    }
    raf = requestAnimationFrame(frame);
  };

  const kick = () => {
    if (!raf && onScreen) raf = requestAnimationFrame(frame);
  };

  const io =
    typeof IntersectionObserver === "undefined"
      ? null
      : new IntersectionObserver(
          ([entry]) => {
            if (entry.isIntersecting && !onScreen) {
              onScreen = true;
              kick();
            } else if (!entry.isIntersecting && onScreen) {
              onScreen = false;
              onLeave?.();
            }
          },
          { rootMargin: "10% 0px" },
        );
  if (io) io.observe(el);
  else {
    onScreen = true;
    kick();
  }

  window.addEventListener("scroll", kick, { passive: true });
  window.addEventListener("resize", kick);
  kick();

  return () => {
    io?.disconnect();
    window.removeEventListener("scroll", kick);
    window.removeEventListener("resize", kick);
    if (raf) cancelAnimationFrame(raf);
  };
}

/** Subscribe a section's rendering to its own pin progress. Cleans up on unmount. */
export function useScrollStage(
  ref: React.RefObject<HTMLElement | null>,
  render: (p: number) => void,
  enabled = true,
) {
  const renderRef = useRef(render);
  renderRef.current = render;
  useEffect(() => {
    const el = ref.current;
    if (!el || !enabled) return;
    return driveSection(el, (p) => renderRef.current(p));
  }, [ref, enabled]);
}

/**
 * How much of the bottom of the viewport the page's fixed chrome covers — the
 * phone dock, the app promo strip above it, or both. A pinned stage reserves
 * this, so its last line and its links are never hidden behind it.
 *
 * Measured, not read off --dock-bottom: the tokens are `calc()` expressions
 * and the promo's height only exists once its strip has laid out, so the same
 * rule that fits the footer also fits the stage. Returns the inset in px.
 */
export function useBottomOverlayInset(): number {
  const [inset, setInset] = useState(0);
  useEffect(() => {
    let ro: ResizeObserver | null = null;

    const observe = () => {
      if (typeof ResizeObserver === "undefined") return;
      ro?.disconnect();
      ro = new ResizeObserver(read);
      document.querySelectorAll<HTMLElement>(".bottom-nav, .dock-strip").forEach((el) => ro?.observe(el));
    };

    function read() {
      const vh = window.innerHeight;
      let covered = 0;
      // Anything the page fixes to the bottom half of the screen — the dock, the
      // promo strip, a tray — whatever it is called this month.
      for (const el of document.querySelectorAll<HTMLElement>("body *")) {
        if (getComputedStyle(el).position !== "fixed") continue;
        const rect = el.getBoundingClientRect();
        if (rect.height < 20 || rect.top < vh * 0.55 || rect.bottom <= 0) continue;
        covered = Math.max(covered, vh - rect.top);
      }
      const next = covered > 0 ? Math.min(Math.round(covered + 12), Math.round(vh * 0.4)) : 0;
      setInset((current) => (current === next ? current : next));
      observe();
    }

    read();
    window.addEventListener("resize", read);

    // The promo strip and the tray mount after the first paint. Watch for new
    // nodes (childList only — never attributes, or the styles this page writes
    // every frame would re-enter the observer), and re-check twice for late
    // layout, then stop: this must not become a polling loop.
    const mo =
      typeof MutationObserver === "undefined"
        ? null
        : new MutationObserver(() => {
            read();
          });
    mo?.observe(document.body, { childList: true, subtree: true });
    const timers = [400, 1200].map((ms) => window.setTimeout(read, ms));

    return () => {
      mo?.disconnect();
      ro?.disconnect();
      timers.forEach((t) => window.clearTimeout(t));
      window.removeEventListener("resize", read);
    };
  }, []);
  return inset;
}

/** Copy-to-clipboard-free helper: the overlay inset as a CSS length. */
export function insetVar(px: number): string {
  return `${px}px`;
}

/**
 * Size a single-line element so it spans its container exactly. Advance widths
 * differ per font, so a `vw` guess overflows on one screen and falls short on
 * another: measure at a probe size and scale.
 *
 * `el` must be inline-block and `white-space: nowrap`, inside the container it
 * should span. Returns the stop function.
 */
export function fitText(el: HTMLElement): () => void {
  const parent = el.parentElement;
  if (!parent) return () => {};
  const PROBE = 100;
  const fit = () => {
    el.style.fontSize = `${PROBE}px`;
    const cs = getComputedStyle(parent);
    const available =
      parent.clientWidth - parseFloat(cs.paddingLeft) - parseFloat(cs.paddingRight);
    // offsetWidth is the layout box, unaffected by per-letter transforms.
    const natural = el.offsetWidth;
    if (natural > 0 && available > 0) {
      el.style.fontSize = `${(PROBE * available) / natural}px`;
    }
  };
  fit();
  document.fonts?.ready.then(fit);
  const ro = typeof ResizeObserver === "undefined" ? null : new ResizeObserver(fit);
  ro?.observe(parent);
  return () => ro?.disconnect();
}
