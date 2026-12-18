// Small single-series charts in plain SVG/HTML. One hue (the brand accent) per chart, so identity never
// rests on colour: the chart title names the measure. Specs follow the dataviz guidance: columns at most
// 24px wide with a 4px rounded end and a square base, hairline grid, selective labels, hover tooltips.
import { useEffect, useRef, useState } from 'react';

const ACCENT = '#7571f9';
const GRID = '#e6e8ef';
const TEXT = '#3a3f4b';
const MUTED = '#76838f';

const fmt = (n) => Number(n).toLocaleString();

/** Clean tick step for 0..max (1, 2, 5 × 10^n), about four gridlines. */
function niceTicks(max) {
  if (max <= 0) return [0, 1];
  const raw = max / 4;
  const pow = 10 ** Math.floor(Math.log10(raw));
  const step = [1, 2, 5, 10].map((m) => m * pow).find((s) => s >= raw);
  const unit = Math.max(1, step);
  const top = Math.ceil(max / unit) * unit;
  const ticks = [];
  for (let v = 0; v <= top; v += unit) ticks.push(v);
  return ticks;
}

function useWidth() {
  const ref = useRef(null);
  const [width, setWidth] = useState(0);
  useEffect(() => {
    const el = ref.current;
    if (!el) return undefined;
    const observer = new ResizeObserver(([entry]) => setWidth(entry.contentRect.width));
    observer.observe(el);
    return () => observer.disconnect();
  }, []);
  return [ref, width];
}

/** Column path: square at the baseline, 4px rounded at the data end. */
function columnPath(x, y, w, h) {
  const r = Math.min(4, w / 2, h);
  return `M${x},${y + h} V${y + r} Q${x},${y} ${x + r},${y} H${x + w - r} Q${x + w},${y} ${x + w},${y + r} V${y + h} Z`;
}

/**
 * Column chart over time. data: [{ label, fullLabel, value }].
 * Only the highest column is labelled; the axis and the tooltip carry the rest.
 */
export function ColumnChart({ data, height = 180, valueName = 'Count' }) {
  const [ref, width] = useWidth();
  const [hover, setHover] = useState(null);
  const margin = { top: 18, right: 8, bottom: 24, left: 34 };
  const max = Math.max(0, ...data.map((d) => d.value));
  const ticks = niceTicks(max);
  const top = ticks[ticks.length - 1];
  const plotW = Math.max(0, width - margin.left - margin.right);
  const plotH = height - margin.top - margin.bottom;
  const band = data.length ? plotW / data.length : 0;
  const barW = Math.max(2, Math.min(24, band * 0.6));
  const y = (v) => margin.top + plotH - (v / top) * plotH;
  const peak = data.reduce((best, d, i) => (d.value > (data[best]?.value ?? -1) ? i : best), 0);
  // Show every month label only when there is room
  const labelEvery = Math.max(1, Math.ceil(28 / Math.max(band, 1)));

  return (
    <div ref={ref} className="chart" style={{ height }}>
      {width > 0 && (
        <svg width={width} height={height} role="img"
             aria-label={`${valueName} by month: ${data.map((d) => `${d.fullLabel || d.label} ${d.value}`).join(', ')}`}>
          {ticks.map((t) => (
            <g key={t}>
              <line x1={margin.left} x2={width - margin.right} y1={y(t)} y2={y(t)} stroke={GRID} strokeWidth={1} />
              <text x={margin.left - 6} y={y(t)} dy="0.32em" textAnchor="end" fontSize={11} fill={MUTED}>{fmt(t)}</text>
            </g>
          ))}
          {data.map((d, i) => {
            const cx = margin.left + band * i + band / 2;
            const h = top ? (d.value / top) * plotH : 0;
            return (
              <g key={d.label + i}>
                {d.value > 0 && (
                  <path d={columnPath(cx - barW / 2, y(d.value), barW, h)} fill={ACCENT}
                        opacity={hover === null || hover === i ? 1 : 0.55} />
                )}
                {i === peak && d.value > 0 && (
                  <text x={cx} y={y(d.value) - 5} textAnchor="middle" fontSize={11} fontWeight={600} fill={TEXT}>{fmt(d.value)}</text>
                )}
                {i % labelEvery === 0 && (
                  <text x={cx} y={height - 6} textAnchor="middle" fontSize={11} fill={MUTED}>{d.label}</text>
                )}
                {/* Hit target: the whole band, taller than the mark */}
                <rect x={margin.left + band * i} y={margin.top} width={band} height={plotH} fill="transparent"
                      onMouseEnter={() => setHover(i)} onMouseLeave={() => setHover(null)} />
              </g>
            );
          })}
        </svg>
      )}
      {hover !== null && data[hover] && (
        <div className="chart-tooltip" style={{
          left: Math.min(Math.max(margin.left + band * hover + band / 2, 60), width - 60),
          top: y(data[hover].value) - 8,
        }}>
          <div className="chart-tooltip-title">{data[hover].fullLabel || data[hover].label}</div>
          <div><strong>{fmt(data[hover].value)}</strong> {valueName.toLowerCase()}</div>
        </div>
      )}
    </div>
  );
}

/** Horizontal bars with the name on the left and the value at the tip. data: [{ label, value, hint? }] */
export function BarList({ data, emptyText = 'Nothing to show.' }) {
  const max = Math.max(0, ...data.map((d) => d.value));
  if (!data.length) return <p className="text-muted mb-0">{emptyText}</p>;
  return (
    <ul className="bar-list">
      {data.map((d) => (
        <li key={d.label} title={d.hint ? `${d.label}: ${fmt(d.value)} (${d.hint})` : `${d.label}: ${fmt(d.value)}`}>
          <span className="bar-list-label">{d.label}</span>
          <span className="bar-list-track">
            <span className="bar-list-bar" style={{ width: max ? `${(d.value / max) * 100}%` : 0 }} />
            <span className="bar-list-value">{fmt(d.value)}</span>
          </span>
        </li>
      ))}
    </ul>
  );
}
