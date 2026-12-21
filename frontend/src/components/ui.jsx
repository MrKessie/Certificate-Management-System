// Small presentational building blocks shared by the pages.
import SelectInput from './SelectInput';

export function PageHeader({ title, trail = [], actions }) {
  return (
    <div className="page-header">
      <div>
        <h1 className="page-title">{title}</h1>
        {trail.length > 0 && (
          <nav aria-label="breadcrumb">
            <ol className="breadcrumb mb-0">
              {trail.map((t, i) => (
                <li key={t} className={`breadcrumb-item ${i === trail.length - 1 ? 'active' : ''}`}>{t}</li>
              ))}
            </ol>
          </nav>
        )}
      </div>
      {actions && <div className="d-flex flex-wrap gap-2">{actions}</div>}
    </div>
  );
}

export function Card({ title, actions, children, className = '' }) {
  return (
    <section className={`card cms-card ${className}`}>
      <div className="card-body">
        {(title || actions) && (
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
            {title && <h2 className="card-title mb-0">{title}</h2>}
            {actions && <div className="d-flex flex-wrap gap-2">{actions}</div>}
          </div>
        )}
        {children}
      </div>
    </section>
  );
}

/**
 * Text, number, password, date, file or select input with a label.
 * Selects use react-select; onChange still receives { target: { value } } so callers treat every type alike.
 */
export function Field({ label, id, type = 'text', options, placeholder, hint, className = 'mb-3', ...props }) {
  return (
    <div className={className}>
      <label htmlFor={id} className="form-label">{label}</label>
      {type === 'select' ? (
        <SelectInput
          inputId={id}
          options={options}
          value={props.value}
          onChange={(value) => props.onChange?.({ target: { value } })}
          placeholder={placeholder || `Select ${label}`}
          required={props.required}
          disabled={props.disabled || props.readOnly}
        />
      ) : (
        <input id={id} type={type} className="form-control" placeholder={placeholder} {...props} />
      )}
      {hint && <div className="form-text">{hint}</div>}
    </div>
  );
}

export function SubmitButton({ busy, children, className = 'btn btn-primary', ...props }) {
  return (
    <button type="submit" className={className} disabled={busy} {...props}>
      {busy && <span className="spinner-border spinner-border-sm me-2" aria-hidden="true" />}
      {children}
    </button>
  );
}

export function IconButton({ icon, label, variant = 'outline-secondary', ...props }) {
  return (
    <button type="button" className={`btn btn-sm btn-${variant} icon-btn`} title={label} aria-label={label} {...props}>
      <i className={`bi ${icon}`} />
    </button>
  );
}

export function StatusBadge({ ok, children }) {
  return <span className={`badge rounded-pill ${ok ? 'text-bg-success' : 'text-bg-danger'}`}>{children}</span>;
}

/**
 * A row of summary tiles above a page's table.
 * stats: [{ label, value, icon?, note?, tone?: 'accent'|'success'|'warning'|'danger'|'info', onClick?, active? }]
 * Numbers are formatted; text values (e.g. a name) are shown as they are. While loading, values show a placeholder.
 */
export function StatTiles({ stats, loading = false }) {
  if (!stats?.length) return null;
  return (
    <div className="row g-3 mb-4 stat-tiles">
      {stats.map((s) => {
        const value = typeof s.value === 'number' ? s.value.toLocaleString() : (s.value || '—');
        const body = (
          <>
            {s.icon && <span className={`stat-tile-icon tone-${s.tone || 'accent'}`}><i className={`bi ${s.icon}`} /></span>}
            <span className="stat-tile-text">
              <span className="stat-tile-label">{s.label}</span>
              <span className={`stat-tile-value${typeof s.value === 'number' ? '' : ' is-text'}`} title={typeof s.value === 'string' ? s.value : undefined}>
                {loading ? <span className="placeholder col-6 rounded" /> : value}
              </span>
              {s.note && !loading && <span className="stat-tile-note">{s.note}</span>}
            </span>
          </>
        );
        return (
          <div key={s.label} className="col-sm-6 col-xl">
            {s.onClick ? (
              <button type="button" className={`stat-tile stat-tile-button${s.active ? ' active' : ''}`} onClick={s.onClick} aria-pressed={!!s.active}>
                {body}
              </button>
            ) : <div className="stat-tile">{body}</div>}
          </div>
        );
      })}
    </div>
  );
}
