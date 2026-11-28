import { useEffect, useId, useRef, useState, type ReactNode } from "react";
import { Toc, useScrollSpy, type TocItem } from "@/components/ui/toc";
import { useAppPreferences } from "@/lib/appPreferences";
import { scrollBehavior } from "@/lib/motion";
import { cn } from "@/lib/utils";
import "@/styles/page-templates.css";

/* ── Tool ─────────────────────────────────────────────────────────────── */

/**
 * Tool template: the inputs on the left, the live result on the right
 * (sticky while you work). On phones the result follows the inputs, and a
 * floating bar keeps its headline number in view with a jump to the detail.
 */
export function ToolLayout({
  hero,
  result,
  summary,
  children,
}: {
  hero: ReactNode;
  result: ReactNode;
  /** Headline of the result for the phone bar. */
  summary?: { label: ReactNode; value: ReactNode };
  children: ReactNode;
}) {
  const { t } = useAppPreferences();
  const resultId = useId().replace(/:/g, "");
  return (
    <div className="pg-tool">
      {hero}
      <div className="pg-shell pg-tool__grid">
        <div className="pg-tool__main">{children}</div>
        <aside id={`result-${resultId}`} className="pg-tool__result" aria-label={t("common.result", "Result")}>
          {result}
        </aside>
      </div>
      {summary ? (
        <div className="pg-tool__bar">
          <div className="min-w-0">
            <p className="pg-tool__bar-label">{summary.label}</p>
            <p className="pg-tool__bar-value num">{summary.value}</p>
          </div>
          <a
            href={`#result-${resultId}`}
            className="mm-signin !inline-flex"
            onClick={(e) => {
              const el = document.getElementById(`result-${resultId}`);
              if (!el) return;
              e.preventDefault();
              el.scrollIntoView({ behavior: scrollBehavior(), block: "start" });
            }}
          >
            {t("common.seeDetails", "See details")}
          </a>
        </div>
      ) : null}
    </div>
  );
}

/* ── Report ───────────────────────────────────────────────────────────── */

export type ReportSection = { id: string; label: string };

/** Sticky pill tabs for a long page; the dark indicator slides to the section in view. */
export function SectionTabs({ sections, label }: { sections: ReportSection[]; label: string }) {
  const ids = sections.map((s) => s.id);
  const spied = useScrollSpy(ids, "-150px 0px -55% 0px");
  const trackRef = useRef<HTMLDivElement>(null);
  // Above the first section the spy keeps whatever was last in view; the
  // first tab is the honest answer there.
  const [aboveFirst, setAboveFirst] = useState(true);
  useEffect(() => {
    const first = ids[0] ? document.getElementById(ids[0]) : null;
    if (!first) return;
    let frame = 0;
    const check = () => {
      frame = 0;
      setAboveFirst(first.getBoundingClientRect().top > 160);
    };
    const onScroll = () => {
      if (!frame) frame = window.requestAnimationFrame(check);
    };
    check();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => {
      window.removeEventListener("scroll", onScroll);
      if (frame) window.cancelAnimationFrame(frame);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [ids[0]]);
  const active = aboveFirst ? ids[0] ?? null : spied;

  // Position the indicator on the DOM (no re-render), and keep the active tab
  // in view when the row scrolls horizontally on a phone. Tab widths change
  // when Cal Sans finishes loading or the window resizes, so measure again then.
  useEffect(() => {
    const track = trackRef.current;
    if (!track || !active) return;
    const link = track.querySelector<HTMLElement>(`[data-tab="${active}"]`);
    if (!link) return;
    const place = () => {
      track.style.setProperty("--pg-tab-x", `${link.offsetLeft}px`);
      track.style.setProperty("--pg-tab-w", `${link.offsetWidth}px`);
    };
    place();
    const left = link.offsetLeft - track.clientWidth / 2 + link.offsetWidth / 2;
    track.scrollTo?.({ left, behavior: scrollBehavior() });
    let live = true;
    document.fonts?.ready.then(() => live && place());
    const ro = typeof ResizeObserver === "undefined" ? null : new ResizeObserver(place);
    ro?.observe(link);
    return () => {
      live = false;
      ro?.disconnect();
    };
  }, [active]);

  return (
    <nav className="pg-tabs" aria-label={label}>
      <div ref={trackRef} className="pg-tabs__track">
        <span aria-hidden className="pg-tabs__ind" />
        {sections.map((s) => (
          <a
            key={s.id}
            href={`#${s.id}`}
            data-tab={s.id}
            className="pg-tabs__link"
            aria-current={active === s.id ? "true" : undefined}
            onClick={(e) => {
              const el = document.getElementById(s.id);
              if (!el) return;
              e.preventDefault();
              el.scrollIntoView({ behavior: scrollBehavior(), block: "start" });
              history.replaceState(null, "", `#${s.id}`);
            }}
          >
            {s.label}
          </a>
        ))}
      </div>
    </nav>
  );
}

/**
 * Report template: a hero, then sticky section tabs over numbered sections.
 * Each child section needs the matching `id` (use ReportBlock).
 */
export function ReportLayout({ hero, sections, children }: { hero: ReactNode; sections: ReportSection[]; children: ReactNode }) {
  const { t } = useAppPreferences();
  return (
    <div className="pg-report">
      {hero}
      <div className="pg-tabs-wrap pg-shell pt-6">
        <SectionTabs sections={sections} label={t("common.sections", "Sections")} />
      </div>
      {children}
    </div>
  );
}

export function ReportBlock({ id, children, className }: { id: string; children: ReactNode; className?: string }) {
  return (
    <div id={id} className={cn("pg-report__section", className)}>
      {children}
    </div>
  );
}

/* ── Account ──────────────────────────────────────────────────────────── */

/** Account template: one calm column for sign-in, saved items, profile, settings. */
export function AccountLayout({
  eyebrow,
  title,
  description,
  children,
}: {
  eyebrow?: ReactNode;
  title: ReactNode;
  description?: ReactNode;
  children: ReactNode;
}) {
  return (
    <div className="pg-account">
      {eyebrow ? <p className="pg-eyebrow">{eyebrow}</p> : null}
      <h1 className={cn("pg-account__title", eyebrow ? "mt-3" : undefined)}>{title}</h1>
      {description ? <p className="pg-account__desc">{description}</p> : null}
      <div className="pg-account__body">{children}</div>
    </div>
  );
}

/* ── Document ─────────────────────────────────────────────────────────── */

/**
 * Document template: a readable 68-character column with an "On this page"
 * list (sticky on desktop, at the top on phones) and the last-updated date.
 */
export function DocumentLayout({
  hero,
  toc,
  updated,
  children,
}: {
  hero: ReactNode;
  toc?: TocItem[];
  updated?: ReactNode;
  children: ReactNode;
}) {
  const { t } = useAppPreferences();
  const active = useScrollSpy((toc ?? []).map((i) => i.id));
  const label = t("common.onThisPage", "On this page");
  return (
    <div className="pg-doc">
      {hero}
      <div className="pg-shell pg-doc__grid">
        {toc?.length ? (
          <>
            <aside className="pg-doc__toc">
              <Toc items={toc} active={active} label={label} />
            </aside>
            <details className="pg-doc__toc-mobile pg-card px-4 py-3">
              <summary className="cursor-pointer text-footnote font-semibold text-foreground">{label}</summary>
              <ul className="mt-2 grid gap-1">
                {toc.map((i) => (
                  <li key={i.id}>
                    <a href={`#${i.id}`} className="text-footnote text-muted-foreground no-underline hover:text-foreground">
                      {i.title}
                    </a>
                  </li>
                ))}
              </ul>
            </details>
          </>
        ) : null}
        <article className="pg-prose">
          {children}
          {updated ? <p className="pg-doc__updated">{updated}</p> : null}
        </article>
      </div>
    </div>
  );
}
