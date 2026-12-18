// Every URL the frontend calls, in one place.
const SETUP = '/certificate-management-system';

export const api = {
  userInfo: '/info/user-info',
  dashboardStats: '/info/dashboard-stats',
  login: '/perform_login',
  logout: '/logout',

  faculty: {
    list: `${SETUP}/faculty/all`,
    options: `${SETUP}/faculty/all/faculties`,
    add: `${SETUP}/faculty/add`,
    import: `${SETUP}/faculty/import-faculties`,
    update: `${SETUP}/faculty/update`,
    remove: (id) => `${SETUP}/faculty/delete/${encodeURIComponent(id)}`,
  },
  department: {
    list: `${SETUP}/department/all`,
    options: `${SETUP}/department/all/departments`,
    add: `${SETUP}/department/add`,
    import: `${SETUP}/department/import-departments`,
    update: `${SETUP}/department/update`,
    remove: (id) => `${SETUP}/department/delete/${encodeURIComponent(id)}`,
  },
  programme: {
    list: `${SETUP}/programme/all`,
    options: `${SETUP}/programme/all/programmes`,
    add: `${SETUP}/programme/add`,
    import: `${SETUP}/programme/import-programmes`,
    update: `${SETUP}/programme/update`,
    remove: (id) => `${SETUP}/programme/delete/${encodeURIComponent(id)}`,
  },
  academicYear: {
    list: `${SETUP}/academic-year/all`,
    options: `${SETUP}/academic-year/all/academic-years`,
    add: `${SETUP}/academic-year/add`,
    import: `${SETUP}/academic-year/import-academic-years`,
    update: `${SETUP}/academic-year/update`,
    remove: (id) => `${SETUP}/academic-year/delete/${encodeURIComponent(id)}`,
  },
  student: {
    list: `${SETUP}/student/all`,
    add: `${SETUP}/student/add`,
    import: `${SETUP}/student/import-students`,
    remove: (id) => `${SETUP}/student/delete/${encodeURIComponent(id)}`,
  },
  user: {
    list: `${SETUP}/user/all`,
    add: '/register/user',
    remove: (id) => `${SETUP}/user/delete/${encodeURIComponent(id)}`,
  },
  certificate: {
    list: '/certificate/all',
    add: '/certificate/add',
    import: '/certificate/import',
    file: (id) => `/certificate/file/${encodeURIComponent(id)}`,
    remove: (id) => `/certificate/delete/${encodeURIComponent(id)}`,
  },
  issue: {
    list: '/certificate-issue/all',
    single: (studentId) => `/certificate-issue/student/${encodeURIComponent(studentId)}`,
    bulk: '/certificate-issue/bulk',
    remove: (id) => `/certificate-issue/delete/${encodeURIComponent(id)}`,
  },
  verify: {
    list: '/certificate-verify/all',
    single: (studentId) => `/certificate-verify/student/${encodeURIComponent(studentId)}`,
    bulk: '/certificate-verify/bulk',
    remove: (id) => `/certificate-verify/delete/${encodeURIComponent(id)}`,
  },
  activity: {
    list: '/user-activity/all',
    exportPdf: (from, to) =>
      `/user-activity/export-user-activities?fromDate=${encodeURIComponent(from)}&toDate=${encodeURIComponent(to)}`,
  },
};
