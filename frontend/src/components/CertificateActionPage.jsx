import { useMemo, useRef, useState } from 'react';
import { useAuth } from '../auth';
import { del, postForm } from '../api/client';
import { alertError, alertSuccess, confirmDelete, useFetch } from '../utils';
import DataTable from './DataTable';
import SignaturePad from './SignaturePad';
import { escapeHtml } from './EntityPage';
import { Card, Field, IconButton, PageHeader, StatTiles, StatusBadge, SubmitButton } from './ui';
import Chart, { countBy, lastMonths } from './Chart';

/** Records per month over the last 12 months (config.chart: { title, unit, dateOf }). */
function MonthlyChart({ chart, rows }) {
  const months = useMemo(() => lastMonths(12), []);
  const counts = useMemo(() => countBy(months, rows, chart.dateOf), [months, rows, chart]);
  const total = counts.reduce((a, b) => a + b, 0);
  return (
    <Card title={chart.title} actions={<span className="text-muted small">{total.toLocaleString()} in 12 months</span>}>
      <Chart series={[{ name: chart.name, data: counts }]} categories={months.map((m) => m.label)} height={240}
             unit={chart.unit} ariaLabel={`${chart.title}, per month`} />
    </Card>
  );
}

/**
 * Shared page for issuing and verifying certificates: the single form with a signature,
 * the bulk Excel upload with its results, and the table of saved records underneath.
 */
export default function CertificateActionPage({ config }) {
  const { user } = useAuth();
  const records = useFetch(config.listUrl);
  const [mode, setMode] = useState('single');

  return (
    <>
      <PageHeader title={config.title} trail={['Certificates', config.title]} />

      {!records.error && config.stats && (
        <StatTiles stats={config.stats(records.data || [], user)} loading={records.loading} />
      )}

      {mode === 'single'
        ? <SingleForm config={config} onSaved={records.reload} onSwitch={() => setMode('bulk')} />
        : <BulkForm config={config} onSaved={records.reload} onSwitch={() => setMode('single')} />}

      {config.chart && records.data?.length > 0 && <MonthlyChart chart={config.chart} rows={records.data} />}

      <RecordsTable config={config} records={records} isAdmin={user.isAdmin} />
    </>
  );
}

const name = (value, key) => (value && typeof value === 'object' ? value[key] : value) ?? '';

function SingleForm({ config, onSaved, onSwitch }) {
  const empty = Object.fromEntries(config.fields.map((f) => [f.name, '']));
  const [studentId, setStudentId] = useState('');
  const [values, setValues] = useState(empty);
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const signature = useRef(null);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setResult(null);
    if (signature.current.isEmpty()) {
      setError('Please add a signature before submitting.');
      return;
    }
    setBusy(true);
    try {
      const data = await postForm(config.singleUrl(studentId.trim()), {
        studentId: studentId.trim(), ...values, signature: signature.current.toBase64(),
      });
      if (!data?.success) {
        setError(data?.message || `Could not ${config.verb.toLowerCase()} the certificate.`);
        return;
      }
      setResult({ ...data, studentId: studentId.trim() });
      setStudentId('');
      setValues(empty);
      signature.current.clear();
      onSaved();
    } catch (err) {
      setError(err.status === 400 || err.status === 404
        ? 'No student was found with that ID.'
        : err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Card
      title={config.title}
      actions={<button type="button" className="btn btn-outline-primary" onClick={onSwitch}><i className="bi bi-file-earmark-spreadsheet me-2" />{config.bulkLabel}</button>}
    >
      <form onSubmit={submit}>
        <div className="row g-4">
          <div className="col-lg-6">
            <Field id="studentId" label="Student ID" inputMode="numeric" placeholder="Enter Student ID"
                   value={studentId} onChange={(e) => setStudentId(e.target.value)} required />
            {config.fields.map((f) => (
              <Field key={f.name} id={f.name} label={f.label} placeholder={`Enter ${f.label}`}
                     value={values[f.name]} onChange={(e) => setValues((v) => ({ ...v, [f.name]: e.target.value }))} required />
            ))}
            <SubmitButton busy={busy}>{config.verb} Certificate</SubmitButton>
          </div>
          <div className="col-lg-6">
            <div className="form-label">{config.signatureLabel}</div>
            <SignaturePad ref={signature} height={200} />
            <button type="button" className="btn btn-sm btn-outline-danger mt-2" onClick={() => signature.current.clear()}>
              <i className="bi bi-eraser me-1" />Clear signature
            </button>
          </div>
        </div>
      </form>

      {error && <div className="alert alert-danger mt-4 mb-0" role="alert">{error}</div>}

      {result && (
        <div className="alert alert-success mt-4 mb-0" role="status">
          <h3 className="h6 mb-3"><i className="bi bi-check-circle me-2" />{result.message}</h3>
          <dl className="result-list">
            <dt>Student ID</dt><dd>{result.studentId}</dd>
            <dt>Name</dt><dd>{result.name}</dd>
            <dt>Programme</dt><dd>{name(result.programme, 'programmeName')}</dd>
            <dt>Department</dt><dd>{name(result.department, 'departmentName')}</dd>
            <dt>Academic Year</dt><dd>{name(result.academicYear, 'academicYear')}</dd>
            <dt>Class</dt><dd>{result.classHonours}</dd>
          </dl>
          {result.viewLink && (
            <a className="btn btn-success btn-sm mt-3" href={result.viewLink} target="_blank" rel="noreferrer">
              <i className="bi bi-file-earmark-pdf me-1" />View certificate
            </a>
          )}
        </div>
      )}
    </Card>
  );
}

function BulkForm({ config, onSaved, onSwitch }) {
  const [file, setFile] = useState(null);
  const [busy, setBusy] = useState(false);
  const [results, setResults] = useState(null);
  const [error, setError] = useState('');
  const [printing, setPrinting] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    setResults(null);
    try {
      const data = await postForm(config.bulkUrl, { file });
      setResults(data || []);
      onSaved();
    } catch (err) {
      setError(err.status === 400
        ? 'The spreadsheet could not be read. Check that the columns match the layout above.'
        : err.message);
    } finally {
      setBusy(false);
    }
  };

  const found = (results || []).filter((r) => r.exists);

  const printList = () => {
    const win = window.open('', '_blank');
    if (!win) { alertError('Pop-up blocked', 'Allow pop-ups for this site to print the list.'); return; }
    const rows = found.map((r) => `<tr><td>${escapeHtml(r.studentId)}</td><td>${escapeHtml(r.name)}</td><td>${escapeHtml(r.programme)}</td>
      <td>${escapeHtml(r.department)}</td><td>${escapeHtml(r.academicYear)}</td><td>${escapeHtml(r.classHonours)}</td></tr>`).join('');
    win.document.write(`<!DOCTYPE html><html><head><title>${escapeHtml(config.printTitle)}</title>
      <style>body{font-family:Arial,sans-serif;margin:24px}h1{font-size:20px}table{border-collapse:collapse;width:100%}
      th,td{border:1px solid #999;padding:6px 8px;text-align:left;font-size:13px}th{background:#eee}</style></head>
      <body><h1>${escapeHtml(config.printTitle)}</h1><p>${new Date().toLocaleString()}</p>
      <table><thead><tr><th>Student ID</th><th>Name</th><th>Programme</th><th>Department</th><th>Academic Year</th><th>Class</th></tr></thead>
      <tbody>${rows}</tbody></table></body></html>`);
    win.document.close();
    win.focus();
    win.print();
  };

  // Prints each found certificate PDF in turn through a hidden frame
  const printPdfs = async () => {
    setPrinting(true);
    for (const r of found) {
      // eslint-disable-next-line no-await-in-loop
      await new Promise((resolve) => {
        const frame = document.createElement('iframe');
        frame.style.display = 'none';
        frame.src = r.viewLink;
        frame.onload = () => {
          setTimeout(() => {
            try { frame.contentWindow.print(); } catch { window.open(r.viewLink, '_blank'); }
            setTimeout(() => { frame.remove(); resolve(); }, 1500);
          }, 500);
        };
        document.body.appendChild(frame);
      });
    }
    setPrinting(false);
  };

  return (
    <>
      <Card
        title={config.bulkLabel}
        actions={<button type="button" className="btn btn-outline-primary" onClick={onSwitch}><i className="bi bi-person me-2" />{config.singleLabel}</button>}
      >
        <p className="text-muted small">{config.bulkHint} Records are saved under your account.</p>
        <form onSubmit={submit} className="row g-3 align-items-end">
          <div className="col-md-8">
            <Field id="bulkFile" label="Excel file (.xlsx or .xls)" type="file" accept=".xlsx,.xls" className=""
                   onChange={(e) => setFile(e.target.files[0] || null)} required />
          </div>
          <div className="col-md-4">
            <SubmitButton busy={busy} className="btn btn-primary w-100">{config.verb} Certificates</SubmitButton>
          </div>
        </form>
        {error && <div className="alert alert-danger mt-4 mb-0" role="alert">{error}</div>}
      </Card>

      {results && (
        <Card
          title="Bulk results"
          actions={found.length > 0 && (
            <>
              <button type="button" className="btn btn-outline-success" onClick={printList}><i className="bi bi-printer me-2" />Print list</button>
              <button type="button" className="btn btn-outline-primary" onClick={printPdfs} disabled={printing}>
                {printing ? <span className="spinner-border spinner-border-sm me-2" /> : <i className="bi bi-file-earmark-pdf me-2" />}
                Print certificates
              </button>
            </>
          )}
        >
          <p className="mb-3">{found.length} of {results.length} row(s) matched a certificate.</p>
          <DataTable
            rows={results}
            rowKey={(r) => `${r.studentId}-${r.exists}`}
            columns={[
              { key: 'studentId', label: 'Student ID' },
              { key: 'exists', label: 'Status', value: (r) => (r.exists ? 'Found' : 'Not found'), render: (r) => <StatusBadge ok={r.exists}>{r.exists ? 'Found' : 'Not found'}</StatusBadge> },
              { key: 'name', label: 'Name', value: (r) => r.name ?? r.message ?? '' },
              { key: 'programme', label: 'Programme', value: (r) => r.programme ?? '' },
              { key: 'department', label: 'Department', value: (r) => r.department ?? '' },
              { key: 'academicYear', label: 'Academic Year', value: (r) => r.academicYear ?? '' },
              { key: 'classHonours', label: 'Class', value: (r) => r.classHonours ?? '' },
              {
                key: '_view', label: 'Action', sortable: false, value: () => '',
                render: (r) => r.viewLink && (
                  <a className="btn btn-sm btn-outline-primary icon-btn" href={r.viewLink} target="_blank" rel="noreferrer" title="View PDF" aria-label="View PDF">
                    <i className="bi bi-file-earmark-pdf" />
                  </a>
                ),
              },
            ]}
          />
        </Card>
      )}
    </>
  );
}

function RecordsTable({ config, records, isAdmin }) {
  const remove = async (row) => {
    const id = config.idOf(row);
    if (!(await confirmDelete(`${config.recordName} ${id}`))) return;
    try {
      await del(config.removeUrl(id));
      records.reload();
      alertSuccess(`${config.recordName} deleted`);
    } catch (err) {
      alertError('Could not delete', err.message);
    }
  };

  const columns = useMemo(() => [
    ...config.columns,
    ...(isAdmin ? [{
      key: '_actions', label: 'Action', sortable: false, value: () => '',
      render: (row) => <IconButton icon="bi-trash" label="Delete" variant="outline-danger" onClick={() => remove(row)} />,
    }] : []),
    // eslint-disable-next-line react-hooks/exhaustive-deps
  ], [config, isAdmin]);

  return (
    <Card title={config.recordsTitle}>
      <DataTable columns={columns} rows={records.data} rowKey={config.idOf} loading={records.loading} error={records.error}
                 defaultSort={config.defaultSort} emptyText={config.emptyText} />
    </Card>
  );
}
