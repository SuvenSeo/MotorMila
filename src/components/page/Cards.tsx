import { useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { Plus } from "lucide-react";
import type { VisualAsset } from "@/lib/visualAssets";
import { useAppPreferences } from "@/lib/appPreferences";
import { cn } from "@/lib/utils";
import "@/styles/page-templates.css";

function srcOf(image: string | VisualAsset): { src: string; srcSet?: string } {
  if (typeof image === "string") return { src: image };
  return { src: image.src, srcSet: image.srcSm ? `${image.srcSm} 960w, ${image.src} 1600w` : undefined };
}

/**
 * Photo card: a real photograph with a scrim and its caption on it. For
 * makes, districts, categories and tools. Links when `to` is given.
 */
export function PhotoCard({
  to,
  image,
  eyebrow,
  title,
  meta,
  ratio = "4 / 3",
  className,
}: {
  to?: string;
  image: string | VisualAsset;
  eyebrow?: ReactNode;
  title: ReactNode;
  meta?: ReactNode;
  ratio?: string;
  className?: string;
}) {
  const { src, srcSet } = srcOf(image);
  const body = (
    <>
      <img src={src} srcSet={srcSet} sizes="(min-width: 1024px) 25vw, 90vw" alt="" loading="lazy" decoding="async" />
      <span aria-hidden className="pg-photo-card__scrim" />
      <span className="pg-photo-card__body">
        {eyebrow ? <span className="pg-photo-card__eyebrow">{eyebrow}</span> : null}
        <span className="pg-photo-card__title">{title}</span>
        {meta ? <span className="pg-photo-card__meta">{meta}</span> : null}
      </span>
    </>
  );
  const style = { aspectRatio: ratio };
  return to ? (
    <Link to={to} className={cn("pg-photo-card", className)} style={style}>
      {body}
    </Link>
  ) : (
    <div className={cn("pg-photo-card", className)} style={style}>
      {body}
    </div>
  );
}

/**
 * Chart card: title, period, headline value, then the chart — with a table
 * view of the same numbers for screen readers and anyone who wants exact
 * figures. The caller supplies the chart (recharts with chart-theme colours).
 */
export function ChartCard({
  title,
  subtitle,
  value,
  badge,
  table,
  children,
  className,
}: {
  title: ReactNode;
  subtitle?: ReactNode;
  value?: ReactNode;
  badge?: ReactNode;
  table?: { columns: string[]; rows: Array<Array<ReactNode>>; numericFrom?: number };
  children: ReactNode;
  className?: string;
}) {
  const { t } = useAppPreferences();
  const [view, setView] = useState<"chart" | "table">("chart");
  return (
    <div className={cn("pg-card pg-chart", className)}>
      <div className="pg-chart__head">
        <div className="min-w-0">
          <p className="pg-chart__title">{title}</p>
          {subtitle ? <p className="pg-chart__sub">{subtitle}</p> : null}
          {value ? (
            <p className="pg-chart__value num">
              {value} {badge}
            </p>
          ) : null}
        </div>
        {table ? (
          <div className="pg-toggle" role="group" aria-label={t("common.chartView", "Chart view")}>
            <button type="button" aria-pressed={view === "chart"} onClick={() => setView("chart")}>
              {t("common.showChart", "Chart")}
            </button>
            <button type="button" aria-pressed={view === "table"} onClick={() => setView("table")}>
              {t("common.showTable", "Table")}
            </button>
          </div>
        ) : null}
      </div>
      {view === "chart" || !table ? (
        children
      ) : (
        <div className="overflow-x-auto">
          <table className="pg-table">
            <thead>
              <tr>
                {table.columns.map((c, i) => (
                  <th key={c} className={i >= (table.numericFrom ?? 1) ? "num" : undefined} scope="col">
                    {c}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {table.rows.map((row, r) => (
                <tr key={r}>
                  {row.map((cell, i) => (
                    <td key={i} className={i >= (table.numericFrom ?? 1) ? "num" : undefined}>
                      {cell}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

export type ResultRow = { label: ReactNode; value: number; display: ReactNode; color?: string };

const ROW_COLORS = ["hsl(var(--primary))", "hsl(var(--deal-good))", "hsl(var(--deal-caution))", "hsl(var(--deal-high))", "hsl(var(--deal-fair))"];

/**
 * Result panel: the one number a tool exists to produce, how it breaks down
 * (a stacked bar + rows), what to do with it, and a short note on method.
 */
export function ResultPanel({
  label,
  value,
  sub,
  rows,
  actions,
  note,
  className,
}: {
  label: ReactNode;
  value: ReactNode;
  sub?: ReactNode;
  rows?: ResultRow[];
  actions?: ReactNode;
  note?: ReactNode;
  className?: string;
}) {
  const total = rows?.reduce((a, r) => a + Math.max(0, r.value), 0) ?? 0;
  return (
    <div className={cn("pg-card pg-result", className)} aria-live="polite">
      <p className="pg-result__label">{label}</p>
      <p className="pg-result__value num">{value}</p>
      {sub ? <p className="pg-result__sub">{sub}</p> : null}
      {rows?.length && total > 0 ? (
        <>
          <div aria-hidden className="pg-result__bar">
            {rows.map((r, i) => (
              <span key={i} style={{ flexGrow: Math.max(0, r.value), background: r.color ?? ROW_COLORS[i % ROW_COLORS.length] }} />
            ))}
          </div>
          <dl className="pg-result__rows">
            {rows.map((r, i) => (
              <div key={i} className="pg-result__row">
                <dt>
                  <span aria-hidden className="pg-result__swatch" style={{ background: r.color ?? ROW_COLORS[i % ROW_COLORS.length] }} />
                  {r.label}
                </dt>
                <dd className="num">{r.display}</dd>
              </div>
            ))}
          </dl>
        </>
      ) : null}
      {actions ? <div className="pg-result__actions">{actions}</div> : null}
      {note ? <p className="pg-result__note">{note}</p> : null}
    </div>
  );
}

/** Empty state with a photograph: one sentence, one action. */
export function EmptyPanel({
  image,
  title,
  body,
  action,
  className,
}: {
  image: string | VisualAsset;
  title: ReactNode;
  body?: ReactNode;
  action?: ReactNode;
  className?: string;
}) {
  const { src, srcSet } = srcOf(image);
  return (
    <div className={cn("pg-empty", className)}>
      <div className="pg-empty__media">
        <img src={src} srcSet={srcSet} sizes="(min-width: 768px) 40vw, 100vw" alt="" loading="lazy" decoding="async" />
      </div>
      <div className="pg-empty__body">
        <h2 className="pg-empty__title">{title}</h2>
        {body ? <p className="pg-empty__text">{body}</p> : null}
        {action ? <div className="pg-empty__action">{action}</div> : null}
      </div>
    </div>
  );
}

export type FaqItem = { q: string; a: string };

/**
 * Questions and answers as native disclosures (keyboard and screen-reader
 * friendly, animate open where the browser supports it), plus FAQPage
 * structured data so search engines can show them.
 */
export function FaqList({ items, schema = true, className }: { items: FaqItem[]; schema?: boolean; className?: string }) {
  const json = schema
    ? JSON.stringify({
        "@context": "https://schema.org",
        "@type": "FAQPage",
        mainEntity: items.map((i) => ({ "@type": "Question", name: i.q, acceptedAnswer: { "@type": "Answer", text: i.a } })),
      }).replace(/</g, "\\u003c")
    : null;
  return (
    <div className={cn("pg-faq", className)}>
      {items.map((item) => (
        <details key={item.q}>
          <summary>
            {item.q}
            <span aria-hidden className="pg-faq__icon">
              <Plus className="h-4 w-4" />
            </span>
          </summary>
          <p className="pg-faq__answer">{item.a}</p>
        </details>
      ))}
      {json ? <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: json }} /> : null}
    </div>
  );
}
