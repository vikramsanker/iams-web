# IAMS: Internal Audit Management System (web)

Internal audit management for any organisation (manufacturers, service firms, hospitals, food
producers, laboratories, public bodies). You audit against whatever criteria you choose: ISO
standards, regulations, customer requirements or your own policies. It plans audits, runs checklists,
raises nonconformities and tracks them to verified closure, and reports on all of it.

Built with Spring Boot 3.5, Thymeleaf, Spring Security, Spring Data JPA and Flyway. It runs on SQL
Server in production and on an embedded H2 database for local use and tests. It began as a university
project (a VB.NET desktop app) and was rebuilt as a secure web application so that small and
medium-sized businesses can use it for free.

Run `mvn verify` after every change. The tests cover sign-in, permissions, every screen, the audit
and NC workflows, the checklist library and SOPs. With Docker running, they also run against real
PostgreSQL and MySQL databases.

## Download

```bash
git clone https://github.com/vikramsanker/iams-web.git
cd iams-web
```

Or use **Code → Download ZIP** on the GitHub page and unzip it.

## Requirements

- JDK 21 or newer
- Maven 3.9+ (`brew install maven` on macOS). Once it's installed, you can add the official Maven
  wrapper with `mvn -N wrapper:wrapper`, so others can build with `./mvnw`.

## Run it locally

```bash
mvn verify                      # compile and run all tests
IAMS_ADMIN_PASSWORD='choose-a-temporary-one' mvn spring-boot:run
```

Open http://localhost:8080 and sign in as `admin` with that password. You'll be asked to choose your own
password straight away. If you leave `IAMS_ADMIN_PASSWORD` unset, a one-time password is generated and
printed in the log on first start. There is no built-in password.

Local data is kept in `./data/iams.mv.db` (H2). Delete that file to start again.

## Install and configure

- **[INSTALL.md](INSTALL.md)**: download, build, first run, first sign-in and setting up your organisation.
- **[CONFIGURATION.md](CONFIGURATION.md)**: connecting to SQL Server (including Azure SQL and Amazon RDS),
  PostgreSQL or MySQL; running on a Windows server, a Linux server or Docker; HTTPS; backups and upgrades.
- **[config/application.properties.example](config/application.properties.example)**: a settings file
  to copy and fill in.

## What changed from the original VB.NET version

| Area | Old app | Web app |
|---|---|---|
| Database login | `sa` password compiled into the `.exe` | Login comes from environment variables, with rights on one database only |
| Passwords | 3DES-encrypted with the username as key; admins could read them | bcrypt hashes; nobody can read them. Admins set a temporary password that must be changed |
| Back door | A hard-coded administrator login always worked | Removed. The first admin is created once, with a password you supply or a generated one |
| SQL | Text from input boxes pasted into SQL | All queries parameterised (Spring Data / JPQL) |
| Permissions | Role only hid buttons | Every screen is checked on the server, per request (`Permission.java`) |
| Brute force | None | Account locks for 15 min after 5 wrong passwords; resigned employees can't sign in |
| Web protection | n/a | CSRF tokens on every form, strict Content-Security-Policy, HttpOnly session cookie |
| Excel export | Unescaped XML, crashed on blanks, dropped the last row | Real `.xlsx` (Apache POI), with formula-injection protection |
| Job Request, Clients | Calibration-lab job requests (save button commented out) | Removed: IAMS is now a general audit tool for any industry |
| Change Default Password button | Opened Job Request | Every user has **Change password** in the top bar |
| Database Configuration screen | Saved settings nothing read | Removed; configure with the environment variables above |

### Screens

- **Dashboard** (landing page): headline figures (open and overdue NCs, closed this year with average days
  to close, current cycle progress, compliance rate), your own waiting NCs and audits, audits in the next
  14 days, and charts of NCs by stage, by department and by age, plus compliance rate by cycle.
  Organisation-wide figures are shown only to people with Audit Plans, Audit Cycles, Reports or
  NC Register access.
- **My NC actions** (everyone): NCs waiting for you as auditee or auditor, with a count badge in the menu.
- **SOPs & documents** (everyone): the controlled document library (see below).
- **Audit Management:** Audit Cycles · Audit Plans (with *Record result* and *Post-audit follow-up*) ·
  Audit Checklist · Standards & Criteria (with the **checklist library**) · Clauses · Requirements ·
  NC Register · Reports
- **Configuration:** Employees · User Accounts · Roles · Access Rights · Departments · Finding Categories ·
  SOP Management

Every list can be filtered as you type and exported to Excel.

### Checklist library

Under **Standards & Criteria → Import from checklist library**, admins can import a ready-made checklist
in one step. Each import creates the standard, its clauses and one requirement per question for every
department you tick. You can then edit, add or remove requirements as usual.

| Checklist | For |
|---|---|
| ISO 9001:2015 quality | All industries |
| ISO 14001:2015 environment | All industries |
| ISO 45001:2018 health & safety | All industries |
| ISO/IEC 27001:2022 information security | All industries, especially IT, finance, services, healthcare |
| ISO 22301:2019 business continuity | All industries, especially finance, utilities, logistics, public sector |
| ISO 50001:2018 energy | Facilities, manufacturing, data centres |
| ISO 22000:2018 food safety | Food and beverage, catering, packaging |
| ISO 13485:2016 medical devices | Medical device makers |
| IATF 16949:2016 automotive | Automotive suppliers |
| AS9100D aerospace | Aerospace and defence |
| EU GMP Part I | Pharmaceuticals, biotech |
| ISO/IEC 17025:2017 laboratories | Testing, calibration and medical labs |
| Data Protection & Privacy | Anyone handling personal data (PDPA, GDPR-style) |
| Internal Controls: Finance & Procurement | Any organisation (internal policy audit) |
| Patient Safety & Clinical Care | Hospitals, clinics, aged care |

The questions are written for IAMS and summarise each clause. They are not the text of the standards, so
auditors still need the standards themselves. The checklists are plain text files in
`src/main/resources/library/`, so you can add your own or edit these without changing code; the format
is described in `library/README.txt`.

You aren't limited to the library: a "standard" can be any set of criteria, such as a regulation,
a customer's code of conduct or an internal policy. Create it under Standards & Criteria and add
clauses and requirements yourself.

### SOPs and controlled documents

**SOPs & documents** in the menu is open to everyone. It lists the documents in use, grouped by
department, with a search box. Clicking one opens it in a viewer frame beside the list, without leaving
the page:

- **PDF** files open in the browser's built-in PDF viewer inside the frame.
- **Word** files (.docx, and older .doc) are converted to a web page in the frame, keeping headings, bold,
  italics, lists, tables, links and pictures. Fonts and page layout aren't kept. Old .doc files show text only.
- Every document has a **Download** link for the original file. The link to the open document can be
  copied from the address bar.

People with the **SOP Management** permission can:

- upload documents with a number, title, type, department (or organisation-wide), owner, summary and
  review date
- issue **new revisions**, which keeps every earlier revision as *superseded* (visible only to SOP managers)
- **withdraw** or reinstate documents
- export the document register to Excel

Documents past their review date are flagged. Only genuine PDF and Word files are accepted (the file
contents are checked, not just the name), up to 25 MB.

### Audit workflow

1. Set up departments, employees, standards (or import them from the library), clauses, requirements
   (per department) and finding categories.
2. Create an **audit cycle** and **audit plans**: department, standard, auditor and date. As in the old
   app, an auditor can't audit their own department; this is now enforced rather than just filtered.
3. The auditor opens **Audit Checklist**, picks the cycle and department, and records a finding for each
   requirement. Only the planned auditor of an open audit can record or change findings.
4. The auditor clicks **Mark audit complete**, which freezes the findings and issues any NCs (below).
5. The plan owner uses **Record result** on the plan, then **Post-audit follow-up** (report circulated,
   response received, verified, closed).
6. **Reports** shows the status table per cycle, findings by category (cycle/department, department, cycle,
   overall), the compliance rate per cycle and the number of auditors per cycle.

### Nonconformity (NC) life cycle

```
 Checklist finding graded Non-Compliance
        │  draft NC created (auditor can still edit the finding)
        ▼
 Auditor marks audit complete ──▶ NC issued to the auditee, response due in N days
        ▼
 Auditee submits root cause, correction, corrective action and target date
        ▼
 Auditor reviews ── return with reason ──▶ back to auditee
        │ accept
        ▼
 Auditee carries out actions, uploads evidence files and submits
        ▼
 Auditor verifies ── reject with reason (optional new target date) ──▶ back to auditee
        │ close
        ▼
 Closed
```

- NC numbers are `NC-<year>-<sequence>`. The NC statement is built from the requirement, the
  objective evidence and the auditor's comments.
- **Response deadlines** are set per finding category (*Days for auditee response* under Finding
  Categories; 30 if blank, e.g. 14 for a major NC). An NC is **overdue** when the response is late, or
  when actions aren't evidenced by the auditee's target date.
- Only the assigned **auditee** can respond and upload evidence. Only the **auditor** (or someone with
  **NC Register** access) can accept, return, verify, reject or reassign. Only NC Register users can
  cancel. Every step is recorded in the NC's history with who, when and why.
- **Evidence files:** PDF, images, Office documents, text, CSV, email (.msg/.eml) or ZIP; up to 10 MB
  each and 20 per NC. They're stored in the database and always downloaded as attachments, never shown
  in the browser. Files can be removed until they're submitted for verification.
- **Auditees need a sign-in account** linked to their employee record. The NC page warns when they
  don't have one; you can then create one or reassign the NC.
- The **NC Register** (all departments, with Open / Overdue / Closed / Draft views) exports to Excel.

### Behaviour differences to be aware of

- **The role belongs to the user account, not the employee.** That lets an admin account exist without an
  employee record. Link an account to an employee so they can be assigned audits.
- **Access-rights changes take effect at the user's next sign-in.**
- The **Administrator** role always has every permission and can't be renamed or deleted, so nobody can
  lock everyone out.
- Audit plans are created one per standard and auditor. The old screen could create several at once from
  checkbox grids; this could be added back if your team relies on it.
- Requirements are created one at a time. The old screen could create one per selected clause × department.
- User photos (the old `Photo` column) aren't carried over.

## Moving data from the old database

The new schema is cleaner but maps closely to the old tables:

| Old table | New table |
|---|---|
| `Department` | `department` |
| `iamsrole`, `ButtonList`, `RoleButton` | `app_role`, `role_permission` |
| `Employee` | `employee` (role moved to `app_user`) |
| `Userdata` | `app_user`. **Don't** copy passwords: set temporary ones in User Accounts |
| `Client`, `Country` | `client` (country is text) |
| `Standards`, `Clause`, `Requirements` | `audit_standard`, `clause`, `requirement` |
| `FCategory` | `finding_category` |
| `AuditCycle`, `AuditPlan`, `AuditActual`, `PostAuditStatus` | `audit_cycle`, `audit_plan`, `audit_actual`, `post_audit_status` |
| `Compliance` | `checklist_entry` |
| (new) | `corrective_action`, `car_event`, `car_attachment`, `file_content` |
| (new) | `sop_document`, `sop_revision` |
| `JobRequest`, `Client` | removed (version 3 migration drops them) |

A one-off migration script can be written once the old database's schema is available. It wasn't
included in the code I received.

## Project layout

```
src/main/java/com/iams
  domain/      JPA entities and enums (Permission.java lists the screens)
  repo/        Spring Data repositories (all queries parameterised)
  security/    sign-in, lockout, first-admin setup, forced password change
  service/     NC workflow, dashboard, reports, Excel export
  web/         controllers; web/crud has the generic list/edit/export screens, web/car the NC screens
src/main/resources/library/      ready-made checklists (one text file per standard)
src/main/resources
  db/migration/{sqlserver,h2}/   Flyway schema scripts (kept in step)
  templates/   Thymeleaf pages
  static/      CSS and a small script (filtering, confirmations, report bars)
src/test       integration tests (H2, in memory)
```

## Licence

IAMS is free and open-source software under the [Apache License 2.0](LICENSE). You may use, modify
and distribute it, including commercially, as long as you keep the licence and copyright notices.
It comes without warranty. Test it with your own data and processes before relying on it.

The checklist library summarises the topics of each standard in its own words. It is not a copy of
any standard; buy the standards from ISO, IATF, SAE or the relevant body for their full requirements.

## Contributing

Bug reports, ideas and pull requests are welcome via GitHub issues. New checklists are plain text
files in `src/main/resources/library/`, so adding one for your industry needs no Java. Please run
`mvn verify` before opening a pull request.
