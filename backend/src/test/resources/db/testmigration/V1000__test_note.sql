-- Test-only table (CF-15): proves the tenant filter before the first real tenant table exists.
-- Lives in src/test, so it never reaches the dev or prod database. High version number so it
-- always runs after the real migrations.
CREATE TABLE test_note (
    id        uuid PRIMARY KEY,
    tenant_id uuid NOT NULL,
    text      text NOT NULL,
    CONSTRAINT fk_test_note_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id)
);
