-- DEV ONLY sample data. Password for every account: Admin@123
INSERT INTO organization (name, code, age_threshold) VALUES ('Demo Organization', 'DEMO', 40);

INSERT INTO login_account (organization_id, email, password_hash, role)
SELECT o.id, v.email, '$2b$10$Pk6CfI8D6zFvBsd/uRE37OJ6Ie9IQRGnQTw8e4ffWfg.Sh8NlBxay', v.role
FROM organization o,
     (VALUES ('admin@demo.com','ADMIN'), ('a@demo.com','USER'), ('b@demo.com','USER'),
             ('c@demo.com','USER'),     ('d@demo.com','USER')) AS v(email, role)
WHERE o.code = 'DEMO';

INSERT INTO employee (organization_id, account_id, full_name, date_of_birth)
SELECT a.organization_id, a.id, v.full_name, v.dob::date
FROM login_account a
JOIN (VALUES ('a@demo.com','A','1998-06-15'), ('b@demo.com','B','1994-02-20'),
             ('c@demo.com','C','1980-09-09'), ('d@demo.com','D','1990-11-30')) AS v(email, full_name, dob)
  ON v.email = a.email;

INSERT INTO work_queue (employee_id, organization_id, position)
SELECT e.id, e.organization_id, ROW_NUMBER() OVER (ORDER BY e.full_name)
FROM employee e;
