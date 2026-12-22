-- Super admin: a login that belongs to no organization and manages all ADMIN logins.
-- Numbered V101 (not V2) so it also applies on databases that already ran the dev sample data (V100).
-- Later migrations must be numbered V102 or higher.

-- 'SUPER_ADMIN' is 11 characters, the old column was VARCHAR(10).
ALTER TABLE login_account ALTER COLUMN role TYPE VARCHAR(15);

-- Drop the old "role IN ('ADMIN','USER')" check whatever it is named.
DO $$
DECLARE c record;
BEGIN
    FOR c IN
        SELECT conname FROM pg_constraint
        WHERE conrelid = 'login_account'::regclass
          AND contype = 'c'
          AND pg_get_constraintdef(oid) LIKE '%role%'
    LOOP
        EXECUTE format('ALTER TABLE login_account DROP CONSTRAINT %I', c.conname);
    END LOOP;
END $$;

ALTER TABLE login_account
    ADD CONSTRAINT login_account_role_check CHECK (role IN ('SUPER_ADMIN', 'ADMIN', 'USER'));

-- A super admin has no organization; everyone else must have one.
ALTER TABLE login_account ALTER COLUMN organization_id DROP NOT NULL;

ALTER TABLE login_account
    ADD CONSTRAINT login_account_org_by_role CHECK (
        (role = 'SUPER_ADMIN' AND organization_id IS NULL)
        OR (role <> 'SUPER_ADMIN' AND organization_id IS NOT NULL));
