import { useEffect, useRef, useState, type ReactNode } from "react";
import { cn } from "@/lib/utils";
import { SplitWords } from "@/components/motion/SplitWords";

/** One shared observer for every showroom reveal on the page. */
let observer: IntersectionObserver | null = null;
const callbacks = new WeakMap<Element, () => void>();

function watch(el: Element, cb: () => void) {
  if (typeof IntersectionObserver === "undefined") {
    cb();
    return () => {};
  }
  observer ??= new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (!entry.isIntersecting) continue;
        const fn = callbacks.get(entry.target);
        observer?.unobserve(entry.target);
        callbacks.delete(entry.target);
        fn?.();
      }
    },
    { threshold: 0.2, rootMargin: "0px 0px -8% 0px" },
  );
  callbacks.set(el, cb);
  observer.observe(el);
  return () => {
    callbacks.delete(el);
    observer?.unobserve(el);
  };
}

/**
 * A headline whose line rises out of a mask once, when it first enters view.
 * CSS-driven, so the main thread only flips `data-shown`.
 */
export function MaskLine({
  children,
  className,
  delay = 0,
  as: Tag = "span",
}: {
  children: ReactNode;
  className?: string;
  delay?: number;
  as?: "span" | "div";
}) {
  const ref = useRef<HTMLSpanElement>(null);
  const [shown, setShown] = useState(false);
  useEffect(() => {
    const el = ref.current;
    if (!el || shown) return;
    return watch(el, () => setShown(true));
  }, [shown]);
  return (
    <Tag ref={ref as never} className={cn("sr-mask", className)} data-shown={shown ? "true" : "false"}>
      <span className="sr-mask__in" style={{ transitionDelay: `${delay}ms` }}>
        {children}
      </span>
    </Tag>
  );
}

/** Numbered section header in the showroom language. */
export function SrSectionHead({
  index,
  eyebrow,
  title,
  muted,
  body,
  action,
  align = "start",
}: {
  index: string;
  eyebrow: string;
  title: string;
  /** Second half of the headline, set in the muted tone. */
  muted?: string;
  body?: ReactNode;
  action?: ReactNode;
  align?: "start" | "between";
}) {
  return (
    <header className={cn("sr-section-head", align === "between" && "sr-section-head--between")}>
      <div className="sr-section-head__main">
        <p className="sr-eyebrow sr-section-head__index">
          <span className="sr-section-head__num">{index}</span>
          {eyebrow}
        </p>
        <h2 className="sr-section-head__title">
          <SplitWords as="span" text={title} stagger={0.03} />
          {muted ? (
            <SplitWords as="span" className="sr-section-head__muted" text={muted} delay={0.12} stagger={0.03} />
          ) : null}
        </h2>
        {body ? <div className="sr-section-head__body">{body}</div> : null}
      </div>
      {action ? <div className="sr-section-head__action">{action}</div> : null}
    </header>
  );
}
