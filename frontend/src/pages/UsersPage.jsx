import Swal from 'sweetalert2';
import EntityPage from '../components/EntityPage';
import { IconButton } from '../components/ui';
import { api } from '../api/endpoints';
import { postForm } from '../api/client';
import { alertError, alertSuccess, formatDate } from '../utils';
import { passwordProblem } from './PasswordPages';

const roleLabels = { ROLE_ADMIN: 'Administrator', ROLE_CLIENT: 'Client' };
const genderLabels = { MALE: 'Male', FEMALE: 'Female' };
const toOptions = (labels) => () => Object.entries(labels).map(([value, label]) => ({ value, label }));
const brand = '#7571f9';

async function resetPassword(row, refresh) {
  const { value: password } = await Swal.fire({
    title: `Reset password of ${row.fullName}`,
    html: '<p class="small mb-0">Give the user this temporary password. They must choose their own when they next sign in. This also unlocks the account.</p>',
    input: 'text',
    inputLabel: 'Temporary password',
    inputAttributes: { autocomplete: 'off', maxlength: 72 },
    showCancelButton: true,
    confirmButtonText: 'Set password',
    confirmButtonColor: brand,
    inputValidator: (value) => passwordProblem(value || '') || undefined,
  });
  if (!password) return;
  try {
    const result = await postForm(api.user.resetPassword(row.userId), { temporaryPassword: password });
    refresh();
    alertSuccess('Password reset', result.message);
  } catch (err) {
    alertError('Could not reset the password', err.message);
  }
}

async function simpleAction(url, title, refresh) {
  try {
    const result = await postForm(url, {});
    refresh();
    alertSuccess(title, result.message);
  } catch (err) {
    alertError('Could not do that', err.message);
  }
}

async function turnOffTwoFactor(row, refresh) {
  const result = await Swal.fire({
    icon: 'warning',
    title: 'Turn off two-factor sign-in?',
    text: `${row.fullName} will be able to sign in with their password alone until they set it up again. Do this only if they lost their phone.`,
    showCancelButton: true,
    confirmButtonText: 'Turn it off',
    confirmButtonColor: '#dc3545',
  });
  if (result.isConfirmed) await simpleAction(api.user.disableTwoFactor(row.userId), 'Two-factor sign-in is off', refresh);
}

const isLocked = (r) => r.lockedUntil && new Date(r.lockedUntil) > new Date();

const users = {
  title: 'Users',
  entity: 'User',
  listUrl: api.user.list,
  addUrl: api.user.add,
  removeUrl: api.user.remove,
  idOf: (r) => r.userId,
  labelOf: (r) => r.fullName,
  defaultSort: { key: 'fullName', dir: 'asc' },
  fields: [
    { name: 'userId', label: 'User ID', type: 'number', hint: 'Used to sign in.' },
    { name: 'fullName', label: 'Full Name' },
    { name: 'username', label: 'Username' },
    { name: 'gender', label: 'Gender', type: 'select', options: toOptions(genderLabels) },
    { name: 'role', label: 'Role', type: 'select', options: toOptions(roleLabels) },
    { name: 'email', label: 'Email (optional)', type: 'email', required: false, maxLength: 120, hint: 'For password-reset links.' },
    { name: 'password', label: 'Temporary password', type: 'password', hint: 'At least 8 characters with a letter and a number. The user must change it at first sign-in.' },
  ],
  toAddParams: (v) => {
    const problem = passwordProblem(v.password);
    if (problem) throw new Error(problem.replace('new password', 'password'));
    return v;
  },
  columns: [
    { key: 'userId', label: 'User ID' },
    { key: 'fullName', label: 'Full Name' },
    { key: 'username', label: 'Username' },
    { key: 'email', label: 'Email' },
    { key: 'role', label: 'Role', value: (r) => roleLabels[r.role] ?? r.role },
    {
      key: 'security', label: 'Security', sortable: false,
      value: (r) => [isLocked(r) && 'locked', r.twoFactorEnabled && '2FA', r.mustChangePassword && 'temporary password'].filter(Boolean).join(' '),
      render: (r) => (
        <div className="d-flex flex-wrap gap-1">
          {isLocked(r) && <span className="badge text-bg-danger" title={`Locked until ${formatDate(r.lockedUntil)}`}><i className="bi bi-lock me-1" />Locked</span>}
          {r.twoFactorEnabled && <span className="badge text-bg-success"><i className="bi bi-shield-check me-1" />2FA</span>}
          {r.mustChangePassword && <span className="badge text-bg-warning">Temporary password</span>}
        </div>
      ),
    },
    { key: 'dateAdded', label: 'Date Added', render: (r) => formatDate(r.dateAdded) },
  ],
  stats: (rows) => {
    const locked = rows.filter(isLocked).length;
    const twoFactor = rows.filter((r) => r.twoFactorEnabled).length;
    const temporary = rows.filter((r) => r.mustChangePassword).length;
    return [
      { label: 'Users', value: rows.length, icon: 'bi-people',
        note: `${rows.filter((r) => r.role === 'ROLE_ADMIN').length} admin, ${rows.filter((r) => r.role === 'ROLE_CLIENT').length} client` },
      { label: 'Two-factor sign-in on', value: twoFactor, icon: 'bi-shield-check', tone: 'success',
        note: rows.length ? `${Math.round((twoFactor / rows.length) * 100)}% of users` : null },
      { label: 'Temporary passwords', value: temporary, icon: 'bi-key', tone: temporary ? 'warning' : 'success',
        note: temporary ? 'Not signed in since it was set' : 'Everyone has chosen a password' },
      { label: 'Locked accounts', value: locked, icon: 'bi-lock', tone: locked ? 'danger' : 'success',
        note: locked ? 'Unlock them from the table' : 'None locked' },
    ];
  },
  extraActions: (row, refresh) => (
    <>
      <IconButton icon="bi-key" label="Reset password" variant="outline-primary" onClick={() => resetPassword(row, refresh)} />
      {isLocked(row) && <IconButton icon="bi-unlock" label="Unlock" variant="outline-warning"
                                    onClick={() => simpleAction(api.user.unlock(row.userId), 'Unlocked', refresh)} />}
      {row.twoFactorEnabled && <IconButton icon="bi-shield-x" label="Turn off two-factor sign-in" variant="outline-secondary"
                                           onClick={() => turnOffTwoFactor(row, refresh)} />}
    </>
  ),
  edit: null,
};

export default function UsersPage() {
  return <EntityPage config={users} />;
}
