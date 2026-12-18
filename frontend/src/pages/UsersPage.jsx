import EntityPage from '../components/EntityPage';
import { api } from '../api/endpoints';
import { formatDate } from '../utils';

const roleLabels = { ROLE_ADMIN: 'Administrator', ROLE_CLIENT: 'Client' };
const genderLabels = { MALE: 'Male', FEMALE: 'Female' };
const toOptions = (labels) => () => Object.entries(labels).map(([value, label]) => ({ value, label }));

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
    { name: 'password', label: 'Password', type: 'password', hint: 'At least 8 characters.' },
  ],
  toAddParams: (v) => {
    if (v.password.length < 8) throw new Error('The password must be at least 8 characters.');
    return v;
  },
  columns: [
    { key: 'userId', label: 'User ID' },
    { key: 'fullName', label: 'Full Name' },
    { key: 'username', label: 'Username' },
    { key: 'gender', label: 'Gender', value: (r) => genderLabels[r.gender] ?? r.gender },
    { key: 'role', label: 'Role', value: (r) => roleLabels[r.role] ?? r.role },
    { key: 'dateAdded', label: 'Date Added', render: (r) => formatDate(r.dateAdded) },
  ],
  edit: null,
};

export default function UsersPage() {
  return <EntityPage config={users} />;
}
