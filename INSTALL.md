# Installing IAMS

This guide takes you from download to running your first audit. It takes about 30 minutes. To
connect IAMS to a company database server or run it on a server, see
[CONFIGURATION.md](CONFIGURATION.md) after step 5.

## 1. What you need

| | |
|---|---|
| **Java 21 or newer** | Download the free **Temurin 21 JDK** from https://adoptium.net and install it. On macOS you can also run `brew install openjdk@21`. |
| **Maven 3.9 or newer** | Builds the app. Download it from https://maven.apache.org/download.cgi, or on macOS run `brew install maven`. |
| **A modern browser** | Chrome, Edge, Firefox or Safari. |

Check them in a terminal (Terminal on macOS/Linux, PowerShell on Windows):

```bash
java -version     # should say 21 or higher
mvn -version
```

If you'd rather not install Java, you can run IAMS with Docker instead: see
[CONFIGURATION.md → Docker](CONFIGURATION.md#option-c-docker).

## 2. Download

```bash
git clone https://github.com/vikramsanker/iams-web.git
cd iams-web
```

Or, on https://github.com/vikramsanker/iams-web, click **Code → Download ZIP**, unzip it, and open a
terminal in the unzipped folder.

## 3. Build

```bash
mvn verify
```

This downloads the libraries the app needs (a few minutes the first time), runs the automated tests and
builds the app. It should end with **BUILD SUCCESS**. The app is now in `target/iams-web-1.0.0.jar`.

If you have Docker running, the tests also check IAMS against real PostgreSQL and MySQL databases;
otherwise those checks are skipped. To build without running tests, use `mvn -DskipTests package`.

## 4. Start it

To try IAMS on your own computer, start it with its built-in database. No database server is needed:

**macOS / Linux**

```bash
IAMS_ADMIN_PASSWORD='Choose-A-Temporary-Pass1' java -jar target/iams-web-1.0.0.jar
```

**Windows (PowerShell)**

```powershell
$env:IAMS_ADMIN_PASSWORD = "Choose-A-Temporary-Pass1"
java -jar target\iams-web-1.0.0.jar
```

Wait for a line containing `Started IamsApplication`, then open **http://localhost:8080**.

Your data is saved in the `data` folder next to where you started the app. To stop IAMS, press
**Ctrl + C** in the terminal. To start again later, run the same `java -jar` command; the admin password
setting is only used the first time.

> The built-in database is for trying IAMS out and for small single-computer use. To run locally with
> a real database server instead, see 4b below. For use by a team on a server, see
> [CONFIGURATION.md](CONFIGURATION.md).

### 4b. Or run it locally with SQL Server, PostgreSQL or MySQL

You can also run IAMS on your computer against a real database server, for example to try it the way
it will run in production. IAMS has a ready-made local setting (a *profile*) for each, so you only
start the database and then start IAMS with that profile.

**Step 1: start a database server.** The quickest way is **Docker Desktop**
(https://www.docker.com/products/docker-desktop), using the file included with IAMS. Run ONE of these:

```bash
docker compose -f deploy/local/docker-compose.yml --profile sqlserver up -d
docker compose -f deploy/local/docker-compose.yml --profile postgres  up -d
docker compose -f deploy/local/docker-compose.yml --profile mysql     up -d
```

This downloads the database the first time, then creates an empty `iams` database and an `iams_app`
login with the password `IamsLocal#2026`. SQL Server takes about a minute to be ready.

> **SQL Server on an Apple Silicon Mac:** in Docker Desktop, go to Settings → General and tick
> *Use Rosetta for x86_64/amd64 emulation on Apple Silicon* first, because Microsoft's SQL Server image
> is built for Intel processors.

Prefer a normal installation to Docker? Set the database up once by hand:

| Database | Install | Create the IAMS database and login |
|---|---|---|
| SQL Server (Windows) | Install **SQL Server 2022 Express or Developer** (free). In *SQL Server Configuration Manager*, enable TCP/IP and set port 1433; in SSMS, turn on *SQL Server and Windows Authentication mode*; restart the service. | Run the SQL in [CONFIGURATION.md → 3.1](CONFIGURATION.md#31-on-premises-or-in-a-virtual-machine) with the password `IamsLocal#2026`. |
| PostgreSQL (macOS) | `brew install postgresql@16` then `brew services start postgresql@16` | `psql postgres -c "CREATE ROLE iams_app LOGIN PASSWORD 'IamsLocal#2026';" -c "CREATE DATABASE iams OWNER iams_app;"` |
| PostgreSQL (Windows) | Installer from https://www.postgresql.org/download/windows/ | Run the same two SQL statements in *SQL Shell (psql)* |
| MySQL (macOS) | `brew install mysql` then `brew services start mysql` | `mysql -u root -e "CREATE DATABASE iams CHARACTER SET utf8mb4; CREATE USER 'iams_app'@'localhost' IDENTIFIED BY 'IamsLocal#2026'; GRANT ALL ON iams.* TO 'iams_app'@'localhost';"` |
| MySQL (Windows) | *MySQL Installer* from https://dev.mysql.com/downloads/installer/ | Run the same SQL in *MySQL Command Line Client* |

If you use a different password, port or database name, set `IAMS_DB_PASSWORD` (and `IAMS_DB_URL` if
needed) before starting IAMS.

**Step 2: start IAMS with the matching profile** (`sqlserver`, `postgres` or `mysql`):

```bash
IAMS_ADMIN_PASSWORD='Choose-A-Temporary-Pass1' java -jar target/iams-web-1.0.0.jar --spring.profiles.active=postgres
```

On Windows PowerShell, set `$env:IAMS_ADMIN_PASSWORD` first as in step 4, then
`java -jar target\iams-web-1.0.0.jar --spring.profiles.active=postgres`.

IAMS creates its tables on first start, then works exactly as with the built-in database. To stop the
Docker database, run the same `docker compose` command with `down` instead of `up -d`; add `-v` to
delete its data as well.

These local passwords are fine for your own computer. For a shared or production server, follow
[CONFIGURATION.md](CONFIGURATION.md) and use your own strong passwords.

## 5. First sign-in

1. Sign in as **`admin`** with the password you set in step 4.
2. IAMS asks you to choose your own password straight away. Use at least 10 characters.
3. You're now on the dashboard. It's empty until you set up your organisation.

If you forgot to set `IAMS_ADMIN_PASSWORD`, IAMS generated a one-time password and printed it in the
terminal on first start. Look for `Created first account 'admin' with one-time password`.

## 6. Set up your organisation

Work through the menu in this order. Everything is under **Configuration** or **Audit Management** in
the left-hand menu.

1. **Departments.** Add the departments, functions or sites you audit.
2. **Employees.** Add the people who audit or are audited, each in their department.
3. **Roles** and **Access Rights.** Create roles and tick the screens each can use. A good starting set:

   | Role | Access rights to tick |
   |---|---|
   | Audit Manager | Audit Cycles, Audit Plans, Audit Checklist, Standards & Criteria, Clauses, Requirements, NC Register, Reports, Finding Categories, Employees, Departments, SOP Management |
   | Auditor | Audit Checklist, Reports |
   | Department Head | Requirements, Clauses, Standards & Criteria, Reports |
   | Staff | none (everyone can use the dashboard, My NC actions and SOPs & documents) |

   The **Administrator** role always has everything and can't be changed.
4. **User Accounts.** Create a sign-in for each person and link it to their employee record. Linking
   matters: auditors need it to be assigned audits, and auditees need it to respond to nonconformities.
   Give each person a temporary password; they choose their own at first sign-in.
5. **Finding Categories.** Add the grades auditors can give. A common set:

   | Code | Description | Type | Days for auditee response |
   |---|---|---|---|
   | C | Conforms | Compliance | |
   | OFI | Opportunity for improvement | Compliance | |
   | OBS | Observation | Compliance | |
   | NC-MIN | Minor non-conformity | Non-Compliance | 30 |
   | NC-MAJ | Major non-conformity | Non-Compliance | 14 |

   Findings graded *Non-Compliance* become nonconformities (NCs) that the auditee must respond to.
6. **Standards & Criteria → Import from checklist library.** Pick a standard (for example ISO 9001),
   tick the departments it applies to and import it. Repeat for each standard you audit against. To audit
   against your own policy or a customer requirement instead, create a standard yourself and add its
   clauses and requirements.
7. **Requirements.** Review what was imported and delete anything that doesn't apply to a department.
8. **SOP Management** (optional). Upload your SOPs and policies as PDF or Word files. Everyone can then
   read them under **SOPs & documents**.

## 7. Run your first audit

1. **Audit Cycles.** Create a cycle, for example `IA-2027-H1`.
2. **Audit Plans.** Plan an audit: cycle, standard, department, auditor and date. An auditor can't be
   planned against their own department.
3. The auditor signs in and opens **Audit Checklist**, chooses the cycle and department, and records a
   finding for each requirement.
4. The auditor clicks **Mark audit complete**. Any non-compliant findings are issued as NCs to the
   auditees, who see them under **My NC actions** and on their dashboard.
5. The NC then follows its life cycle: the auditee responds with root cause and actions, the auditor
   reviews, the auditee uploads evidence, and the auditor verifies and closes it.
6. The audit plan owner uses **Record result** on the plan, then **Post-audit follow-up**.
7. **Reports** and the **dashboard** show progress, findings and compliance rates.

## 8. Next steps

- Running IAMS for a team on a server: **[CONFIGURATION.md](CONFIGURATION.md)**.
- Moving from the built-in database to a server database: there is no automatic copy, so make the
  switch before entering real data, or re-enter it.
- Problems and ideas: open an issue at https://github.com/vikramsanker/iams-web/issues.
