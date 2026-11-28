import type { ReactNode } from "react";
import { cn } from "@/lib/utils";
import "@/styles/page-templates.css";

export type StatItem = {
  label: ReactNode;
  value: ReactNode;
  /** Source, period or sample size — numbers always carry their context. */
  hint?: ReactNode;
};

/**
 * Two or three live numbers with labels and context. Deliberately not a row of
 * four decorative stat cards: if a number has no source or period, it does
 * not belong here.
 */
export function StatStrip({ items, tone, className }: { items: StatItem[]; tone?: "photo"; className?: string }) {
  return (
    <dl className={cn("pg-stats", className)} data-tone={tone}>
      {items.slice(0, 3).map((item, i) => (
        <div key={i} className="pg-stat">
          <dt>{item.label}</dt>
          <dd className="num">{item.value}</dd>
          {item.hint ? <p className="pg-stat__hint">{item.hint}</p> : null}
        </div>
      ))}
    </dl>
  );
}

/**
 * A page section: optional eyebrow / title / description / actions header
 * over its content, on the page or on the quiet surface band. The header
 * rises in as it scrolls into view (scroll timeline, premium-motion).
 */
export function PageSection({
  id,
  eyebrow,
  title,
  description,
  actions,
  tone = "plain",
  className,
  children,
}: {
  id?: string;
  eyebrow?: ReactNode;
  title?: ReactNode;
  description?: ReactNode;
  actions?: ReactNode;
  tone?: "plain" | "surface";
  className?: string;
  children: ReactNode;
}) {
  const headingId = id ? `${id}-title` : undefined;
  return (
    <section
      id={id}
      aria-labelledby={title ? headingId : undefined}
      className={cn("pg-section", tone === "surface" && "pg-section--surface", className)}
    >
      <div className="pg-shell">
        {title || eyebrow ? (
          <div className="pg-section__head">
            <div className="min-w-0">
              {eyebrow ? <p className="pg-eyebrow">{eyebrow}</p> : null}
              {title ? <h2 id={headingId} className="pg-section__title">{title}</h2> : null}
              {description ? <p className="pg-section__desc">{description}</p> : null}
            </div>
            {actions ? <div className="flex flex-wrap items-center gap-2">{actions}</div> : null}
          </div>
        ) : null}
        {children}
      </div>
    </section>
  );
}
