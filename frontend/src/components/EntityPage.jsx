import { useCallback, useEffect, useMemo, useState } from 'react';
import Swal from 'sweetalert2';
import { useAuth } from '../auth';
import { del, postForm, putJson, request } from '../api/client';
import { alertError, alertSuccess, confirmDelete, useFetch } from '../utils';
import DataTable from './DataTable';
import Drawer from './Drawer';
import { Card, Field, IconButton, PageHeader, StatTiles, SubmitButton } from './ui';

/** Loads several option lists at once: { name: url } -> { name: [] }. */
export function useLookups(urls) {
  const key = JSON.stringify(urls);
  const [lookups, setLookups] = useState(() => Object.fromEntries(Object.keys(urls).map((k) => [k, []])));

  const reload = useCallback(async () => {
    const entries = await Promise.all(Object.entries(JSON.parse(key)).map(async ([name, url]) => {
      try { return [name, (await request(url)) || []]; } catch { return [name, []]; }
    }));
    setLookups(Object.fromEntries(entries));
  }, [key]);

  useEffect(() => { reload(); }, [reload]);
  return [lookups, reload];
}

/**
 * Form fields from a field list.
 * field: { name, label, type, required, readOnly, placeholder, hint, options?(lookups, values) -> [{value,label}] }
 * When a select's value changes, fields listed in its `resets` are cleared (for dependent dropdowns).
 */
export function EntityFields({ fields, values, setValues, lookups, idPrefix, twoColumns = false }) {
  const fieldMap = useMemo(() => Object.fromEntries(fields.map((f) => [f.name, f])), [fields]);
  const update = (name, value) => setValues((v) => {
    const next = { ...v, [name]: value };
    (fieldMap[name].resets || []).forEach((n) => { next[n] = ''; });
    return next;
  });

  return (
    <div className="row">
      {fields.map((f) => (
        <div key={f.name} className={f.wide || !twoColumns ? 'col-12' : 'col-md-6'}>
          <Field
            id={`${idPrefix}-${f.name}`}
            label={f.label}
            type={f.type || 'text'}
            options={f.options ? f.options(lookups, values) : undefined}
            value={values[f.name] ?? ''}
            onChange={(e) => update(f.name, e.target.value)}
            required={f.required !== false}
            readOnly={f.readOnly}
            placeholder={f.placeholder}
            hint={f.hint}
            min={f.type === 'number' ? 1 : undefined}
            maxLength={f.maxLength}
          />
        </div>
      ))}
    </div>
  );
}

const emptyValues = (fields) => Object.fromEntries(fields.map((f) => [f.name, '']));

/** Excel import form; shows the added count and the rows that were skipped. */
export function ImportDrawer({ show, onClose, title, url, hint, notAddedKey, onDone }) {
  const [file, setFile] = useState(null);
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const result = await postForm(url, { file });
      const skipped = Object.entries(result?.[notAddedKey] || {});
      onClose();
      setFile(null);
      onDone();
      const list = skipped.length
        ? `<p class="mb-2">Skipped ${skipped.length}:</p><ul class="text-start small mb-0" style="max-height:240px;overflow:auto">${
          skipped.map(([id, reason]) => `<li><strong>${escapeHtml(id)}</strong>: ${escapeHtml(reason)}</li>`).join('')}</ul>`
        : '';
      Swal.fire({
        icon: skipped.length ? 'info' : 'success',
        title: 'Import finished',
        html: `<p class="mb-2">Added ${result?.addedCount ?? 0} record(s).</p>${list}`,
        confirmButtonColor: '#7571f9',
      });
    } catch (err) {
      alertError('Import failed', err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Drawer show={show} onClose={onClose} title={title}>
      <form onSubmit={submit}>
        <Field id="import-file" label="Excel file (.xlsx or .xls)" type="file" accept=".xlsx,.xls"
               onChange={(e) => setFile(e.target.files[0] || null)} required hint={hint} />
        <div className="drawer-actions">
          <button type="button" className="btn btn-light" onClick={onClose}>Cancel</button>
          <SubmitButton busy={busy}>Import</SubmitButton>
        </div>
      </form>
    </Drawer>
  );
}

export function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

/**
 * A complete setup page: table, add form, Excel import, edit form and delete.
 * See SetupPages.jsx for the configurations.
 */
export default function EntityPage({ config }) {
  const { user } = useAuth();
  const { data: rows, loading, error, reload } = useFetch(config.listUrl);
  const [lookups, reloadLookups] = useLookups(config.lookups || {});
  // Extra lists the stat tiles need (e.g. students, to count them per faculty)
  const [statsData, reloadStatsData] = useLookups(config.statsLookups || {});
  const stats = useMemo(() => (config.stats ? config.stats(rows || [], statsData) : null), [config, rows, statsData]);
  const [drawer, setDrawer] = useState(null); // which drawer is open: 'add' | 'import' | 'edit'
  const [values, setValues] = useState(emptyValues(config.fields));
  const [busy, setBusy] = useState(false);

  const close = useCallback(() => setDrawer(null), []);
  const refresh = () => { reload(); reloadLookups(); reloadStatsData(); };

  const openAdd = () => { setValues(emptyValues(config.fields)); setDrawer('add'); };
  const openEdit = (row) => { setValues(config.edit.toValues(row)); setDrawer('edit'); };

  const submitAdd = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const message = await postForm(config.addUrl, config.toAddParams ? config.toAddParams(values) : values);
      close();
      refresh();
      alertSuccess(`${config.entity} added`, typeof message === 'string' ? message : undefined);
    } catch (err) {
      alertError(`Could not add the ${config.entity.toLowerCase()}`, err.message);
    } finally {
      setBusy(false);
    }
  };

  const submitEdit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const result = await putJson(config.edit.url, config.edit.toBody(values));
      if (result && result.success === false) throw new Error(result.message);
      close();
      refresh();
      alertSuccess(`${config.entity} updated`, result?.message);
    } catch (err) {
      alertError(`Could not update the ${config.entity.toLowerCase()}`, err.message);
    } finally {
      setBusy(false);
    }
  };

  const remove = async (row) => {
    if (!(await confirmDelete(`${config.entity} "${config.labelOf(row)}"`))) return;
    try {
      await del(config.removeUrl(config.idOf(row)));
      refresh();
      alertSuccess(`${config.entity} deleted`);
    } catch (err) {
      alertError('Could not delete', err.message);
    }
  };

  const columns = useMemo(() => [
    ...config.columns,
    ...(user.isAdmin ? [{
      key: '_actions', label: 'Action', sortable: false, value: () => '',
      render: (row) => (
        <div className="d-flex gap-1">
          {config.edit && <IconButton icon="bi-pencil" label="Edit" variant="outline-primary" onClick={() => openEdit(row)} />}
          {config.extraActions?.(row, refresh)}
          <IconButton icon="bi-trash" label="Delete" variant="outline-danger" onClick={() => remove(row)} />
        </div>
      ),
    }] : []),
    // eslint-disable-next-line react-hooks/exhaustive-deps
  ], [config, user.isAdmin]);

  // Long forms get the wide drawer with two columns; short ones the narrow drawer with one
  const wideForm = config.fields.length > 3;

  const editFields = config.edit
    ? config.fields.map((f) => (f.name === config.idField ? { ...f, readOnly: true } : f))
    : [];

  return (
    <>
      <PageHeader
        title={config.title}
        trail={['Setup', config.title]}
        actions={(
          <>
            {config.importUrl && (
              <button type="button" className="btn btn-outline-primary" onClick={() => setDrawer('import')}>
                <i className="bi bi-upload me-2" />Import from Excel
              </button>
            )}
            <button type="button" className="btn btn-primary" onClick={openAdd}>
              <i className="bi bi-plus-lg me-2" />Add {config.entity}
            </button>
          </>
        )}
      />

      {!error && <StatTiles stats={stats} loading={loading} />}

      <Card title={`All ${config.title}`}>
        <DataTable columns={columns} rows={rows} rowKey={config.idOf} loading={loading} error={error}
                   defaultSort={config.defaultSort} emptyText={`No ${config.title.toLowerCase()} yet. Add one or import a spreadsheet.`} />
      </Card>

      <Drawer show={drawer === 'add'} onClose={close} title={`Add ${config.entity}`} size={wideForm ? 'lg' : ''}>
        <form onSubmit={submitAdd}>
          <EntityFields fields={config.fields} values={values} setValues={setValues} lookups={lookups} idPrefix="add" twoColumns={wideForm} />
          <div className="drawer-actions">
            <button type="button" className="btn btn-light" onClick={close}>Cancel</button>
            <SubmitButton busy={busy}>Save {config.entity}</SubmitButton>
          </div>
        </form>
      </Drawer>

      {config.edit && (
        <Drawer show={drawer === 'edit'} onClose={close} title={`Edit ${config.entity}`} size={wideForm ? 'lg' : ''}>
          <form onSubmit={submitEdit}>
            <EntityFields fields={editFields} values={values} setValues={setValues} lookups={lookups} idPrefix="edit" twoColumns={wideForm} />
            <div className="drawer-actions">
              <button type="button" className="btn btn-light" onClick={close}>Cancel</button>
              <SubmitButton busy={busy}>Save changes</SubmitButton>
            </div>
          </form>
        </Drawer>
      )}

      {config.importUrl && (
        <ImportDrawer show={drawer === 'import'} onClose={close} title={`Import ${config.title}`}
                     url={config.importUrl} hint={config.importHint} notAddedKey={config.importNotAddedKey}
                     onDone={refresh} />
      )}
    </>
  );
}
