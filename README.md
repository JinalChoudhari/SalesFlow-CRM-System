# SalesFlow — Sales & Customer Relationship Management System

A role-based CRM built as a single Spring Boot application (modular monolith) with server-rendered Thymeleaf pages,
Bootstrap 5, Chart.js and MySQL, themed **Midnight & Rose**.

```
SalesFlow/
├── application/        Maven project (open THIS folder in IntelliJ IDEA)
│   ├── pom.xml
│   └── src/main/{java,resources}   controllers, services, entities, templates, CSS/JS, vendored Bootstrap/Chart.js
├── database/           SQL scripts: create DB, tables, reference + demo data, procedures, triggers
├── docker-compose.yml  optional MySQL 8 with the schema + demo data pre-loaded
├── .env.example        the environment variables the app reads
└── README.md
```

## 1. Prerequisites
* JDK 17+ (the project targets Java 17)
* Maven 3.9+ (or IntelliJ's bundled Maven)
* MySQL 8.0+ (MariaDB 10.6+ also works for the scripts)

## 2. Create the database
Pick one option.

**A. MySQL client** (from the `database/` folder):
```bash
mysql -u root -p --default-character-set=utf8mb4 < 00_run_all.sql
```
This runs, in order: `01_create_database.sql`, `02_create_tables.sql`, `03_reference_data.sql` (required: roles, admin account,
pipeline stages, lookups, settings), `04_sample_data.sql` (demo data — delete that line from `00_run_all.sql` to skip it) and
`05_procedures_and_triggers.sql`. `02_create_tables.sql` drops and re-creates all tables, so re-running it **resets the data**.

**B. Docker** (from the project root):
```bash
export DB_PASSWORD='choose-a-password'
docker compose up -d db
```
**Optional least-privilege account:** see the commented `CREATE USER` block in `01_create_database.sql` (grant only
`SELECT, INSERT, UPDATE, DELETE, EXECUTE` on `salesflow.*`).

## 3. Configure credentials (environment variables — nothing is hard-coded)
`application/src/main/resources/application.properties` reads everything from the environment:

| Variable | Default | Notes |
|---|---|---|
| `DB_PASSWORD` | *(none — required)* | the app refuses to start without it (use an empty value for a password-less local root) |
| `DB_USERNAME` | `root` | use a least-privilege account in production |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `salesflow` | |
| `APP_STORAGE_DIR` | `./storage` | uploaded attachments; **outside** the static web root |
| `APP_TIMEZONE` | `Asia/Kolkata` | JVM, scheduler and JDBC timezone |
| `COOKIE_SECURE` | `false` | set `true` behind HTTPS |
| `SERVER_PORT` | `8081` | change if 8081 is also busy |

**IntelliJ IDEA:** *File ▸ Open* the `application` folder → wait for Maven import → *Run ▸ Edit Configurations ▸ SalesFlow ▸
Environment variables* → set `DB_PASSWORD` → Run. (A shared run configuration is in `application/.run/`.)
**Command line:**
```bash
cd application
export DB_PASSWORD='your-password'
mvn spring-boot:run          # or: mvn clean package && java -jar target/salesflow-1.0.0.jar
```
Open <http://localhost:8081>.

## 4. Demo accounts (password for all: `Password@123` — change after first login)
| Role | Username | Notes |
|---|---|---|
| Admin | `admin` | created by `03_reference_data.sql` (always present) |
| Sales Manager | `manager1` (Priya Menon), `manager2` (Rahul Deshmukh) | manager1 also has audit-log access |
| Sales Executive | `exec1`, `exec2` (team of manager1); `exec3`, `exec4` (team of manager2) | |

## 5. What is implemented (synopsis → where)
| Synopsis item | Implementation |
|---|---|
| Roles & server-side access | `AccessService` + Spring Security rules. Executives see only own records; managers their team; admins everything. Changing an id in a URL returns 403. Exports, search, reports, attachments and notifications all apply the same rules. |
| Auth & users | Login by username **or** email, BCrypt, role landing dashboard, profile + password change (policy enforced), admin creates/edits/(de)activates users, access-denied page |
| Dashboards | Admin / Manager / Executive pages with KPIs and Chart.js charts |
| Leads | CRUD, filters, assignment (history + who assigned), configurable status transitions, conversion to customer (+ optional deal) that **keeps** the lead and links it |
| Customers | Profiles, segments (New/Active/Regular/High-Value/Inactive) from configurable rules, nightly + on-demand re-evaluation, consolidated timeline |
| Deals & pipeline | Table + board, stage history, won/lost reason + final value, weighted value, inactivity flag |
| Tasks, follow-ups, calendar | Types from lookups, statuses, completion with outcome (written to the timeline), month calendar view |
| Communication timeline | Manual calls/emails/meetings/demos/notes + automatic system events |
| Notification centre | Bell + page, read/unread, mark all, deep links, duplicate-safe |
| **B Forecast** | `/forecast`: weighted = amount × probability for **open** deals by close date; open pipeline, won (actual), target gap shown separately; by stage/executive/team/month; method text, refresh time, data-quality flags; CSV/Excel/PDF export |
| **C Workflows** | `WorkflowJobs` every minute: approaching-task reminders (configurable intervals), overdue (+ manager escalation after N hours), inactive deals, quotation expiry, assignment → initial follow-up task, proposal stage → quotation prompt, quotation accepted/rejected → owner notified. Idempotent through unique `workflow_events.deduplication_key`; history at *Admin ▸ Users ▸ Workflow events* |
| **D Products & quotations** | Catalogue (deactivate, never delete), quotations with server-side totals, numbering `QT-YYYY-NNNN`, versions, price/name/tax **snapshots**, status flow Draft→Sent→Accepted/Rejected/Expired, **PDF** (OpenPDF) |
| **F Import/Export** | `.xlsx`/`.csv` import with templates, header/type/size/magic-byte checks, formula rejection, preview, row-level errors + downloadable problem report, duplicate review, one transaction; filtered CSV/Excel export of leads/customers/deals/quotations/reports; PDF for reports; CSV-injection-safe |
| **G Attachments** | Allow-list + size limit (configurable), content sniffing (not browser MIME), UUID storage names outside the web root, permission-checked download, audit on upload/delete |
| **J Duplicate detection** | Normalised email/phone (+ company+name) check on create, import and conversion; role-limited details; override needs a reason and is logged; never auto-merges |
| Reports | Lead, customer, deal, revenue, forecast, activity, quotation, team-performance with charts + tables |
| Search & filters | Global search; per-module filters, sorting, pagination; filters preserved in links |
| Settings | Users/roles, lookups (sources, industries, task types, loss reasons), stage probabilities, reminder/inactivity thresholds, attachment limits, customer-segment rules, lead transition rules |
| Audit trail | `audit_logs` (actor, action, entity, summary, before/after text). Read-only in the UI (admin + authorised managers) and **immutable in the DB** via triggers |
| Security | CSRF on all forms, BCrypt, parameterised JPA/JDBC, escaped output, strict CSP (no inline scripts), secure headers, session fixation protection, no stack traces, secrets only from env |

### Design notes / deliberate choices
* **Schema is owned by the SQL scripts** (`spring.jpa.hibernate.ddl-auto=none`), so what you review is what runs.
* **Duplicates are warnings, not unique constraints**, because shared phone numbers / generic company mailboxes are legitimate (as the synopsis says). Uniqueness *is* enforced for usernames, emails, SKUs and quotation number+version.
* **Quotation PDFs print amounts as "INR …"** because the PDF base fonts have no ₹ glyph; the web UI uses ₹ (configurable under Settings).
* Quotation e-mailing is out of scope (per the synopsis): "Mark as Sent" records that it was issued.
* Scheduled jobs use the app timezone; sample data timestamps use the MySQL server clock.

## 6. Tests
`mvn test` runs the unit tests in `src/test` (quotation maths, forecast weighting, normalisation, Indian number format, CSV-injection guard,
password policy, file-name safety, attachment content check).

## 7. Honest verification status — please read
This project was assembled in a sandbox **without access to Maven Central**, so the Spring Boot application itself could **not be
compiled or started there**. What *was* verified, and what was not:

| Verified in the sandbox | How |
|---|---|
| All SQL scripts | Executed on a real MariaDB 10.11: schema, constraints, reference + demo data, both stored-procedure/trigger scripts, audit-immutability trigger, the one-shot installer |
| All 26 dashboard/report/forecast SQL queries | Executed against the demo data with `ONLY_FULL_GROUP_BY` enabled (as in MySQL 8) |
| Pure-Java logic | 10 JUnit 5 tests actually executed and passing |
| Java syntax | Every source file parsed with `javac` (no syntax errors) |
| Cross-checks | Script verifying all 225 entity fields map to existing columns, derived-query property names exist, every controller view has a template, all 169 template fragment references exist, templates are tag/brace balanced |

| **Not** verified | Why it matters |
|---|---|
| `mvn compile` / full type-check against Spring, JPA, POI, OpenPDF | Library jars were unreachable; subtle generic/typing errors could remain |
| Application start-up, Hibernate mapping validation at runtime, Spring Data query-method parsing | needs the real classpath + DB |
| Thymeleaf rendering of the 50 templates in a browser, JS behaviour, PDF/Excel output | needs a running app |

**First run:** `cd application && mvn clean package`. If the compiler or Thymeleaf reports anything, it will be a small, local fix
(a missing import or a template expression) — send me the message and I'll correct it. I have deliberately kept the code simple and
conventional (constructor injection, derived queries, `Specification` filters, no reflection tricks) to keep that surface small.

## 8. Troubleshooting
* `Could not resolve placeholder 'DB_PASSWORD'` → set the environment variable (see §3).
* `Access denied for user` / `Unknown database` → run the scripts in §2 and check `DB_USERNAME`/`DB_NAME`.
* Login says invalid credentials → the demo hash is for `Password@123`; re-run `03_reference_data.sql` after `02` to reset.
* Uploads fail → check `APP_STORAGE_DIR` is writable; allowed types/size are under *Admin ▸ Settings*.
* Times look shifted → set `APP_TIMEZONE` and make sure the MySQL server timezone matches.

## 9. Start-up errors seen on Windows / IntelliJ
* **`Access denied for user 'root'@'localhost' (using password: NO)`** → `DB_PASSWORD` is empty. In IntelliJ: *Run ▸ Edit Configurations ▸ SalesFlow ▸ Environment variables* and set `DB_PASSWORD` to your real MySQL root password (the shipped value is blank on purpose). Also make sure you ran the scripts in `database/` so the `salesflow` database exists.
* **`Port 8080 was already in use`** → another app is running there. SalesFlow now defaults to **8081**; open <http://localhost:8081>. Or stop the other process / set `SERVER_PORT`.
