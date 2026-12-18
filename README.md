# Certificate-Management-System

This is a system for managing certificates for graduate students.

---

## 📖 Table of Contents
- [About](#about)
- [Features](#features)
- [Installation](#installation)
- [Usage](#usage)
- [Configuration](#configuration)
- [Screenshots / Demo](#screenshots--demo)
- [Contributing](#contributing)
- [Roadmap](#roadmap)
- [Changelog](#changelog)
- [License](#license)
- [Acknowledgements](#acknowledgements)

---

## 📌 About
Most educatinal institutions still rely on the traditional methods for managing certificates. Certificate Management System is a Spring Boot project. It is a system that allows educational institutions to manage the issuance of certificates to students who have have completed school. 

---

## ✨ Features
- ✅ Role-based access
- ✅ Certificate upload
- ✅ Certificate search
- ✅ Viewing and printing of certificate
- ✅ User activity tracking

---

## 🛠️ Installation
The backend is Spring Boot (Java) with PostgreSQL; the frontend is a React app (Vite, `.jsx`) in `frontend/`.

Requirements: JDK 22+, PostgreSQL, and Node.js 20+ (only for working on the frontend).

```bash
git clone https://github.com/MrKessie/Certificate-Management-System.git
cd Certificate-Management-System
```

1. Create the database (`CREATE DATABASE cms;`) and set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`
   (see `src/main/resources/application.properties`).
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
- 
