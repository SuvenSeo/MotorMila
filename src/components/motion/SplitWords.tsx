import { Fragment, useEffect, useRef, useState, type ElementType } from "react";
import { cn } from "@/lib/utils";

const OBSERVED = new WeakMap<Element, () => void>();
let observer: IntersectionObserver | null = null;

function watch(el: Element, cb: () => void) {
  if (typeof IntersectionObserver === "undefined") {
    cb();
    return () => {};
  }
  observer ??= new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (!entry.isIntersecting) continue;
        const fn = OBSERVED.get(entry.target);
        observer?.unobserve(entry.target);
        OBSERVED.delete(entry.target);
        fn?.();
      }
    },
    { threshold: 0.12, rootMargin: "0px 0px -6% 0px" },
  );
  OBSERVED.set(el, cb);
  observer.observe(el);
  return () => {
    OBSERVED.delete(el);
    observer?.unobserve(el);
  };
}

/**
 * A line of type that rises out of its own mask, word by word, with a short
 * blur on the way in. Pure CSS keyframes, so the main thread only flips one
 * attribute; under reduced motion the line is simply there.
 *
 * `play="mount"` runs on first paint (hero copy), `play="view"` waits until
 * the line is on screen.
 */
export function SplitWords({
  text,
  className,
  wordClassName,
  delay = 0,
  stagger = 0.028,
  play = "view",
  as: Tag = "span",
}: {
  text: string;
  className?: string;
  wordClassName?: string;
  delay?: number;
  stagger?: number;
  play?: "mount" | "view";
  as?: ElementType;
}) {
  const ref = useRef<HTMLElement>(null);
  const [shown, setShown] = useState(play === "mount");

  useEffect(() => {
    if (shown) return;
    const el = ref.current;
    if (!el) return;
    return watch(el, () => setShown(true));
  }, [shown]);

  const words = text.split(" ");

  return (
    <Tag ref={ref} className={cn("sr-split", className)} data-shown={shown ? "true" : "false"}>
      {words.map((word, i) => (
        <Fragment key={`${word}-${i}`}>
          <span className="sr-split__word">
            <span className={cn("sr-split__in", wordClassName)} style={{ animationDelay: `${delay + i * stagger}s` }}>
              {word}
            </span>
          </span>
          {i < words.length - 1 ? " " : null}
        </Fragment>
      ))}
    </Tag>
  );
}
