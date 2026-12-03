import { useLayoutEffect, useMemo, useRef, useState } from "react";
import { useAppPreferences } from "@/lib/appPreferences";
import { useDockExtra } from "@/lib/dock";
import { useReducedMotionOrLowData } from "@/lib/motion";
import { clamp01, pinProgress, rangeOf, smoothstep, useScrollStage } from "@/lib/scrollStage";
import type { PriceIndexPoint } from "@/types/car";

const PAD = { left: 42, right: 8, top: 50, bottom: 26 };

function chartSeries(points?: PriceIndexPoint[]) {
  const unique = new Map<number, PriceIndexPoint>();
  for (const point of points ?? []) {
    const match = /^(\d{4})-(0[1-9]|1[0-2])$/.exec(point.period);
    if (!match || !Number.isFinite(point.index_value)) continue;
    unique.set(Number(match[1]) * 12 + Number(match[2]) - 1, point);
  }
  return [...unique]
    .sort(([a], [b]) => a - b)
    .map(([month, point]) => ({ month, ...point }));
}

function chartGeometry(series: ReturnType<typeof chartSeries>, width: number, height: number) {
  const first = series[0];
  const last = series[series.length - 1];
  const values = series.map((point) => point.index_value);
  const low = Math.min(...values);
  const high = Math.max(...values);
  const plotTop = Math.min(PAD.top, Math.max(12, height * 0.25));
  const spanX = Math.max(1, width - PAD.left - PAD.right);
  const spanY = Math.max(1, height - plotTop - PAD.bottom);
  const intervals = Math.max(1, Math.min(4, Math.floor(spanY / 22)));
  const roughStep = (high - low || 2) / intervals;
  const magnitude = 10 ** Math.floor(Math.log10(roughStep));
  const tickSize = magnitude * ([1, 2, 5, 10].find((step) => step * magnitude >= roughStep) ?? 10);
  const minTick = Math.floor(low / tickSize);
  const maxTick = Math.max(minTick + 1, Math.ceil(high / tickSize));
  const min = (minTick - 0.2) * tickSize;
  const max = (maxTick + 0.2) * tickSize;
  const xOf = (month: number) => PAD.left + rangeOf(month, first.month, last.month) * spanX;
  const yOf = (value: number) => plotTop + (1 - rangeOf(value, min, max)) * spanY;
  const plotted = series.map((point) => ({ ...point, x: xOf(point.month), y: yOf(point.index_value) }));
  const path = plotted.map(({ x, y }, i) => `${i ? "L" : "M"}${x},${y}`).join(" ");
  const valueTicks = Array.from({ length: spanY < 24 ? 1 : maxTick - minTick + 1 }, (_, i) => {
    const value = (minTick + i) * tickSize;
    const crossing = plotted.findIndex((point, j) => {
      if (j === 0) return false;
      const prev = plotted[j - 1].index_value;
      return Math.min(prev, point.index_value) <= value && value <= Math.max(prev, point.index_value);
    });
    const closest = plotted.reduce((a, b) => Math.abs(a.index_value - value) <= Math.abs(b.index_value - value) ? a : b);
    let at = (closest.x - PAD.left) / spanX;
    if (crossing > 0) {
      const a = plotted[crossing - 1];
      const b = plotted[crossing];
      const fraction = a.index_value === b.index_value ? 0 : rangeOf(value, a.index_value, b.index_value);
      at = (a.x + (b.x - a.x) * fraction - PAD.left) / spanX;
    }
    return { value, y: yOf(value), at };
  });
  const singleYear = Math.floor(first.month / 12) === Math.floor(last.month / 12);
  const dates = plotted.filter((point, i) => singleYear || i === 0 ||
    Math.floor(point.month / 12) !== Math.floor(plotted[i - 1].month / 12));
  const end = dates[dates.length - 1];
  const edgeGap = singleYear ? 96 : 68;
  const dateTicks = dates.filter((point, i) => i === 0 || point === end || (
    point.x - dates[0].x >= edgeGap && end.x - point.x >= edgeGap
  )).reduce<typeof plotted>((ticks, point) => {
    if (point === end || ticks.length === 0 || point.x - ticks[ticks.length - 1].x >= 68) ticks.push(point);
    return ticks;
  }, []);

  return { dateTicks, height, max, path, plotted, plotTop, singleYear, spanX, spanY, valueTicks, width, min };
}

const dateFor = (month: number) => new Date(Date.UTC(Math.floor(month / 12), month % 12, 1));

export function DrawnMarketIndex({ points }: { points?: PriceIndexPoint[] }) {
  const series = useMemo(() => chartSeries(points), [points]);
  return series.length >= 6 ? <IndexStage series={series} /> : null;
}

function IndexStage({ series }: { series: ReturnType<typeof chartSeries> }) {
  const { t, language } = useAppPreferences();
  const still = useReducedMotionOrLowData();
  const dockExtra = useDockExtra();
  const sectionRef = useRef<HTMLElement>(null);
  const chartRef = useRef<HTMLDivElement>(null);
  const inkRef = useRef<SVGPathElement>(null);
  const riderRef = useRef<SVGCircleElement>(null);
  const readoutRef = useRef<HTMLDivElement>(null);
  const dateRef = useRef<HTMLSpanElement>(null);
  const valueRef = useRef<HTMLSpanElement>(null);
  const drawRef = useRef<(progress: number) => void>();
  const [size, setSize] = useState({ width: 0, height: 0 });
  const geometry = useMemo(() => chartGeometry(series, size.width, size.height), [series, size]);
  const number = useMemo(() => new Intl.NumberFormat(language, { minimumFractionDigits: 2, maximumFractionDigits: 2 }), [language]);
  const axis = useMemo(() => new Intl.NumberFormat(language, { maximumFractionDigits: 6 }), [language]);
  const date = useMemo(() => new Intl.DateTimeFormat(language, { month: "short", year: "numeric", timeZone: "UTC" }), [language]);
  const year = useMemo(() => new Intl.DateTimeFormat(language, { year: "numeric", timeZone: "UTC" }), [language]);
  const percent = useMemo(() => new Intl.NumberFormat(language, { style: "percent", signDisplay: "exceptZero", maximumFractionDigits: 2 }), [language]);

  useLayoutEffect(() => {
    const section = sectionRef.current;
    const chart = chartRef.current;
    if (!section || !chart) return;
    const tabs = section.parentElement?.querySelector<HTMLElement>(".pg-tabs-wrap");
    const measure = () => {
      section.style.setProperty("--tr-drawn-tabs", `${tabs?.offsetHeight ?? 0}px`);
      const width = chart.clientWidth;
      const height = chart.clientHeight;
      setSize((prev) => prev.width === width && prev.height === height ? prev : { width, height });
    };
    measure();
    const observer = typeof ResizeObserver === "undefined" ? null : new ResizeObserver(measure);
    observer?.observe(chart);
    if (tabs) observer?.observe(tabs);
    window.addEventListener("resize", measure);
    return () => {
      observer?.disconnect();
      window.removeEventListener("resize", measure);
    };
  }, []);

  useLayoutEffect(() => {
    const section = sectionRef.current;
    const ink = inkRef.current;
    const rider = riderRef.current;
    const readout = readoutRef.current;
    const displayDate = dateRef.current;
    const displayValue = valueRef.current;
    if (!section || !ink || !rider || !readout || !displayDate || !displayValue) return;
    const { height, width, plotted, plotTop, singleYear, spanX, spanY, min, max } = geometry;
    const ticks = section.querySelectorAll<SVGElement>("[data-at]");
    const length = ink.getTotalLength();
    const readoutHalf = readout.offsetWidth / 2;
    let lastTravel = -1;
    let lastMonth = -1;
    let lastValue = "";

    const draw = (progress: number) => {
      const travel = smoothstep(rangeOf(progress, 0.06, 0.88));
      if (travel === lastTravel) return;
      lastTravel = travel;
      const point = ink.getPointAtLength(length * travel);
      const along = clamp01((point.x - PAD.left) / spanX);
      const done = travel >= 1;
      ink.style.strokeDashoffset = String(1 - travel);
      rider.setAttribute("cx", String(point.x));
      rider.setAttribute("cy", String(point.y));
      section.toggleAttribute("data-complete", done);
      ticks.forEach((tick) => {
        const at = Number(tick.dataset.at);
        tick.style.opacity = String(done ? 1 : smoothstep(rangeOf(along, at, at + 0.06)));
      });

      const compact = height < 136;
      const readoutX = compact ? point.x + (point.x < width / 2 ? 1 : -1) * (readoutHalf + 8) : point.x;
      const center = Math.max(readoutHalf, Math.min(width - readoutHalf, readoutX));
      readout.style.transform = `translate3d(${center - readoutHalf}px, ${compact ? Math.max(50, point.y) : point.y}px, 0)`;
      const reached = plotted[0].month + (plotted[plotted.length - 1].month - plotted[0].month) * along;
      const month = Math.floor(reached);
      const observed = plotted.some((sample) => Math.abs(sample.x - point.x) < 0.01);
      const valueAtPen = min + (1 - (point.y - plotTop) / spanY) * (max - min);
      const nextValue = `${observed ? "" : "≈"}${number.format(valueAtPen)}`;
      if (month !== lastMonth) {
        lastMonth = month;
        displayDate.textContent = (singleYear ? date : year).format(dateFor(month));
      }
      if (nextValue !== lastValue) displayValue.textContent = lastValue = nextValue;
    };

    drawRef.current = draw;
    draw(still ? 1 : pinProgress(section));
    return () => { drawRef.current = undefined; };
  }, [date, geometry, number, still, year]);

  useScrollStage(sectionRef, (progress) => drawRef.current?.(progress), !still);

  const { dateTicks, height, path, plotted, singleYear, valueTicks, width } = geometry;
  const first = plotted[0];
  const latest = plotted[plotted.length - 1];
  const change = latest.month - plotted[plotted.length - 2].month === 1 ? latest.mom_change_pct : null;
  const bottom = height - PAD.bottom;

  return (
    <section
      ref={sectionRef}
      className="tr-drawn"
      data-still={still || undefined}
      aria-labelledby="tr-drawn-title"
      style={{ ["--dock-extra" as string]: `${dockExtra}px` }}
    >
      <div className="tr-drawn__pin">
        <div className="tr-drawn__inner pg-shell">
          <header className="tr-drawn__head">
            <p className="tr-drawn__label">{t("tr.drawn.eyebrow", "Sri Lanka · National market")}</p>
            <h2 id="tr-drawn-title">{t("tr.drawn.title", "The market price index")}</h2>
          </header>
          <figure>
            <div ref={chartRef} className="tr-drawn__chart">
              {width > 0 && height > 0 ? (
                <svg role="img" aria-label={t("tr.drawn.chart", "Monthly index of used-vehicle asking prices in Sri Lanka")} viewBox={`0 0 ${width} ${height}`}>
                  {valueTicks.map(({ value, y, at }) => (
                    <g key={value} data-at={at}>
                      <line x1={first.x} y1={y} x2={latest.x} y2={y} className="tr-drawn__grid" />
                      <text x={first.x - 8} y={y} textAnchor="end" dominantBaseline="middle">{axis.format(value)}</text>
                    </g>
                  ))}
                  <line x1={first.x} y1={bottom} x2={latest.x} y2={bottom} className="tr-drawn__grid" />
                  {dateTicks.map((point, i) => (
                    <g key={point.month} data-at={(point.x - first.x) / geometry.spanX}>
                      <line x1={point.x} y1={bottom} x2={point.x} y2={bottom + 4} className="tr-drawn__grid" />
                      <text x={point.x} y={bottom + 20} textAnchor={i === 0 ? "start" : i === dateTicks.length - 1 ? "end" : "middle"}>
                        {(singleYear ? date : year).format(dateFor(point.month))}
                      </text>
                    </g>
                  ))}
                  <path d={path} className="tr-drawn__ghost" />
                  <path ref={inkRef} d={path} pathLength="1" className="tr-drawn__ink" />
                  <circle ref={riderRef} cx={latest.x} cy={latest.y} r="4" className="tr-drawn__rider" />
                </svg>
              ) : null}
              <div ref={readoutRef} aria-hidden="true" className="tr-drawn__readout">
                <div className="tr-drawn__readout-body">
                  <span ref={dateRef} className="tr-drawn__label num" />
                  <span ref={valueRef} className="num" />
                </div>
              </div>
            </div>
            <figcaption className="tr-drawn__final">
              <p className="tr-drawn__label num">{t("tr.drawn.latest", "Latest index · {period}", { period: date.format(dateFor(latest.month)) })}</p>
              <div className="tr-drawn__figure">
                <strong className="num">{number.format(latest.index_value)}</strong>
                <span className="text-sm text-muted-foreground num">
                  {change != null && Number.isFinite(change)
                    ? t("tr.drawn.change", "{change} from last month", { change: percent.format(change / 100) })
                    : t("tr.drawn.noChange", "Month-over-month change unavailable")}
                </span>
              </div>
            </figcaption>
          </figure>
        </div>
      </div>
    </section>
  );
}
