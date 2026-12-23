# Smart Work Allocation System - Backend

Roles: SUPER_ADMIN (manages all admins, above every organization), ADMIN, USER.

Steps done: B1 (skeleton, Flyway), B2 (authentication), B3 (Swagger - auto-generated from the
controllers/DTOs below, see Swagger UI), B4 (employee + leave), B5 (task + allocation engine),
B6 (completion + pending assignment), B7 (history + dashboard).

Not done yet: B8 hardening extras beyond what's noted below (a dedicated concurrency test,
an organization-isolation test, a Postman collection) and the optional suggestions S3/S5/S6
from the guide (refresh tokens, push notifications, admin audit log).

## Run locally
1. Start PostgreSQL:  `docker compose up -d`   (creates database `swa`, user `swa_app`)
2. Run the app (needs JDK 17+ and Maven, or open the folder in IntelliJ):  `mvn spring-boot:run`
   - The `dev` profile is the default. Flyway builds the 7 tables and loads sample data (V100).
3. Swagger UI: http://localhost:8080/swagger-ui.html

## Try login (sample password for every account: Admin@123)
    curl -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
         -d '{"email":"admin@demo.com","password":"Admin@123"}'

Accounts: admin@demo.com (ADMIN), a@demo.com, b@demo.com, c@demo.com, d@demo.com (USER)

## B2 done-check
- Admin token on GET /api/admin/employees -> 200, same token on GET /api/user/me -> 403
- User token on GET /api/user/me -> 200, same token on GET /api/admin/employees -> 403
- No token -> 401, wrong password -> 401 with the same generic message

(The temporary `/api/admin/ping` / `/api/user/ping` probe from B2 has been deleted now that
real admin/user controllers exist, as the guide's B4 step says to.)

## API (see Swagger UI for the full contract with request/response shapes)

Shared: `POST /api/auth/login`, `GET /api/auth/me`

Admin (`ROLE_ADMIN`, under `/api/admin`):
- `POST /employees`, `GET /employees`, `GET/PUT /employees/{id}`, `DELETE /employees/{id}`,
  `PATCH /employees/{id}/availability`
- `POST /tasks`, `GET /tasks?status=`, `PUT /tasks/{id}/complete`
- `GET /queue`
- `GET /allocations?employeeId=&status=&from=&to=&page=&size=`
- `GET /dashboard`

Super admin (`ROLE_SUPER_ADMIN`, under `/api/super`; has no organization):
- `GET /organizations` (to pick an organizationId)
- `POST /admins`, `GET /admins?organizationId=&status=`, `GET/PUT /admins/{id}` (email),
  `PATCH /admins/{id}/status` (ACTIVE/DISABLED), `DELETE /admins/{id}` (deactivate),
  `PUT /admins/{id}/password` (reset)
- The last active admin of an organization cannot be disabled (422).
- Ids of USER or SUPER_ADMIN accounts answer 404 here, so this API can only touch ADMIN logins.

User (`ROLE_USER`, under `/api/user`):
- `GET /me`, `GET /tasks/current`, `PUT /tasks/{id}/complete`, `GET /history`

## The age rule (not spelled out in the spec, decided here)

Each organization has one `age_threshold` (default 40, see the `organization` table). The
allocation engine uses it as a hard split with no overlap:
- **HEAVY** task -> only someone whose age is **at or under** the threshold.
- **LIGHT** task -> only someone **strictly over** the threshold.

So a 40-year-old is HEAVY-eligible but not LIGHT-eligible; a 41-year-old is the other way
round. This is what the guide's testing checklist ("age boundary: 39, 40 and 41 for HEAVY and
LIGHT tasks") is built to exercise. If the real rule is different (e.g. LIGHT work open to
everyone), change `AllocationService.ageFits(...)` - it's the one place this lives.

## The allocation engine (M6) and its locking

`AllocationService` runs on: task creation, task completion (admin force-complete or the
user's own "mark completed"), and an employee returning from leave. Every one of those paths
starts by taking a `PESSIMISTIC_WRITE` lock on the organization's own row
(`OrganizationRepository.lockById`) for the rest of the transaction, before it reads the queue
or touches any task/employee/allocation row. That serializes every allocation-affecting
request for one organization, so two tasks created at the same instant can never be handed to
the same free person - this is the "row lock inside one transaction" the guide asks for,
done at organization granularity rather than per-queue-row, which keeps the code (and the
concurrency test you write against it) simple.

Within that lock, the engine walks the queue in position order, skips anyone `ON_LEAVE`,
`BUSY`, or the wrong age for the task, and assigns the first fit. Deactivating an employee
only removes their queue row (`work_queue`); their `employee` row and all their `allocation`
history stay, so a deactivated person is invisible to the engine and the admin employee list
on a fresh look, but `GET /api/admin/allocations` still shows their old work when it's in the
page range you asked for or you filter by their employee id.

## The first super admin
There is no built-in super admin and no default password. The first one is created at startup from two
settings, only when no super admin exists yet:

    SUPER_ADMIN_EMAIL=you@example.com
    SUPER_ADMIN_PASSWORD=<at least 8 characters>

PowerShell example for a local run:

    $env:SUPER_ADMIN_EMAIL="super@swa.com"; $env:SUPER_ADMIN_PASSWORD="Choose-Your-Own-1"; mvn spring-boot:run

Migration `V101__add_super_admin_role.sql` widens `login_account.role` and allows a null `organization_id`
for the super admin only (a check constraint enforces that everybody else has one). Number any
further migrations V102 or higher.

## Settings (environment variables)
DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET (32+ characters), SUPER_ADMIN_EMAIL, SUPER_ADMIN_PASSWORD.
The dev profile has safe local defaults except for the super admin.

## Faculty, accept/reject and reports

| Who | Call |
|---|---|
| Admin | `POST/GET /api/admin/faculty`, `PUT/DELETE /api/admin/faculty/{id}`, `PUT .../{id}/activate`, `PUT .../{id}/password` |
| Admin | `POST /api/admin/employees` with `canHeavy`, `canLight` |
| Admin | `POST /api/admin/tasks` with `title, description, facultyId, startAt, dueAt, workType, employeeId?` |
| Admin | `PUT /api/admin/tasks/{id}/assign` with `employeeId` |
| Admin | `GET /api/admin/reports/tasks.xlsx` (`employeeId, facultyId, from, to, dateField, outcome`) |
| Super admin | `GET /api/super/reports/tasks.xlsx?organizationId=` plus the same filters |
| Employee app | `GET /api/user/tasks/current`, `PUT /api/user/tasks/{id}/accept`, `/reject` (`{"reason": "..."}`), `/complete` |
| Faculty app | `GET /api/faculty/tasks` |

Task status: `PENDING` (no one) → `ASSIGNED` (waiting for an answer) → `IN_PROGRESS` (accepted) → `COMPLETED`.
