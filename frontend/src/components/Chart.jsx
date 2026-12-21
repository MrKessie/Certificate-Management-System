// ApexCharts with the house style, loaded only when a page shows a chart (the library is large).
//
// Colour: one series uses the brand accent; two series add orange (slot 2 of the reference palette).
// That pair passes the colour-blind checks (ΔE 30.7); orange is light against white, so two-series charts
// always have a legend, a tooltip and a table of the same data on the page.
import { lazy, Suspense, useMemo } from 'react';

const ReactApexChart = lazy(() => import('react-apexcharts'));

export const SERIES_COLORS = ['#7571f9', '#f47230'];
const TEXT = '#3a3f4b';
const MUTED = '#76838f';
const GRID = '#e6e8ef';

const whole = (v) => (v == null ? '' : Math.round(v).toLocaleString());

/**
 * A whole-number value axis: 1, 2 or 5 × 10ⁿ steps, at most 5 of them, so small counts don't print
 * repeated ticks (0 0 1 1). With labels at the bar tips, leaves room past the longest bar.
 */
function valueScale(series, stacked, roomForLabels) {
  const length = Math.max(0, ...series.map((s) => s.data.length));
  let top = 0;
  for (let i = 0; i < length; i++) {
    const values = series.map((s) => Number(s.data[i]) || 0);
    top = Math.max(top, stacked ? values.reduce((a, b) => a + b, 0) : Math.max(...values));
  }
  let step = 1;
  if (top > 5) {
    const raw = top / 5;
    const power = 10 ** Math.floor(Math.log10(raw));
    step = [1, 2, 5, 10].map((m) => m * power).find((v) => v >= raw);
  }
  let max = Math.max(step, Math.ceil(top / step) * step);
  if (roomForLabels && max - top < step * 0.5) max += step;
  return { min: 0, max, tickAmount: Math.round(max / step) };
}

/**
 * type: 'bar' (columns, or bars when horizontal) | 'line' | 'area'
 * series: [{ name, data: number[] }]; categories: labels along the x axis (or down the side when horizontal)
 * valueLabels: print each value at the bar tip (for short horizontal bar lists only)
 */
export default function Chart({
  type = 'bar', series, categories, height = 260, horizontal = false, stacked = false,
  valueLabels = false, unit = '', ariaLabel,
}) {
  const multi = series.length > 1;
  const scale = useMemo(() => valueScale(series, stacked, valueLabels && horizontal), [series, stacked, valueLabels, horizontal]);
  const options = useMemo(() => ({
    chart: {
      type, stacked, toolbar: { show: false }, zoom: { enabled: false }, fontFamily: 'inherit',
      foreColor: MUTED, parentHeightOffset: 0, animations: { enabled: true, speed: 300 },
    },
    colors: SERIES_COLORS.slice(0, series.length),
    plotOptions: {
      bar: {
        horizontal,
        // Thin marks: columns about 24px in a half-width card, 4px rounded at the data end only
        columnWidth: '24px', barHeight: '62%', borderRadius: 4, borderRadiusApplication: 'end',
        borderRadiusWhenStacked: 'last',
        dataLabels: { position: 'top' },
      },
    },
    dataLabels: valueLabels ? {
      enabled: true, formatter: whole, offsetX: horizontal ? 28 : 0, offsetY: horizontal ? 0 : -20,
      style: { colors: [TEXT], fontSize: '12px', fontWeight: 600 },
    } : { enabled: false },
    // 2px of surface between touching marks (stacked segments); 2px lines
    stroke: type === 'bar' ? { show: stacked, width: stacked ? 2 : 0, colors: ['#fff'] } : { width: 2, curve: 'monotoneCubic', lineCap: 'round' },
    fill: type === 'area' ? { type: 'solid', opacity: 0.1 } : { opacity: 1 },
    markers: type === 'bar' ? {} : { size: 0, hover: { size: 5 }, strokeColors: '#fff', strokeWidth: 2 },
    grid: {
      borderColor: GRID, strokeDashArray: 0, padding: { left: 4, right: valueLabels && horizontal ? 36 : 8 },
      xaxis: { lines: { show: horizontal } }, yaxis: { lines: { show: !horizontal } },
    },
    xaxis: {
      categories,
      axisBorder: { show: false }, axisTicks: { show: false },
      labels: { style: { colors: MUTED, fontSize: '11px' }, hideOverlappingLabels: true, trim: false, rotate: 0,
        // Long runs (30 days): label every nth category; the tooltip still names each one
        formatter: horizontal ? whole : (value) => {
          const n = categories?.length || 0;
          const step = n > 14 ? Math.ceil(n / 10) : 1;
          const i = categories?.indexOf(value) ?? -1;
          return step <= 1 || i < 0 || (categories.length - 1 - i) % step === 0 ? value : '';
        } },
      tooltip: { enabled: false },
      ...(horizontal ? scale : {}),
    },
    yaxis: {
      ...(horizontal ? {} : scale),
      labels: { style: { colors: horizontal ? TEXT : MUTED, fontSize: horizontal ? '13px' : '11px' },
        maxWidth: 240, ...(horizontal ? {} : { formatter: whole }) },
    },
    legend: { show: multi, position: 'top', horizontalAlign: 'left', fontSize: '13px', labels: { colors: TEXT },
      markers: { size: 6, shape: 'circle' }, itemMargin: { horizontal: 10 } },
    tooltip: { shared: type !== 'bar' || multi, intersect: false, theme: 'light',
      x: { formatter: (value, opts) => (horizontal ? value : categories?.[opts?.dataPointIndex] ?? value) },
      y: { formatter: (v) => `${whole(v)}${unit ? ` ${unit}` : ''}` } },
    states: { hover: { filter: { type: 'darken', value: 0.9 } } },
    noData: { text: 'No data yet', style: { color: MUTED } },
  }), [type, stacked, horizontal, valueLabels, categories, multi, series.length, unit, scale]);

  return (
    <div className="apex-chart" role="img" aria-label={ariaLabel}>
      <Suspense fallback={<div style={{ height }} className="chart-loading" />}>
        <ReactApexChart type={type} options={options} series={series} height={height} />
      </Suspense>
    </div>
  );
}

// ---------- Counting records over time ----------

const pad = (n) => String(n).padStart(2, '0');
const monthKey = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}`;
const dayKey = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;

/** The last n months, oldest first: [{ key: '2026-12', label: 'Dec' }]; the label shows the year in January. */
export function lastMonths(n = 12) {
  const now = new Date();
  return Array.from({ length: n }, (_, i) => {
    const d = new Date(now.getFullYear(), now.getMonth() - (n - 1 - i), 1);
    const label = d.toLocaleDateString(undefined, d.getMonth() === 0 || i === 0 ? { month: 'short', year: '2-digit' } : { month: 'short' });
    return { key: monthKey(d), label };
  });
}

/** The last n days, oldest first: [{ key: '2026-12-21', label: '21 Dec' }]. */
export function lastDays(n = 30) {
  const now = new Date();
  return Array.from({ length: n }, (_, i) => {
    const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() - (n - 1 - i));
    return { key: dayKey(d), label: d.toLocaleDateString(undefined, { day: 'numeric', month: 'short' }) };
  });
}

/** Counts rows per period. dateOf(row) returns the row's date (string or Date); filter optional. */
export function countBy(periods, rows, dateOf, byDay = false, filter = () => true) {
  const counts = Object.fromEntries(periods.map((p) => [p.key, 0]));
  (rows || []).forEach((row) => {
    if (!filter(row)) return;
    const value = dateOf(row);
    if (!value) return;
    const d = new Date(value);
    if (Number.isNaN(d.getTime())) return;
    const key = byDay ? dayKey(d) : monthKey(d);
    if (key in counts) counts[key] += 1;
  });
  return periods.map((p) => counts[p.key]);
}
