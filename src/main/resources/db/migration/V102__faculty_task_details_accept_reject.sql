-- Faculty role, task details, accept/reject, and per-employee heavy/light settings.

ALTER TABLE login_account DROP CONSTRAINT login_account_role_check;
ALTER TABLE login_account
    ADD CONSTRAINT login_account_role_check CHECK (role IN ('SUPER_ADMIN', 'ADMIN', 'USER', 'FACULTY'));

CREATE TABLE faculty (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organization_id BIGINT       NOT NULL REFERENCES organization (id),
    account_id      BIGINT       NOT NULL UNIQUE REFERENCES login_account (id),
    full_name       VARCHAR(100) NOT NULL
);
CREATE INDEX idx_faculty_org ON faculty (organization_id);

-- Existing employees keep the behaviour of the old age rule. Admins can change it afterwards.
ALTER TABLE employee ADD COLUMN can_heavy BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE employee ADD COLUMN can_light BOOLEAN NOT NULL DEFAULT TRUE;
UPDATE employee e
SET can_heavy = date_part('year', age(e.date_of_birth)) <= o.age_threshold,
    can_light = date_part('year', age(e.date_of_birth)) >  o.age_threshold
FROM organization o
WHERE o.id = e.organization_id;
ALTER TABLE employee ADD CONSTRAINT employee_some_work_type CHECK (can_heavy OR can_light);

-- New task columns are nullable so that old tasks stay valid.
ALTER TABLE task ADD COLUMN description VARCHAR(2000);
ALTER TABLE task ADD COLUMN faculty_id  BIGINT REFERENCES faculty (id);
ALTER TABLE task ADD COLUMN start_at    TIMESTAMPTZ;
ALTER TABLE task ADD COLUMN due_at      TIMESTAMPTZ;
ALTER TABLE task ADD COLUMN created_at  TIMESTAMPTZ NOT NULL DEFAULT now();
UPDATE task t SET created_at = a.allocated_at FROM allocation a WHERE a.task_id = t.id;
ALTER TABLE task ADD CONSTRAINT task_time_order CHECK (due_at IS NULL OR start_at IS NULL OR due_at > start_at);

ALTER TABLE task DROP CONSTRAINT task_status_check;
ALTER TABLE task ADD CONSTRAINT task_status_check
    CHECK (status IN ('PENDING', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED'));

ALTER TABLE allocation ADD COLUMN accepted_at   TIMESTAMPTZ;
ALTER TABLE allocation ADD COLUMN rejected_at   TIMESTAMPTZ;
ALTER TABLE allocation ADD COLUMN reject_reason VARCHAR(500);
UPDATE allocation SET accepted_at = allocated_at;

-- A task can now have several allocations (one per rejection), but only one that is not rejected.
ALTER TABLE allocation DROP CONSTRAINT allocation_task_id_key;
CREATE UNIQUE INDEX uq_allocation_active_task ON allocation (task_id) WHERE rejected_at IS NULL;
CREATE INDEX idx_allocation_task ON allocation (task_id);
