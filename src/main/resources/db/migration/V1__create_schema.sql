-- Smart Work Allocation System: schema from the Database Module Guide

CREATE TABLE organization (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(150) NOT NULL,
    code          VARCHAR(30)  NOT NULL UNIQUE,
    age_threshold INT          NOT NULL DEFAULT 40 CHECK (age_threshold > 0),
    active        BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE login_account (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organization_id BIGINT       NOT NULL REFERENCES organization (id),
    email           VARCHAR(150) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(10)  NOT NULL CHECK (role IN ('ADMIN', 'USER')),
    status          VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISABLED'))
);

CREATE TABLE employee (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organization_id BIGINT       NOT NULL REFERENCES organization (id),
    account_id      BIGINT       NOT NULL UNIQUE REFERENCES login_account (id),
    full_name       VARCHAR(100) NOT NULL,
    date_of_birth   DATE         NOT NULL,
    availability    VARCHAR(10)  NOT NULL DEFAULT 'AVAILABLE' CHECK (availability IN ('AVAILABLE', 'ON_LEAVE')),
    work_state      VARCHAR(10)  NOT NULL DEFAULT 'FREE' CHECK (work_state IN ('FREE', 'BUSY'))
);

CREATE TABLE work_queue (
    employee_id     BIGINT PRIMARY KEY REFERENCES employee (id),
    organization_id BIGINT NOT NULL REFERENCES organization (id),
    position        BIGINT NOT NULL,
    CONSTRAINT uq_queue_org_position UNIQUE (organization_id, position)
);

CREATE TABLE task (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organization_id BIGINT       NOT NULL REFERENCES organization (id),
    title           VARCHAR(150) NOT NULL,
    work_type       VARCHAR(10)  NOT NULL CHECK (work_type IN ('HEAVY', 'LIGHT')),
    status          VARCHAR(15)  NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED')),
    created_by      BIGINT       NOT NULL REFERENCES login_account (id)
);

CREATE TABLE allocation (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organization_id BIGINT      NOT NULL REFERENCES organization (id),
    task_id         BIGINT      NOT NULL UNIQUE REFERENCES task (id),
    employee_id     BIGINT      NOT NULL REFERENCES employee (id),
    allocated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at    TIMESTAMPTZ
);

CREATE TABLE leave_log (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organization_id BIGINT      NOT NULL REFERENCES organization (id),
    employee_id     BIGINT      NOT NULL REFERENCES employee (id),
    new_status      VARCHAR(10) NOT NULL CHECK (new_status IN ('AVAILABLE', 'ON_LEAVE')),
    changed_by      BIGINT      NOT NULL REFERENCES login_account (id),
    changed_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_login_account_org ON login_account (organization_id);
CREATE INDEX idx_employee_org      ON employee (organization_id);
CREATE INDEX idx_task_org_status   ON task (organization_id, status);
CREATE INDEX idx_allocation_emp    ON allocation (employee_id);
CREATE INDEX idx_allocation_org    ON allocation (organization_id);
CREATE INDEX idx_leave_log_emp     ON leave_log (employee_id);
