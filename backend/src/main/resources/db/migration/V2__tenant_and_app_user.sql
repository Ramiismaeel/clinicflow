-- CF-13: a business (tenant) and its owner account.
-- Both tables are global (no tenant filter, ADR-001). Constraint names are explicit because
-- the services translate unique violations by name into 409 responses.

CREATE TABLE tenant (
    id         uuid        PRIMARY KEY,
    name       text        NOT NULL,
    slug       text        NOT NULL,
    timezone   text        NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uk_tenant_slug UNIQUE (slug)
);

CREATE TABLE app_user (
    id            uuid        PRIMARY KEY,
    tenant_id     uuid        NOT NULL,
    email         text        NOT NULL,
    password_hash text        NOT NULL,
    role          text        NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_app_user_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT uk_app_user_email UNIQUE (email),
    -- Every code path (password today, Google sign-in later) must store the normalized email.
    CONSTRAINT ck_app_user_email_normalized CHECK (email = lower(btrim(email))),
    CONSTRAINT ck_app_user_role CHECK (role IN ('OWNER'))
);

-- One owner per tenant.
CREATE UNIQUE INDEX uk_app_user_owner_per_tenant ON app_user (tenant_id) WHERE role = 'OWNER';
