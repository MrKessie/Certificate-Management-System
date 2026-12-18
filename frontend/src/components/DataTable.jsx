import { useMemo, useState } from 'react';
import SelectInput from './SelectInput';

/**
 * Client-side table with search, column sorting and paging.
 *
 * columns: [{ key, label, value?(row) -> sortable/searchable value, render?(row) -> node, sortable? }]
 */
export default function DataTable({
  columns, rows, rowKey, loading = false, error = null, emptyText = 'No records yet.',
  defaultSort = null, pageSizes = [10, 25, 50, 100],
}) {
  const [query, setQuery] = useState('');
  const [sort, setSort] = useState(defaultSort); // { key, dir: 'asc' | 'desc' }
  const [pageSize, setPageSize] = useState(pageSizes[0]);
  const [page, setPage] = useState(0);

  const valueOf = (col, row) => (col.value ? col.value(row) : row[col.key]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return rows;
    return rows.filter((row) =>
      columns.some((col) => {
        const v = valueOf(col, row);
        return v !== null && v !== undefined && String(v).toLowerCase().includes(q);
      }));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [rows, query, columns]);

  const sorted = useMemo(() => {
    if (!sort) return filtered;
    const col = columns.find((c) => c.key === sort.key);
    if (!col) return filtered;
    const dir = sort.dir === 'desc' ? -1 : 1;
    return [...filtered].sort((a, b) => {
      const x = valueOf(col, a);
      const y = valueOf(col, b);
      if (x === y) return 0;
      if (x === null || x === undefined || x === '') return 1;
      if (y === null || y === undefined || y === '') return -1;
      if (typeof x === 'number' && typeof y === 'number') return (x - y) * dir;
      return String(x).localeCompare(String(y), undefined, { numeric: true, sensitivity: 'base' }) * dir;
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filtered, sort, columns]);

  const pageCount = Math.max(1, Math.ceil(sorted.length / pageSize));
  const current = Math.min(page, pageCount - 1);
  const visible = sorted.slice(current * pageSize, current * pageSize + pageSize);

  const toggleSort = (col) => {
    if (col.sortable === false) return;
    setSort((s) => (s?.key === col.key
      ? { key: col.key, dir: s.dir === 'asc' ? 'desc' : 'asc' }
      : { key: col.key, dir: 'asc' }));
  };

  const from = sorted.length === 0 ? 0 : current * pageSize + 1;
  const to = Math.min(sorted.length, (current + 1) * pageSize);

  return (
    <div className="data-table">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div className="d-flex align-items-center gap-2 text-muted small">
          Show
          <div className="page-size-select">
            <SelectInput
              ariaLabel="Entries per page"
              size="sm"
              searchable={false}
              options={pageSizes.map((n) => ({ value: n, label: String(n) }))}
              value={pageSize}
              onChange={(value) => { setPageSize(Number(value)); setPage(0); }}
            />
          </div>
          entries
        </div>
        <div className="search-box">
          <i className="bi bi-search" />
          <input type="search" className="form-control form-control-sm" placeholder="Search…"
                 value={query} onChange={(e) => { setQuery(e.target.value); setPage(0); }} />
        </div>
      </div>

      <div className="table-responsive">
        <table className="table table-hover align-middle mb-0">
          <thead>
          <tr>
            {columns.map((col) => {
              const active = sort?.key === col.key;
              const icon = !active ? 'bi-arrow-down-up' : sort.dir === 'asc' ? 'bi-sort-up' : 'bi-sort-down';
              return (
                <th key={col.key} scope="col" className={col.sortable === false ? '' : 'sortable'}
                    onClick={() => toggleSort(col)} aria-sort={active ? (sort.dir === 'asc' ? 'ascending' : 'descending') : 'none'}>
                  {col.label}
                  {col.sortable !== false && <i className={`bi ${icon} sort-icon ${active ? 'active' : ''}`} />}
                </th>
              );
            })}
          </tr>
          </thead>
          <tbody>
          {loading && rows.length === 0 && (
            <tr><td colSpan={columns.length} className="text-center text-muted py-4">
              <span className="spinner-border spinner-border-sm me-2" />Loading…
            </td></tr>
          )}
          {error && (
            <tr><td colSpan={columns.length} className="text-center text-danger py-4">
              {error.message || 'Could not load the records.'}
            </td></tr>
          )}
          {!loading && !error && visible.length === 0 && (
            <tr><td colSpan={columns.length} className="text-center text-muted py-4">
              {query ? 'No matching records.' : emptyText}
            </td></tr>
          )}
          {visible.map((row, i) => (
            <tr key={rowKey ? rowKey(row) : i}>
              {columns.map((col) => (
                <td key={col.key} className={col.className}>{col.render ? col.render(row) : valueOf(col, row)}</td>
              ))}
            </tr>
          ))}
          </tbody>
        </table>
      </div>

      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mt-3 small text-muted">
        <span>Showing {from} to {to} of {sorted.length} entries{query && ` (filtered from ${rows.length})`}</span>
        <nav aria-label="Table pages">
          <ul className="pagination pagination-sm mb-0">
            <li className={`page-item ${current === 0 ? 'disabled' : ''}`}>
              <button className="page-link" onClick={() => setPage(current - 1)}>Previous</button>
            </li>
            {pageNumbers(current, pageCount).map((n, i) => (n === '…'
              ? <li key={`gap${i}`} className="page-item disabled"><span className="page-link">…</span></li>
              : (
                <li key={n} className={`page-item ${n === current ? 'active' : ''}`}>
                  <button className="page-link" onClick={() => setPage(n)}>{n + 1}</button>
                </li>
              )))}
            <li className={`page-item ${current >= pageCount - 1 ? 'disabled' : ''}`}>
              <button className="page-link" onClick={() => setPage(current + 1)}>Next</button>
            </li>
          </ul>
        </nav>
      </div>
    </div>
  );
}

function pageNumbers(current, count) {
  if (count <= 7) return Array.from({ length: count }, (_, i) => i);
  const pages = new Set([0, count - 1, current - 1, current, current + 1]);
  const sorted = [...pages].filter((n) => n >= 0 && n < count).sort((a, b) => a - b);
  const out = [];
  sorted.forEach((n, i) => {
    if (i > 0 && n - sorted[i - 1] > 1) out.push('…');
    out.push(n);
  });
  return out;
}
