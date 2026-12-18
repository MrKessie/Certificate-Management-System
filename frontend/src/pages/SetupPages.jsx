import { Link } from 'react-router-dom';
import EntityPage from '../components/EntityPage';
import { api } from '../api/endpoints';
import { formatDate } from '../utils';

// Option builders for the dropdowns
const facultyOptions = (l) => l.faculties.map((f) => ({ value: String(f.facultyId), label: f.facultyName }));
const departmentOptions = (l, v) => l.departments
  .filter((d) => !v.faculty || String(d.faculty?.facultyId) === String(v.faculty))
  .map((d) => ({ value: String(d.departmentId), label: d.departmentName }));
const programmeOptions = (l, v) => l.programmes
  .filter((p) => !v.department || String(p.department?.departmentId) === String(v.department))
  .map((p) => ({ value: String(p.programmeId), label: p.programmeName }));
const academicYearOptions = (l) => l.academicYears.map((a) => ({ value: String(a.id), label: a.academicYear }));

const dateColumn = { key: 'dateAdded', label: 'Date Added', render: (r) => formatDate(r.dateAdded) };

const academicYears = {
  title: 'Academic Years',
  entity: 'Academic Year',
  listUrl: api.academicYear.list,
  addUrl: api.academicYear.add,
  importUrl: api.academicYear.import,
  importNotAddedKey: 'notAddedAcademicYears',
  importHint: 'Column A: academic year (e.g. 2023/2024). The first row is a header and is skipped.',
  removeUrl: api.academicYear.remove,
  idOf: (r) => r.id,
  labelOf: (r) => r.academicYear,
  defaultSort: { key: 'academicYear', dir: 'desc' },
  fields: [{ name: 'academicYear', label: 'Academic Year', placeholder: 'e.g. 2023/2024', wide: true }],
  columns: [
    { key: 'id', label: 'ID' },
    { key: 'academicYear', label: 'Academic Year' },
    dateColumn,
  ],
  edit: {
    url: api.academicYear.update,
    toValues: (r) => ({ id: r.id, academicYear: r.academicYear }),
    toBody: (v) => ({ id: Number(v.id), academicYear: v.academicYear }),
  },
};

const faculties = {
  title: 'Faculties',
  entity: 'Faculty',
  listUrl: api.faculty.list,
  addUrl: api.faculty.add,
  importUrl: api.faculty.import,
  importNotAddedKey: 'notAddedFaculties',
  importHint: 'Columns: A faculty ID, B faculty name. The first row is a header and is skipped.',
  removeUrl: api.faculty.remove,
  idOf: (r) => r.facultyId,
  labelOf: (r) => r.facultyName,
  idField: 'facultyId',
  defaultSort: { key: 'facultyName', dir: 'asc' },
  fields: [
    { name: 'facultyId', label: 'Faculty ID', type: 'number' },
    { name: 'facultyName', label: 'Faculty Name' },
  ],
  columns: [
    { key: 'facultyId', label: 'Faculty ID' },
    { key: 'facultyName', label: 'Faculty Name' },
    dateColumn,
  ],
  edit: {
    url: api.faculty.update,
    toValues: (r) => ({ facultyId: r.facultyId, facultyName: r.facultyName }),
    toBody: (v) => ({ facultyId: Number(v.facultyId), facultyName: v.facultyName }),
  },
};

const departments = {
  title: 'Departments',
  entity: 'Department',
  listUrl: api.department.list,
  lookups: { faculties: api.faculty.options },
  addUrl: api.department.add,
  importUrl: api.department.import,
  importNotAddedKey: 'notAddedDepartments',
  importHint: 'Columns: A department ID, B department name, C faculty ID. The first row is a header and is skipped.',
  removeUrl: api.department.remove,
  idOf: (r) => r.departmentId,
  labelOf: (r) => r.departmentName,
  idField: 'departmentId',
  defaultSort: { key: 'departmentName', dir: 'asc' },
  fields: [
    { name: 'departmentId', label: 'Department ID', type: 'number' },
    { name: 'departmentName', label: 'Department Name' },
    { name: 'faculty', label: 'Faculty', type: 'select', options: facultyOptions, wide: true },
  ],
  columns: [
    { key: 'departmentId', label: 'Department ID' },
    { key: 'departmentName', label: 'Department Name' },
    { key: 'faculty', label: 'Faculty', value: (r) => r.faculty?.facultyName ?? '' },
    dateColumn,
  ],
  edit: {
    url: api.department.update,
    toValues: (r) => ({
      departmentId: r.departmentId, departmentName: r.departmentName, faculty: String(r.faculty?.facultyId ?? ''),
    }),
    toBody: (v) => ({
      departmentId: Number(v.departmentId), departmentName: v.departmentName, faculty: { facultyId: Number(v.faculty) },
    }),
  },
};

const programmes = {
  title: 'Programmes',
  entity: 'Programme',
  listUrl: api.programme.list,
  lookups: { faculties: api.faculty.options, departments: api.department.options },
  addUrl: api.programme.add,
  importUrl: api.programme.import,
  importNotAddedKey: 'notAddedProgrammes',
  importHint: 'Columns: A programme ID, B programme name, C faculty ID, D department ID. The first row is a header and is skipped.',
  removeUrl: api.programme.remove,
  idOf: (r) => r.programmeId,
  labelOf: (r) => r.programmeName,
  idField: 'programmeId',
  defaultSort: { key: 'programmeName', dir: 'asc' },
  fields: [
    { name: 'programmeId', label: 'Programme ID', type: 'number' },
    { name: 'programmeName', label: 'Programme Name' },
    { name: 'faculty', label: 'Faculty', type: 'select', options: facultyOptions, resets: ['department'] },
    { name: 'department', label: 'Department', type: 'select', options: departmentOptions },
  ],
  columns: [
    { key: 'programmeId', label: 'Programme ID' },
    { key: 'programmeName', label: 'Programme Name' },
    { key: 'faculty', label: 'Faculty', value: (r) => r.faculty?.facultyName ?? '' },
    { key: 'department', label: 'Department', value: (r) => r.department?.departmentName ?? '' },
    dateColumn,
  ],
  edit: {
    url: api.programme.update,
    toValues: (r) => ({
      programmeId: r.programmeId,
      programmeName: r.programmeName,
      faculty: String(r.faculty?.facultyId ?? ''),
      department: String(r.department?.departmentId ?? ''),
    }),
    toBody: (v) => ({
      programmeId: Number(v.programmeId),
      programmeName: v.programmeName,
      faculty: { facultyId: Number(v.faculty) },
      department: { departmentId: Number(v.department) },
    }),
  },
};

const students = {
  title: 'Students',
  entity: 'Student',
  listUrl: api.student.list,
  lookups: {
    faculties: api.faculty.options,
    departments: api.department.options,
    programmes: api.programme.options,
    academicYears: api.academicYear.options,
  },
  addUrl: api.student.add,
  importUrl: api.student.import,
  importNotAddedKey: 'notAddedStudents',
  importHint: 'Columns: A student ID, B name, C academic year ID, D faculty ID, E department ID, F programme ID, and optionally G email, H phone. The first row is a header and is skipped.',
  removeUrl: api.student.remove,
  idOf: (r) => r.studentId,
  labelOf: (r) => r.studentName,
  defaultSort: { key: 'studentName', dir: 'asc' },
  fields: [
    { name: 'studentId', label: 'Student ID', type: 'number' },
    { name: 'studentName', label: 'Student Name' },
    { name: 'academicYear', label: 'Academic Year', type: 'select', options: academicYearOptions },
    { name: 'faculty', label: 'Faculty', type: 'select', options: facultyOptions, resets: ['department', 'programme'] },
    { name: 'department', label: 'Department', type: 'select', options: departmentOptions, resets: ['programme'] },
    { name: 'programme', label: 'Programme', type: 'select', options: programmeOptions },
    { name: 'email', label: 'Email (optional)', type: 'email', required: false, maxLength: 120, hint: 'For “certificate ready” messages.' },
    { name: 'phone', label: 'Phone (optional)', type: 'tel', required: false, maxLength: 30, hint: 'For SMS.' },
  ],
  columns: [
    {
      key: 'studentId', label: 'Student ID',
      render: (r) => <Link to={`/admin/students/${r.studentId}`} title="Open the student’s profile">{r.studentId}</Link>,
    },
    { key: 'studentName', label: 'Name' },
    { key: 'academicYear', label: 'Academic Year', value: (r) => r.academicYear?.academicYear ?? '' },
    { key: 'faculty', label: 'Faculty', value: (r) => r.faculty?.facultyName ?? '' },
    { key: 'department', label: 'Department', value: (r) => r.department?.departmentName ?? '' },
    { key: 'programme', label: 'Programme', value: (r) => r.programme?.programmeName ?? '' },
  ],
  edit: null, // the API has no update endpoint for students
};

export const AcademicYearsPage = () => <EntityPage key="ay" config={academicYears} />;
export const FacultiesPage = () => <EntityPage key="fac" config={faculties} />;
export const DepartmentsPage = () => <EntityPage key="dep" config={departments} />;
export const ProgrammesPage = () => <EntityPage key="prog" config={programmes} />;
export const StudentsPage = () => <EntityPage key="stu" config={students} />;
