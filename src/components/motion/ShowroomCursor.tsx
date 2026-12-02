import { useEffect, useRef } from "react";
import { useReducedMotion } from "motion/react";
import { useLowData } from "@/hooks/useLowData";

/**
 * A small mixed-mode ring that trails the pointer and swells over anything
 * interactive. Desktop only: off for touch, reduced motion and low-data.
 * It writes transforms straight to the node — no React render per frame.
 */
export function ShowroomCursor() {
  const ring = useRef<HTMLDivElement>(null);
  const reduced = useReducedMotion();
  const { lowData } = useLowData();

  useEffect(() => {
    if (reduced || lowData) return;
    if (typeof window === "undefined") return;
    if (!window.matchMedia("(hover: hover) and (pointer: fine)").matches) return;

    const el = ring.current;
    if (!el) return;

    let x = window.innerWidth / 2;
    let y = window.innerHeight / 2;
    let cx = x;
    let cy = y;
    let frame = 0;
    let visible = false;

    const interactive = "a, button, [role='button'], input, select, textarea, summary, [data-cursor='hover']";

    const paint = () => {
      cx += (x - cx) * 0.22;
      cy += (y - cy) * 0.22;
      el.style.transform = `translate3d(${cx.toFixed(2)}px, ${cy.toFixed(2)}px, 0)`;
      frame = cx === x && cy === y ? 0 : window.requestAnimationFrame(paint);
    };
    const wake = () => {
      if (!frame) frame = window.requestAnimationFrame(paint);
    };

    const onMove = (event: PointerEvent) => {
      x = event.clientX;
      y = event.clientY;
      if (!visible) {
        visible = true;
        el.dataset.visible = "true";
      }
      wake();
    };
    const onOver = (event: Event) => {
      const target = event.target as Element | null;
      el.dataset.hover = target?.closest?.(interactive) ? "true" : "false";
    };
    const onLeave = () => {
      visible = false;
      el.dataset.visible = "false";
    };

    window.addEventListener("pointermove", onMove, { passive: true });
    window.addEventListener("pointerover", onOver, { passive: true });
    document.addEventListener("pointerleave", onLeave);

    return () => {
      if (frame) window.cancelAnimationFrame(frame);
      window.removeEventListener("pointermove", onMove);
      window.removeEventListener("pointerover", onOver);
      document.removeEventListener("pointerleave", onLeave);
    };
  }, [reduced, lowData]);

  return <div ref={ring} aria-hidden className="sr-cursor" data-visible="false" data-hover="false" />;
}
