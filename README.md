# Certificate-Management-System

This is a system for managing certificates for graduate students.

---

## 📖 Table of Contents
- [About](#-about)
- [Features](#-features)
- [Tech stack](#-tech-stack)
- [Installation](#️-installation)
- [Usage](#-usage)
- [Configuration](#️-configuration)
  - [Restoring a backup](#restoring-a-backup)
  - [Automatic checks](#automatic-checks)

---

## 📌 About
Most educational institutions still rely on the traditional methods for managing certificates. Certificate Management System is a Spring Boot project. It is a system that allows educational institutions to manage the issuance of certificates to students who have completed school. 

---

## ✨ Features
- ✅ Role-based access (administrators and clients)
- ✅ Certificate upload, one at a time or many at once (a zip of PDFs named by student ID)
- ✅ Online verification: every certificate has a code and a QR code; employers check it at `/verify` without signing in
- ✅ Status tracking (requested → printed → signed → ready for collection → collected), with email and SMS to the student when it is ready
- ✅ Student profile: details, certificates, status history, collections, verifications and messages on one page
- ✅ Issuing and verifying certificates, singly or from a spreadsheet
- ✅ Dashboard with totals, a 12-month trend chart and certificates by status
- ✅ Charts on the statistics, user activity, online checks, issue and verify pages
- ✅ Summary cards at the top of every setup and certificate page (the certificate cards also filter the table by status)
- ✅ Statistics report for any date range, with an Excel export
- ✅ Account security: first-login password change, password reset by email, lockout after failed sign-ins, optional two-factor sign-in for administrators
- ✅ Nightly backups of the database and the certificate PDFs
- ✅ User activity tracking

---

## 🧰 Tech stack
| Part | Built with |
|---|---|
| Backend | Java 22, Spring Boot 3 (Web, Security, Data JPA, Mail), PostgreSQL, Apache POI (Excel), PDFBox, ZXing (QR codes) |
| Frontend | React 19, Vite, React Router, Bootstrap 5, react-select, ApexCharts (`react-apexcharts`), SweetAlert2, PDF.js |
| Tests and CI | JUnit 5, Spring Boot Test, GitHub Actions |

---

## 🛠️ Installation
The backend is Spring Boot (Java) with PostgreSQL; the frontend is a React app (Vite, `.jsx`) in `frontend/`.

Requirements: JDK 22+, PostgreSQL, and Node.js 20+ (only for working on the frontend).

```bash
git clone https://github.com/MrKessie/Certificate-Management-System.git
cd Certificate-Management-System
```

1. Create the database (`CREATE DATABASE cms;`) and give the app its password, either as the `DB_PASSWORD`
   environment variable or in a file `config/application.properties` in the project folder (git-ignored):
   ```properties
   spring.datasource.password=your-password
   ```
   Never put the password in `src/main/resources/application.properties`: that file is committed.
2. Build the frontend once, so Spring Boot can serve it:
   ```bash
   cd frontend && npm install && npm run build
   ```
   This writes the app to `src/main/resources/static/app/` (not committed).
3. Run the backend from your IDE, or with `./mvnw spring-boot:run`, and open http://localhost:8080.

`./mvnw package` builds the frontend too (it downloads its own Node). Add `-DskipFrontend` to skip that step.

### Working on the frontend
Run the backend on port 8080, then:
```bash
cd frontend
npm run dev
```
Open http://localhost:5173. Vite reloads the page as you edit and forwards API calls to the backend.

---

## 🛠️ Usage
- Sign in at http://localhost:8080. New users get a temporary password from an administrator and choose their own at first sign-in.
- **Dashboard** shows the totals, certificates added and collected over the last 12 months (switch to *Show table* for the numbers)
  and how many certificates are at each status.
- **Setup** pages (academic years, faculties, departments, programmes, students, users) open with summary cards, such as the largest
  faculty, departments without programmes, students still awaiting a certificate, or locked user accounts.
- **Certificates**: the cards at the top count certificates being prepared, ready for collection and collected; click one to show only
  those certificates (click it again to show all). Add a PDF, or upload a zip of PDFs named after the student IDs. Move each certificate through its statuses with the ⇄ button;
  marking it *ready for collection* emails and texts the student. The QR button opens a print copy with the verification QR code and code.
- **Issue / Verify Certificate** show this month's and today's totals and a chart of the last 12 months above the records.
- **Find a student** with the search box at the top to see everything about them.
- **Employers** open `/verify` (or scan the QR code) and type the code to see the certificate details.
- **Reports → Statistics** shows activity by month, certificates by status, pending collections by faculty and the organisations that
  verified most, for any date range; *Export to Excel* downloads it all.
- **Reports → Online Checks** charts lookups per day (found and not found) and lists every lookup on the public page.
- **Reports → User Activity** charts actions per day and the most common actions; export a date range to PDF.
- **System → Backups** lists the nightly backups and makes one on demand.

---

## ⚙️ Configuration
Everything is optional except the database password. Set these as environment variables (or the matching property in
`config/application.properties`):

| Variable | What it does | Default |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection | `jdbc:postgresql://localhost:5433/cms`, `postgres`, none |
| `CMS_PUBLIC_URL` | The public address of the site, used in QR codes, emails and SMS | `http://localhost:8080` |
| `CMS_CERTIFICATES_DIR` | Folder for certificate PDFs. Choose one the web server does **not** publish | `C:/xampp/htdocs/certificates` |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `CMS_MAIL_FROM` | Email for reset links and "certificate ready" messages. Email is off until the host is set | off |
| `CMS_SMS_URL_TEMPLATE` | SMS gateway send URL with `{to}` and `{message}` placeholders, e.g. `https://sms.example.com/send?key=KEY&to={to}&msg={message}` | off |
| `CMS_BACKUP_DIR`, `CMS_BACKUP_CRON`, `CMS_BACKUP_KEEP` | Where backups go, when they run (Spring cron) and how many to keep | `backups`, `0 0 2 * * *` (2 a.m.), `14` |
| `CMS_BACKUP_PG_DUMP` | Full path of `pg_dump`, if it is not on the PATH (on Windows the newest PostgreSQL install is found automatically) | found automatically |
| `COOKIE_SECURE` | Set to `true` when the site is served over HTTPS | `false` |

Messages that cannot be sent (no address on record, or email/SMS not set up) are recorded as *skipped* on the student's profile.

### Restoring a backup
A backup is one zip with `database.sql` (from `pg_dump`) and a `certificates/` folder.
1. Stop the app and unzip the backup.
2. `createdb cms_restored` and `psql -d cms_restored -f database.sql`.
3. Copy `certificates/*` into the certificates folder.
4. Point `DB_URL` at the restored database and start the app.

### Automatic checks
`.github/workflows/ci.yml` builds the app and runs every test (against a throw-away PostgreSQL) on each push and pull request.
Run the same locally with `./mvnw verify`.
