import { useCallback, useMemo, useState } from 'react';
import Swal from 'sweetalert2';
import { useAuth } from '../auth';
import { api } from '../api/endpoints';
import { del, postForm } from '../api/client';
import { alertError, alertSuccess, confirmDelete, formatDate, useFetch } from '../utils';
import { extractCertificateDetails } from '../pdfExtract';
import DataTable from '../components/DataTable';
import Drawer from '../components/Drawer';
import { escapeHtml, useLookups } from '../components/EntityPage';
import { Card, Field, IconButton, PageHeader, SubmitButton } from '../components/ui';

const graduateClasses = ['First Class', 'Second Class Upper', 'Second Class Lower', 'Third Class', 'Pass'];

const emptyForm = {
  certificateId: '', studentId: '', studentName: '', programme: '', academicYear: '', department: '', graduateClass: '',
};

const sameText = (a, b) => a.replace(/\s+/g, ' ').trim().toLowerCase() === b.replace(/\s+/g, ' ').trim().toLowerCase();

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
    { key: 'studentId', label: 'Student ID', value: (r) => r.studentId?.studentId ?? '' },
    { key: 'studentName', label: 'Student Name' },
    { key: 'programme', label: 'Programme', value: (r) => r.programme?.programmeName ?? '' },
    { key: 'department', label: 'Department', value: (r) => r.department?.departmentName ?? '' },
    { key: 'academicYear', label: 'Academic Year', value: (r) => r.academicYear?.academicYear ?? '' },
    { key: 'graduateClass', label: 'Class' },
    { key: 'dateAdded', label: 'Date Added', render: (r) => formatDate(r.dateAdded) },
    {
      key: '_actions', label: 'Action', sortable: false, value: () => '',
      render: (r) => (
        <div className="d-flex gap-1">
          <a className="btn btn-sm btn-outline-primary icon-btn" href={api.certificate.file(r.certificateId)}
             target="_blank" rel="noreferrer" title="View PDF" aria-label="View PDF">
            <i className="bi bi-file-earmark-pdf" />
          </a>
          {user.isAdmin && <IconButton icon="bi-trash" label="Delete" variant="outline-danger" onClick={() => remove(r)} />}
        </div>
      ),
    },
    // eslint-disable-next-line react-hooks/exhaustive-deps
  ], [user.isAdmin]);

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
            <button type="button" className="btn btn-outline-primary" onClick={() => { setImportFile(null); setDrawer('import'); }}>
              <i className="bi bi-upload me-2" />Import from Excel
            </button>
            <button type="button" className="btn btn-primary" onClick={openAdd}>
              <i className="bi bi-plus-lg me-2" />Add Certificate
            </button>
          </>
        )}
      />

      <Card title="All Certificates">
        <DataTable columns={columns} rows={rows} rowKey={(r) => r.certificateId} loading={loading} error={error}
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
