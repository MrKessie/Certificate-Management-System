import { useState } from 'react';
import { postForm, request } from '../api/client';
import { api } from '../api/endpoints';
import { alertError, alertSuccess, downloadResponse, formatDate, useFetch } from '../utils';
import { Card, PageHeader } from '../components/ui';

const size = (bytes) => (bytes >= 1024 ** 3 ? `${(bytes / 1024 ** 3).toFixed(1)} GB`
  : bytes >= 1024 ** 2 ? `${(bytes / 1024 ** 2).toFixed(1)} MB` : `${Math.max(1, Math.round(bytes / 1024))} KB`);

export default function BackupsPage() {
  const { data, loading, error, reload } = useFetch(api.backups.list, null);
  const [running, setRunning] = useState(false);

  const run = async () => {
    setRunning(true);
    try {
      const result = await postForm(api.backups.run, {});
      reload();
      alertSuccess('Backup made', result.message);
    } catch (err) {
      reload();
      alertError('Backup failed', err.message);
    } finally {
      setRunning(false);
    }
  };

  const download = async (name) => {
    try {
      await downloadResponse(await request(api.backups.download(name), { raw: true }), name);
    } catch (err) {
      alertError('Download failed', err.message);
    }
  };

  return (
    <>
      <PageHeader
        title="Backups"
        trail={['System', 'Backups']}
        actions={(
          <button type="button" className="btn btn-primary" onClick={run} disabled={running}>
            {running ? <span className="spinner-border spinner-border-sm me-2" /> : <i className="bi bi-database-add me-2" />}
            Back up now
          </button>
        )}
      />
      {error && <div className="alert alert-warning">Could not load the backups: {error.message}</div>}
      {data?.lastError && (
        <div className="alert alert-danger"><strong>The last backup failed</strong> ({formatDate(data.lastAttempt)}): {data.lastError}</div>
      )}
      <Card title="Backup files">
        <p className="text-muted small">
          Each backup is one zip with the whole database (<code>database.sql</code>) and every certificate PDF. A backup is made
          automatically every night; the newest {data?.keep ?? 14} are kept in <code>{data?.directory}</code>. Download them
          now and then and keep a copy on another computer or drive: a backup on the same disk does not survive a disk failure.
        </p>
        {loading && !data ? <span className="spinner-border text-primary" role="status" aria-label="Loading" /> : (
          data?.backups.length ? (
            <div className="table-responsive">
              <table className="table align-middle mb-0">
                <thead><tr><th>Made</th><th>File</th><th className="text-end">Size</th><th>Action</th></tr></thead>
                <tbody>
                  {data.backups.map((b) => (
                    <tr key={b.name}>
                      <td>{formatDate(b.created)}</td>
                      <td><code>{b.name}</code></td>
                      <td className="text-end">{size(b.size)}</td>
                      <td><button type="button" className="btn btn-sm btn-outline-primary" onClick={() => download(b.name)}>
                        <i className="bi bi-download me-1" />Download</button></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : <p className="mb-0">No backups yet. Use <strong>Back up now</strong> to make the first one.</p>
        )}
      </Card>
      <Card title="Restoring a backup">
        <ol className="mb-0 small">
          <li>Stop the application.</li>
          <li>Unzip the backup.</li>
          <li>Create an empty database and load the dump: <code>createdb cms_restored</code>, then <code>psql -d cms_restored -f database.sql</code>.</li>
          <li>Copy the files in <code>certificates/</code> back into the certificates folder.</li>
          <li>Point the application at the restored database (<code>DB_URL</code>) and start it.</li>
        </ol>
      </Card>
    </>
  );
}
