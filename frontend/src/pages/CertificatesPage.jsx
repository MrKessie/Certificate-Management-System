import { useCallback, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import Swal from 'sweetalert2';
import { useAuth } from '../auth';
import { api } from '../api/endpoints';
import { del, postForm } from '../api/client';
import { alertError, alertSuccess, confirmDelete, formatDate, useFetch } from '../utils';
import { extractCertificateDetails } from '../pdfExtract';
import DataTable from '../components/DataTable';
import Drawer from '../components/Drawer';
import { escapeHtml, useLookups } from '../components/EntityPage';
import { Card, Field, IconButton, PageHeader, StatTiles, SubmitButton } from '../components/ui';
import CertificateStatusDrawer from '../components/CertificateStatusDrawer';
import SelectInput from '../components/SelectInput';
import { certificateStatuses, CertificateStatusBadge, statusLabel } from '../certificateStatus';

const graduateClasses = ['First Class', 'Second Class Upper', 'Second Class Lower', 'Third Class', 'Pass'];

const emptyForm = {
  certificateId: '', studentId: '', studentName: '', programme: '', academicYear: '', department: '', graduateClass: '',
};

const sameText = (a, b) => a.replace(/\s+/g, ' ').trim().toLowerCase() === b.replace(/\s+/g, ' ').trim().toLowerCase();

// The filter value for the three stages before a certificate is ready
const IN_PROGRESS = 'IN_PROGRESS';
const matchesStatus = (filter) => (r) => (filter === IN_PROGRESS
  ? ['REQUESTED', 'PRINTED', 'SIGNED'].includes(r.status)
  : r.status === filter);

export default function CertificatesPage() {
  const { user } = useAuth();
  const { data: rows, loading, error, reload } = useFetch(api.certificate.list);
  const [lookups] = useLookups({
    programmes: api.programme.options,
    departments: api.department.options,
    academicYears: api.academicYear.options,
  });
  const [drawer, setDrawer] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [file, setFile] = useState(null);
  const [autofill, setAutofill] = useState('');
  const [busy, setBusy] = useState(false);
  const [importFile, setImportFile] = useState(null);
  const [zipFile, setZipFile] = useState(null);
  const [replaceExisting, setReplaceExisting] = useState(false);
  const [statusFor, setStatusFor] = useState(null);
  const [statusFilter, setStatusFilter] = useState('');
  const base = user.isAdmin ? '/admin' : '/client';

  const close = useCallback(() => setDrawer(null), []);
  const set = (name) => (e) => setForm((f) => ({ ...f, [name]: e.target.value }));

  const openAdd = () => { setForm(emptyForm); setFile(null); setAutofill(''); setDrawer('add'); };

  const onFile = async (e) => {
    const chosen = e.target.files[0] || null;
    setFile(chosen);
    setAutofill('');
    if (!chosen) return;
    if (chosen.type !== 'application/pdf') {
      setAutofill('Please choose a PDF file.');
      return;
    }
    try {
      const found = await extractCertificateDetails(chosen);
      const programme = found.programme && lookups.programmes.find((p) => sameText(p.programmeName, found.programme));
      const department = found.department && lookups.departments.find((d) => sameText(d.departmentName, found.department));
      setForm((f) => ({
        ...f,
        studentName: found.studentName || f.studentName,
        graduateClass: found.graduateClass || f.graduateClass,
        programme: programme ? String(programme.programmeId) : f.programme,
        department: department ? String(department.departmentId) : f.department,
      }));
      const filled = [found.studentName && 'name', found.graduateClass && 'class', programme && 'programme', department && 'department']
        .filter(Boolean);
      setAutofill(filled.length ? `Filled in from the PDF: ${filled.join(', ')}. Please check them.` : '');
    } catch {
      setAutofill('Could not read text from this PDF. Fill in the details by hand.');
    }
  };

  const submitAdd = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const result = await postForm(api.certificate.add, { ...form, certificateFile: file });
      close();
      reload();
      alertSuccess('Certificate added', result?.message);
    } catch (err) {
      alertError('Could not add the certificate', err.message);
    } finally {
      setBusy(false);
    }
  };

  const submitImport = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const results = (await postForm(api.certificate.import, { file: importFile })) || [];
      close();
      reload();
      const ok = results.filter((r) => r.status === 'success').length;
      Swal.fire({
        icon: ok === results.length ? 'success' : 'info',
        title: 'Import finished',
        html: `<p class="mb-2">Imported ${ok} of ${results.length} row(s).</p>
          <ul class="text-start small mb-0" style="max-height:240px;overflow:auto">${
          results.map((r) => `<li class="${r.status === 'success' ? '' : 'text-danger'}">${escapeHtml(r.message)}</li>`).join('')}</ul>`,
        confirmButtonColor: '#7571f9',
      });
    } catch (err) {
      alertError('Import failed', err.message);
    } finally {
      setBusy(false);
    }
  };

  const submitZip = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const results = (await postForm(api.certificate.bulkUpload, { file: zipFile, replaceExisting })) || [];
      close();
      reload();
      const count = (o) => results.filter((r) => r.outcome === o).length;
      const added = count('created');
      const replaced = count('replaced');
      const problems = results.filter((r) => r.outcome === 'error' || r.outcome === 'skipped');
      Swal.fire({
        icon: problems.length ? 'info' : 'success',
        title: 'Upload finished',
        html: `<p class="mb-2">Added ${added}${replaced ? `, replaced ${replaced}` : ''} of ${results.length} PDF(s).</p>${
          problems.length ? `<p class="mb-1">Not added:</p><ul class="text-start small mb-0" style="max-height:240px;overflow:auto">${
            problems.map((r) => `<li><strong>${escapeHtml(r.file)}</strong>: ${escapeHtml(r.message)}</li>`).join('')}</ul>` : ''}${
          results.some((r) => r.outcome === 'created' && /class not found/.test(r.message))
            ? '<p class="small text-muted mt-2 mb-0">Some PDFs did not show the class of degree; those certificates have no class yet.</p>' : ''}`,
        confirmButtonColor: '#7571f9',
      });
    } catch (err) {
      alertError('Upload failed', err.message);
    } finally {
      setBusy(false);
    }
  };

  const remove = async (row) => {
    if (!(await confirmDelete(`Certificate ${row.certificateId}`))) return;
    try {
      await del(api.certificate.remove(row.certificateId));
      reload();
      alertSuccess('Certificate deleted');
    } catch (err) {
      alertError('Could not delete', err.message);
    }
  };

  const columns = useMemo(() => [
    { key: 'certificateId', label: 'Certificate ID' },
    {
      key: 'studentId', label: 'Student ID', value: (r) => r.studentId?.studentId ?? '',
      render: (r) => r.studentId ? <Link to={`${base}/students/${r.studentId.studentId}`}>{r.studentId.studentId}</Link> : '',
    },
    { key: 'studentName', label: 'Student Name' },
    { key: 'programme', label: 'Programme', value: (r) => r.programme?.programmeName ?? '' },
    { key: 'department', label: 'Department', value: (r) => r.department?.departmentName ?? '' },
    { key: 'academicYear', label: 'Academic Year', value: (r) => r.academicYear?.academicYear ?? '' },
    { key: 'graduateClass', label: 'Class' },
    {
      key: 'status', label: 'Status', value: (r) => statusLabel(r.status),
      render: (r) => <CertificateStatusBadge status={r.status} />,
    },
    { key: 'verificationCode', label: 'Code', render: (r) => <code className="text-nowrap">{r.verificationCode}</code> },
    { key: 'dateAdded', label: 'Date Added', render: (r) => formatDate(r.dateAdded) },
    {
      key: '_actions', label: 'Action', sortable: false, value: () => '',
      render: (r) => (
        <div className="d-flex gap-1">
          <IconButton icon="bi-arrow-left-right" label="Change status" variant="outline-primary" onClick={() => setStatusFor(r)} />
          <a className="btn btn-sm btn-outline-secondary icon-btn" href={api.certificate.file(r.certificateId)}
             target="_blank" rel="noreferrer" title="View PDF" aria-label="View PDF">
            <i className="bi bi-file-earmark-pdf" />
          </a>
          <a className="btn btn-sm btn-outline-secondary icon-btn" href={api.certificate.printCopy(r.certificateId)}
             target="_blank" rel="noreferrer" title="Print copy with QR code" aria-label="Print copy with QR code">
            <i className="bi bi-qr-code" />
          </a>
          {user.isAdmin && <IconButton icon="bi-trash" label="Delete" variant="outline-danger" onClick={() => remove(r)} />}
        </div>
      ),
    },
    // eslint-disable-next-line react-hooks/exhaustive-deps
  ], [user.isAdmin, base]);

  const shownRows = useMemo(
    () => (statusFilter ? (rows || []).filter(matchesStatus(statusFilter)) : rows),
    [rows, statusFilter],
  );
  const countOf = (filter) => (rows || []).filter(matchesStatus(filter)).length;
  const statusOptions = [{ value: '', label: 'All statuses' },
    { value: IN_PROGRESS, label: `Being prepared (${countOf(IN_PROGRESS)})` },
    ...certificateStatuses.map((s) => ({ value: s.value, label: `${s.label} (${countOf(s.value)})` }))];

  // Summary tiles; clicking one filters the table (clicking it again shows everything)
  const total = rows?.length || 0;
  const share = (n) => (total ? `${Math.round((n / total) * 100)}% of all certificates` : null);
  const monthStart = new Date(new Date().getFullYear(), new Date().getMonth(), 1);
  const addedThisMonth = (rows || []).filter((r) => r.dateAdded && new Date(r.dateAdded) >= monthStart).length;
  const toggle = (value) => () => setStatusFilter((f) => (f === value ? '' : value));
  const stats = [
    { label: 'All certificates', value: total, icon: 'bi-file-earmark-pdf', note: `${addedThisMonth.toLocaleString()} added this month`,
      onClick: () => setStatusFilter(''), active: !statusFilter },
    { label: 'Being prepared', value: countOf(IN_PROGRESS), icon: 'bi-hourglass-split', tone: 'info',
      note: 'Requested, printed or signed', onClick: toggle(IN_PROGRESS), active: statusFilter === IN_PROGRESS },
    { label: 'Ready for collection', value: countOf('READY'), icon: 'bi-bell', tone: 'warning',
      note: share(countOf('READY')), onClick: toggle('READY'), active: statusFilter === 'READY' },
    { label: 'Collected', value: countOf('COLLECTED'), icon: 'bi-check2-circle', tone: 'success',
      note: share(countOf('COLLECTED')), onClick: toggle('COLLECTED'), active: statusFilter === 'COLLECTED' },
  ];

  const options = {
    programmes: lookups.programmes.map((p) => ({ value: String(p.programmeId), label: p.programmeName })),
    departments: lookups.departments.map((d) => ({ value: String(d.departmentId), label: d.departmentName })),
    academicYears: lookups.academicYears.map((a) => ({ value: String(a.id), label: a.academicYear })),
  };

  return (
    <>
      <PageHeader
        title="Certificates"
        trail={['Certificates', 'All certificates']}
        actions={(
          <>
            <button type="button" className="btn btn-outline-primary" onClick={() => { setZipFile(null); setReplaceExisting(false); setDrawer('zip'); }}>
              <i className="bi bi-file-earmark-zip me-2" />Upload PDFs (zip)
            </button>
            <button type="button" className="btn btn-outline-primary" onClick={() => { setImportFile(null); setDrawer('import'); }}>
              <i className="bi bi-upload me-2" />Import from Excel
            </button>
            <button type="button" className="btn btn-primary" onClick={openAdd}>
              <i className="bi bi-plus-lg me-2" />Add Certificate
            </button>
          </>
        )}
      />

      {!error && <StatTiles stats={stats} loading={loading} />}

      <Card title="All Certificates" actions={(
        <div className="status-filter">
          <SelectInput inputId="status-filter" ariaLabel="Show certificates with status" size="sm" searchable={false}
                       options={statusOptions} value={statusFilter} onChange={setStatusFilter} />
        </div>
      )}>
        <DataTable columns={columns} rows={shownRows} rowKey={(r) => r.certificateId} loading={loading} error={error}
                   defaultSort={{ key: 'dateAdded', dir: 'desc' }}
                   emptyText="No certificates yet. Add one or import a spreadsheet." />
      </Card>

      <Drawer show={drawer === 'add'} onClose={close} title="Add Certificate" size="lg">
        <form onSubmit={submitAdd}>
          <Field id="certificateFile" label="Certificate PDF" type="file" accept="application/pdf" onChange={onFile} required
                 hint={autofill || 'Choose the PDF first: the name, class, programme and department are read from it where possible.'} />
          <div className="row">
            <div className="col-md-6"><Field id="certificateId" label="Certificate ID" type="number" min={1} value={form.certificateId} onChange={set('certificateId')} required /></div>
            <div className="col-md-6"><Field id="studentId" label="Student ID" type="number" min={1} value={form.studentId} onChange={set('studentId')} required /></div>
            <div className="col-md-6"><Field id="studentName" label="Student Name" value={form.studentName} onChange={set('studentName')} required /></div>
            <div className="col-md-6">
              <Field id="graduateClass" label="Class" list="graduateClassList" placeholder="e.g. First Class"
                     value={form.graduateClass} onChange={set('graduateClass')} required />
              <datalist id="graduateClassList">{graduateClasses.map((c) => <option key={c} value={c} />)}</datalist>
            </div>
            <div className="col-md-6"><Field id="programme" label="Programme" type="select" options={options.programmes} value={form.programme} onChange={set('programme')} required /></div>
            <div className="col-md-6"><Field id="department" label="Department" type="select" options={options.departments} value={form.department} onChange={set('department')} required /></div>
            <div className="col-md-6"><Field id="academicYear" label="Academic Year" type="select" options={options.academicYears} value={form.academicYear} onChange={set('academicYear')} required /></div>
          </div>
          <div className="drawer-actions">
            <button type="button" className="btn btn-light" onClick={close}>Cancel</button>
            <SubmitButton busy={busy}>Save Certificate</SubmitButton>
          </div>
        </form>
      </Drawer>

      <Drawer show={drawer === 'zip'} onClose={close} title="Upload certificate PDFs">
        <form onSubmit={submitZip}>
          <Field id="certificateZip" label="Zip file of PDFs" type="file" accept=".zip,application/zip"
                 onChange={(e) => setZipFile(e.target.files[0] || null)} required
                 hint="Name each PDF after the student ID, e.g. 9040011234.pdf (anything after the ID is ignored: 9040011234 - Ama Mensah.pdf)." />
          <p className="small text-muted">Each certificate takes its programme, department and academic year from the student
            record, gets the next free certificate ID, and its class is read from the PDF where possible.</p>
          <div className="form-check mb-3">
            <input id="replaceExisting" type="checkbox" className="form-check-input" checked={replaceExisting}
                   onChange={(e) => setReplaceExisting(e.target.checked)} />
            <label htmlFor="replaceExisting" className="form-check-label">
              Replace the PDF of students who already have a certificate
            </label>
            <div className="form-text">Otherwise those files are skipped.</div>
          </div>
          <div className="drawer-actions">
            <button type="button" className="btn btn-light" onClick={close}>Cancel</button>
            <SubmitButton busy={busy}>Upload</SubmitButton>
          </div>
        </form>
      </Drawer>

      <CertificateStatusDrawer certificate={statusFor} onClose={() => setStatusFor(null)} onChanged={reload} />

      <Drawer show={drawer === 'import'} onClose={close} title="Import Certificates">
        <form onSubmit={submitImport}>
          <Field id="certificateImportFile" label="Excel file (.xlsx or .xls)" type="file" accept=".xlsx,.xls"
                 onChange={(e) => setImportFile(e.target.files[0] || null)} required
                 hint="Columns: A certificate ID, B student ID, C student name, D programme ID, E academic year ID, F department ID, G class, H PDF file path. The first row is a header and is skipped." />
          <div className="drawer-actions">
            <button type="button" className="btn btn-light" onClick={close}>Cancel</button>
            <SubmitButton busy={busy}>Import</SubmitButton>
          </div>
        </form>
      </Drawer>
    </>
  );
}
