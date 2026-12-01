# Configuring IAMS for a server

This guide covers running IAMS for a team: connecting it to a database server, running it on a
Windows server, a Linux server or Docker, putting HTTPS in front of it, and keeping it backed up and
up to date. For a first try on your own computer, see [INSTALL.md](INSTALL.md).

**Contents:** [How settings work](#1-how-settings-work) ·
[Choose a database](#2-choose-a-database) · [SQL Server](#3-sql-server) ·
[PostgreSQL](#4-postgresql) · [MySQL](#5-mysql) · [Run IAMS on a server](#6-run-iams-on-a-server) ·
[HTTPS](#7-https) · [Backups and upgrades](#8-backups-and-upgrades) ·
[All settings](#9-all-settings) · [Troubleshooting](#10-troubleshooting)

## 1. How settings work

IAMS reads its settings in this order. A later source overrides an earlier one:

1. The defaults built into the app (a local H2 database in `./data`, port 8080).
2. **`config/application.properties`** in the folder IAMS is started from. Copy
   [`config/application.properties.example`](config/application.properties.example) to this name and
   fill it in. The example has a ready-made section for each database below.
3. **Environment variables** such as `IAMS_DB_URL`. Use these when passwords come from a secret store
   (Azure Key Vault, AWS Secrets Manager, Docker secrets, a CI/CD pipeline), but only for lines that
   are commented out in your `config/application.properties`; a line set in the file wins.

Whichever you use, keep database passwords out of source control and readable only by the account that
runs IAMS.

For running IAMS **on your own computer** against SQL Server, PostgreSQL or MySQL, there are ready-made
local profiles and a Docker file: see [INSTALL.md → 4b](INSTALL.md#4b-or-run-it-locally-with-sql-server-postgresql-or-mysql).
This guide is for shared and production servers.

## 2. Choose a database

| Database | Versions | Good for |
|---|---|---|
| **Microsoft SQL Server** | 2016 or later, incl. Express; Azure SQL Database; Azure SQL Managed Instance; Amazon RDS for SQL Server | Organisations already on Microsoft |
| **PostgreSQL** | 13 or later; Azure Database for PostgreSQL; Amazon RDS / Aurora PostgreSQL; Google Cloud SQL | Linux and cloud set-ups; free |
| **MySQL** | 8.0 or later; Azure Database for MySQL; Amazon RDS / Aurora MySQL; Google Cloud SQL | Existing MySQL estates; free |
| **H2 (built in)** | n/a | Trying IAMS out, one computer |

All four store everything, including uploaded SOPs and evidence files, so backing up the database
backs up IAMS. MariaDB isn't supported.

For every server database:

1. Create an **empty** database and a **dedicated login** for IAMS with rights on that database only.
   Never use an administrator login such as `sa`, `postgres` or `root`.
2. Give IAMS the connection URL, user and password (section 9).
3. Start IAMS. On first start it creates its tables (with Flyway, recorded in a
   `flyway_schema_history` table) and the first `admin` account. On later starts it applies any new
   table changes automatically.

## 3. SQL Server

### 3.1 On-premises or in a virtual machine

Run in SQL Server Management Studio or `sqlcmd`, as an administrator:

```sql
CREATE DATABASE IAMS;
GO
CREATE LOGIN iams_app WITH PASSWORD = 'a-long-random-password', CHECK_POLICY = ON;
GO
USE IAMS;
CREATE USER iams_app FOR LOGIN iams_app;
ALTER ROLE db_ddladmin  ADD MEMBER iams_app;   -- lets IAMS create and update its own tables
ALTER ROLE db_datareader ADD MEMBER iams_app;
ALTER ROLE db_datawriter ADD MEMBER iams_app;
GO
```

Settings:

```properties
spring.datasource.url=jdbc:sqlserver://dbserver.yourcompany.local:1433;databaseName=IAMS;encrypt=true;trustServerCertificate=false
spring.datasource.username=iams_app
spring.datasource.password=a-long-random-password
```

- **Named instance** (e.g. `DBSERVER\SQLEXPRESS`): use
  `jdbc:sqlserver://dbserver;instanceName=SQLEXPRESS;databaseName=IAMS;...`, and make sure the SQL Server
  Browser service is running, or give the instance's fixed port instead.
- **TCP/IP must be enabled** (SQL Server Configuration Manager → Network Configuration) and the port
  (default 1433) open in the server's firewall to the IAMS server.
- **Mixed-mode authentication** must be on for SQL logins (Server Properties → Security).
- **Certificates:** with `encrypt=true` the driver checks the server's certificate. If your SQL Server uses a
  self-signed certificate, either import it into the Java trust store on the IAMS server (recommended) or,
  on a trusted internal network only, set `trustServerCertificate=true`.
- IAMS uses SQL logins. Windows Integrated authentication isn't covered by this guide.

### 3.2 Azure SQL Database

1. In the Azure portal create a database (for example `IAMS`) on a logical server. The Basic or S0 tier is
   enough for most small and medium-sized organisations.
2. Under the server's **Networking**, allow the IAMS server's public IP, or use a private endpoint.
3. Connected to the `IAMS` database (not `master`) as the server admin, create a contained user:

   ```sql
   CREATE USER iams_app WITH PASSWORD = 'a-long-random-password';
   ALTER ROLE db_ddladmin  ADD MEMBER iams_app;
   ALTER ROLE db_datareader ADD MEMBER iams_app;
   ALTER ROLE db_datawriter ADD MEMBER iams_app;
   ```

```properties
spring.datasource.url=jdbc:sqlserver://yourserver.database.windows.net:1433;database=IAMS;encrypt=true;trustServerCertificate=false;hostNameInCertificate=*.database.windows.net;loginTimeout=30
spring.datasource.username=iams_app
spring.datasource.password=a-long-random-password
```

### 3.3 Amazon RDS for SQL Server

1. Create an RDS SQL Server instance (Express or Web edition is enough to start). Allow port 1433 from
   the IAMS server in its security group.
2. Connect with the master user and run the SQL from 3.1 (creating the `IAMS` database first).
3. Use the instance's endpoint:

```properties
spring.datasource.url=jdbc:sqlserver://yourdb.abc123xyz.ap-southeast-1.rds.amazonaws.com:1433;databaseName=IAMS;encrypt=true;trustServerCertificate=false
spring.datasource.username=iams_app
spring.datasource.password=a-long-random-password
```

If the connection fails on the certificate, import the AWS RDS certificate bundle for your region into
the Java trust store on the IAMS server.

## 4. PostgreSQL

As a superuser (for example in `psql`):

```sql
CREATE ROLE iams_app LOGIN PASSWORD 'a-long-random-password';
CREATE DATABASE iams OWNER iams_app ENCODING 'UTF8';
```

```properties
spring.datasource.url=jdbc:postgresql://dbserver.yourcompany.local:5432/iams?sslmode=require
spring.datasource.username=iams_app
spring.datasource.password=a-long-random-password
```

- **Azure Database for PostgreSQL (Flexible Server), Amazon RDS / Aurora PostgreSQL, Google Cloud SQL:**
  create the database and role the same way, allow the IAMS server through the firewall or security group,
  and use the endpoint as the host. Keep `sslmode=require`.
- On a server without TLS (only on a private, trusted network), leave out `?sslmode=require`.

## 5. MySQL

As an administrator:

```sql
CREATE DATABASE iams CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'iams_app'@'%' IDENTIFIED BY 'a-long-random-password';
GRANT ALL PRIVILEGES ON iams.* TO 'iams_app'@'%';
FLUSH PRIVILEGES;
```

Replace `'%'` with the IAMS server's address to allow connections from that host only.

```properties
spring.datasource.url=jdbc:mysql://dbserver.yourcompany.local:3306/iams?sslMode=REQUIRED
spring.datasource.username=iams_app
spring.datasource.password=a-long-random-password
```

- Use MySQL 8.0 or later with the InnoDB engine (the default).
- **Azure Database for MySQL, Amazon RDS / Aurora MySQL, Google Cloud SQL:** same steps, using the
  endpoint as the host.
- MySQL can't roll back table changes. Always back up before upgrading IAMS (section 8).

## 6. Run IAMS on a server

Build the app once (see [INSTALL.md](INSTALL.md) step 3), then copy `target/iams-web-1.0.0.jar` to the
server. Java 21 must be installed there. Allow at least 1 GB of memory for IAMS.

### Option A: Windows Server

1. Create `C:\IAMS` and copy `iams-web-1.0.0.jar` into it.
2. Copy `config\application.properties.example` to `C:\IAMS\config\application.properties` and fill in
   the database and organisation settings. Restrict the file so only administrators and the service
   account can read it.
3. Test it: in PowerShell, `cd C:\IAMS` then `java -jar iams-web-1.0.0.jar`, and open
   `http://localhost:8080`. Stop it with Ctrl + C.
4. Install it as a Windows service so it starts with the server. The repository includes a ready-made
   configuration for the free WinSW tool, [`deploy/windows/iams-service.xml`](deploy/windows/iams-service.xml);
   the steps are at the top of that file.
5. To publish it through **IIS** with HTTPS, install the *URL Rewrite* and *Application Request Routing*
   modules, enable the proxy in ARR, and add a reverse-proxy rule to `http://localhost:8080`. Then set
   `IAMS_SECURE_COOKIE=true` and `IAMS_FORWARD_HEADERS=native` (section 7).

### Option B: Linux server

1. Install Java 21 (for example `sudo apt install openjdk-21-jre-headless` on Ubuntu 24.04).
2. Follow the steps at the top of [`deploy/linux/iams.service`](deploy/linux/iams.service). They create
   an `iams` system user, put the app and its `config/application.properties` in `/opt/iams`, and install it
   as a systemd service that starts at boot and restarts if it stops.
3. Check it's running: `systemctl status iams`; follow the log with `journalctl -u iams -f`.
4. Put nginx in front for HTTPS (section 7).

### Option C: Docker

The repository includes a `Dockerfile` that builds and runs IAMS, so you don't need Java or Maven on
the server.

**IAMS with its own PostgreSQL database**, the quickest complete set-up:

```bash
cd deploy/docker
cp example.env .env        # then edit .env: passwords, organisation name, time zone
docker compose up -d --build
```

IAMS is then on port 8080 and its data in the `iams-db` Docker volume.

**IAMS connecting to an existing database server:**

```bash
docker build -t iams .
docker run -d --name iams --restart unless-stopped -p 8080:8080 \
  -e IAMS_DB_URL='jdbc:sqlserver://dbserver:1433;databaseName=IAMS;encrypt=true;trustServerCertificate=false' \
  -e IAMS_DB_USER=iams_app -e IAMS_DB_PASSWORD='a-long-random-password' \
  -e IAMS_ORG_NAME='Your Company Pte Ltd' -e IAMS_TIMEZONE=Asia/Singapore \
  iams
```

The same image runs on Azure Container Apps, Azure App Service (containers), AWS ECS or App Runner, and
Kubernetes; give it the same environment variables, ideally from the platform's secret store.

## 7. HTTPS

Users should always reach IAMS over HTTPS, so that passwords and audit data are encrypted in transit.
Run IAMS behind a reverse proxy that handles the certificate: nginx, IIS, Apache, Caddy, or a cloud load
balancer. Don't expose port 8080 directly to users.

- An nginx example is in [`deploy/nginx/iams.conf`](deploy/nginx/iams.conf). Its `client_max_body_size`
  allows SOP uploads up to 25 MB; set the same allowance on any other proxy.
- Once HTTPS is in place, set:

  ```properties
  server.servlet.session.cookie.secure=true        # or IAMS_SECURE_COOKIE=true
  server.forward-headers-strategy=native           # or IAMS_FORWARD_HEADERS=native
  ```

  The first keeps the sign-in cookie off plain HTTP. The second lets IAMS build correct `https://` links
  behind the proxy.
- Restrict port 8080 in the server firewall so only the proxy can reach it.

## 8. Backups and upgrades

**Backups.** Everything IAMS holds, including uploaded files, is in its database, so back up the database
on a schedule using your normal tools:

| Database | Tool |
|---|---|
| SQL Server | Maintenance plan or `BACKUP DATABASE IAMS TO DISK = '...'`; Azure SQL and RDS take automatic backups (check the retention period) |
| PostgreSQL | `pg_dump -Fc iams > iams.dump`; managed services take automatic backups |
| MySQL | `mysqldump --single-transaction iams > iams.sql`; managed services take automatic backups |
| H2 | Stop IAMS and copy the `data` folder |

Test a restore at least once.

**Upgrades.**

1. Back up the database.
2. Stop IAMS.
3. Replace the `.jar` (or rebuild the Docker image) with the new version.
4. Start IAMS. It applies any database changes itself, which you'll see as `Migrating schema` lines in the
   log.

Don't edit the `flyway_schema_history` table or IAMS's tables by hand.

## 9. All settings

Each setting can go in `config/application.properties` (left column) or be set as an environment
variable (right column, where available).

| Setting | Environment variable | Default | What it does |
|---|---|---|---|
| `spring.datasource.url` | `IAMS_DB_URL` | `jdbc:h2:file:./data/iams` | Database connection (sections 3 to 5) |
| `spring.datasource.username` | `IAMS_DB_USER` | `iams` | Database login |
| `spring.datasource.password` | `IAMS_DB_PASSWORD` | empty | Database password |
| `spring.datasource.hikari.maximum-pool-size` | | `10` | Database connections to keep open |
| `iams.organisation.name` | `IAMS_ORG_NAME` | empty | Name in the header and sign-in page |
| `iams.timezone` | `IAMS_TIMEZONE` | server's | Time zone for times shown, e.g. `Asia/Singapore` |
| `iams.admin.username` | `IAMS_ADMIN_USERNAME` | `admin` | First account's username (empty database only) |
| `iams.admin.initial-password` | `IAMS_ADMIN_PASSWORD` | generated | First account's temporary password |
| `iams.admin.reset-password` | `IAMS_RESET_ADMIN_PASSWORD` | empty | Emergency admin password reset at start-up; remove after use |
| `server.port` | `PORT` | `8080` | Port IAMS listens on |
| `server.servlet.session.cookie.secure` | `IAMS_SECURE_COOKIE` | `false` | `true` when served over HTTPS |
| `server.forward-headers-strategy` | `IAMS_FORWARD_HEADERS` | `none` | `native` behind a reverse proxy |
| `server.servlet.session.timeout` | | `30m` | Idle time before signing out |
| `iams.security.max-failed-logins` | | `5` | Wrong passwords before an account locks |
| `iams.security.lock-minutes` | | `15` | How long an account stays locked |
| `spring.servlet.multipart.max-file-size` | | `25MB` | Largest uploaded file |
| `spring.servlet.multipart.max-request-size` | | `50MB` | Largest upload in one go |
| `logging.file.name` | | none | Also write the log to this file |

## 10. Troubleshooting

| What you see | Likely cause and fix |
|---|---|
| `Login failed for user 'iams_app'` (SQL Server) | Wrong password, or SQL logins are off: enable mixed-mode authentication. On Azure SQL, connect to the `IAMS` database, not `master`. |
| `The TCP/IP connection to the host ... has failed` | TCP/IP disabled in SQL Server, wrong port or instance name, or a firewall blocking 1433. |
| `PKIX path building failed` or certificate errors | The database's TLS certificate isn't trusted by Java. Import it (or your organisation's root CA) into the Java trust store. |
| `password authentication failed` (PostgreSQL) | Wrong password, or `pg_hba.conf` doesn't allow the IAMS server's address. |
| `Public Key Retrieval is not allowed` (MySQL) | Use TLS (`sslMode=REQUIRED`), or on a trusted network add `&allowPublicKeyRetrieval=true` to the URL. |
| `Validate failed: Migrations have failed validation` | The database was changed by hand or used by a different IAMS version. Restore from backup, or contact the maintainers. |
| You forgot the admin password, or every administrator is locked out | Another administrator can reset it under **User Accounts**. If there is none, start IAMS once with `IAMS_RESET_ADMIN_PASSWORD` set to a new temporary password (10+ characters). This resets and unlocks the `admin` account; sign in, choose a new password, then **remove the setting** and restart. |
| Uploads fail with "too large" | Raise the limit in the reverse proxy (`client_max_body_size` in nginx) as well as in IAMS. |
| Sign-in loops back to the sign-in page behind a proxy | Set `IAMS_FORWARD_HEADERS=native` and make sure the proxy sends `X-Forwarded-Proto`. |

Still stuck? Open an issue at https://github.com/vikramsanker/iams-web/issues and include the error
lines from the log. Remove passwords before posting.
