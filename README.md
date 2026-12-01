# IAMS: Internal Audit Management System

**Free, open-source internal audit management for small and medium-sized organisations in any industry.**

IAMS takes your internal audits out of spreadsheets and email. Plan audits, run checklists, raise
nonconformities and track every corrective action through to verified closure, keep your SOPs under
control, and see where you stand on one dashboard, all in a web browser.

It works for manufacturers, professional services firms, hospitals and clinics, food producers,
laboratories, logistics companies and public bodies. You audit against whatever you choose: ISO
standards, regulations, customer requirements or your own policies.

---

## Features

**Audit planning and checklists**
- Audit cycles and audit plans by department, standard, auditor and date
- Auditor independence enforced: nobody can be planned to audit their own department
- Department checklists where auditors record a finding and objective evidence for every requirement
- Recording the actual audit, and post-audit follow-up (report circulated, response received, verified, closed)

**Nonconformities and corrective actions**
- Non-compliant findings become numbered nonconformities (NCs), issued to the auditee when the audit is complete
- Auditee submits root cause, correction, corrective action and a target date
- Auditor accepts or returns the response; auditee uploads closure evidence; auditor verifies and closes or rejects
- Response deadlines per finding grade (for example 14 days for a major NC), with overdue tracking
- Full history of who did what and when, ready for your certification auditor
- "My NC actions" for every user, with a count of items waiting in the menu, plus an organisation-wide NC register

**Ready-made checklist library**
- 15 checklists you can import in one click and assign to departments:

  | Management systems | Industry-specific | Good practice |
  |---|---|---|
  | ISO 9001 quality | ISO 22000 food safety | Data protection & privacy |
  | ISO 14001 environment | ISO 13485 medical devices | Internal controls: finance & procurement |
  | ISO 45001 health & safety | IATF 16949 automotive | Patient safety & clinical care |
  | ISO/IEC 27001 information security | AS9100D aerospace | |
  | ISO 22301 business continuity | EU GMP pharmaceuticals | |
  | ISO 50001 energy | ISO/IEC 17025 laboratories | |

- Or create your own criteria: an internal policy, a regulation or a customer code of conduct
- Checklists are plain text files, so adding one for your standard needs no programming

**SOPs and controlled documents**
- Library of SOPs, policies, work instructions and forms, grouped by department and searchable
- PDF and Word documents open inside the page, beside the list
- Revisions with change notes; superseded revisions kept on record; documents due for review flagged

**Dashboard and reports**
- Open and overdue NCs, NCs closed this year and the average days to close them, audit cycle
  progress, compliance rate
- Charts of NCs by stage, department and age; compliance trend across cycles
- Reports by audit cycle and department; every list filters as you type and exports to Excel

**Administration**
- Roles with per-screen access rights, enforced on the server
- User accounts linked to employees; departments; finding categories with response deadlines
- Your organisation's name in the header

---

## Quick start

You need **Java 21** ([Temurin](https://adoptium.net)) and **Maven 3.9+**.

```bash
git clone https://github.com/vikramsanker/iams-web.git
cd iams-web
mvn verify
IAMS_ADMIN_PASSWORD='Choose-A-Temporary-Pass1' java -jar target/iams-web-1.0.0.jar
```

On Windows PowerShell, set `$env:IAMS_ADMIN_PASSWORD = "Choose-A-Temporary-Pass1"` first, then run
`java -jar target\iams-web-1.0.0.jar`.

Open **http://localhost:8080**, sign in as **`admin`** with that password and choose your own. Data is
kept in the built-in database in the `data` folder. No database server is needed to try IAMS.

**Then follow [INSTALL.md](INSTALL.md)** to set up your departments, users, standards and first audit.

### Run locally with SQL Server, PostgreSQL or MySQL

```bash
docker compose -f deploy/local/docker-compose.yml --profile postgres up -d    # or sqlserver, mysql
java -jar target/iams-web-1.0.0.jar --spring.profiles.active=postgres         # matching profile
```

See [INSTALL.md, section 4b](INSTALL.md#4b-or-run-it-locally-with-sql-server-postgresql-or-mysql) for
details, including setting the databases up without Docker.

---

## Deploying for your team

| | |
|---|---|
| **Databases** | Microsoft SQL Server 2016+ (incl. Express, Azure SQL, Amazon RDS) · PostgreSQL 13+ · MySQL 8.0+ · H2 (built in, for trying out) |
| **Servers** | Windows Server (as a service) · Linux (systemd) · Docker / any container platform |
| **Settings** | Copy [`config/application.properties.example`](config/application.properties.example) to `config/application.properties`, or use environment variables |

Step-by-step instructions for each database and server, HTTPS, backups and upgrades are in
**[CONFIGURATION.md](CONFIGURATION.md)**. Ready-made files are in [`deploy/`](deploy): Docker Compose,
a Linux service, a Windows service and an nginx HTTPS example.

---

## Documentation

| Document | What's in it |
|---|---|
| [INSTALL.md](INSTALL.md) | Install, first sign-in, setting up your organisation, running your first audit |
| [CONFIGURATION.md](CONFIGURATION.md) | Databases, servers, Docker, HTTPS, backups, upgrades, all settings, troubleshooting |
| [config/application.properties.example](config/application.properties.example) | Settings file to copy and fill in |
| [src/main/resources/library/README.txt](src/main/resources/library/README.txt) | How to write your own checklist |

---

## How an audit flows

```
 Plan audit ──▶ Auditor records findings ──▶ Mark audit complete
                                                     │
                     non-compliant findings become NCs, issued to auditees
                                                     ▼
 Auditee: root cause, correction, corrective action, target date
                                                     ▼
 Auditor reviews ── returns with reason ──▶ back to auditee
                                                     │ accepts
                                                     ▼
 Auditee carries out actions and uploads evidence
                                                     ▼
 Auditor verifies ── rejects with reason ──▶ back to auditee
                                                     │ closes
                                                     ▼
                                                  Closed
```

---

## Security

IAMS holds audit findings and evidence, so security is part of the design:

- Passwords stored only as bcrypt hashes; temporary passwords must be changed at first sign-in
- Accounts lock after repeated wrong passwords; leavers marked as resigned can't sign in
- Every screen permission-checked on the server, not just hidden in the menu
- All database access parameterised (no SQL injection)
- CSRF protection on every form, a strict Content Security Policy, HttpOnly session cookies,
  and framing allowed only from IAMS's own pages
- Uploaded files checked by their contents; Word documents converted safely before display; evidence
  always downloaded, never run in the browser
- Excel exports protected against formula injection
- No built-in passwords: the first administrator's password comes from your configuration, or is generated once

Found a vulnerability? Please report it privately through GitHub's **Security → Report a vulnerability**
rather than in a public issue.

---

## Built with

Java 21 · Spring Boot 3.5 · Spring Security · Spring Data JPA / Hibernate · Thymeleaf · Flyway ·
Apache POI. No JavaScript framework; pages work without JavaScript, which only adds filtering, report
bars and convenience.

```
src/main/java/com/iams
  domain/      entities and enums (Permission.java lists the screens and their access rights)
  repo/        database queries
  security/    sign-in, lockout, first administrator, forced password change
  service/     NC workflow, dashboard, reports, checklist library, SOPs, Excel export
  web/         screens; web/crud has the generic list/edit/export screens
src/main/resources
  db/migration/{sqlserver,postgresql,mysql,h2}/   database scripts, one folder per database
  library/     ready-made checklists (one text file per standard)
  templates/   pages
  static/      styles and a small script
src/test       automated tests (built-in database; PostgreSQL and MySQL too when Docker is running)
deploy/        Docker, Linux, Windows and nginx examples
```

IAMS began as a university project, a Windows desktop application in VB.NET. It was rebuilt as a
secure web application so that small and medium-sized businesses can use it for free.

---

## Contributing

Bug reports, ideas and pull requests are welcome; please open an
[issue](https://github.com/vikramsanker/iams-web/issues) first for larger changes.

- **New checklists** are the easiest contribution: add a text file to `src/main/resources/library/`
  following [its format](src/main/resources/library/README.txt). Please write the questions in your own
  words; don't copy text from the standards.
- Run `mvn verify` before opening a pull request. Have Docker running to include the PostgreSQL and
  MySQL tests.
- Database changes go in a new `V<n>__description.sql` script in **each** of the four
  `db/migration` folders. Never edit a script that has already been released.

---

## Licence

IAMS is free and open-source software under the [Apache License 2.0](LICENSE). You may use, modify and
distribute it, including commercially, as long as you keep the licence and copyright notices. It comes
without warranty, so test it with your own data and processes before relying on it.

The checklist library summarises the topics of each standard in its own words and is not a copy of any
standard. For their full requirements, obtain the standards from ISO, IATF, SAE or the relevant body.
