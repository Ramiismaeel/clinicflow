-- CF-16: the services a business offers. Tenant table (ADR-001): every query is filtered by
-- tenant_id. The checks repeat the API validation as a last line of defense. Constraint names
-- are explicit because the service layer translates the name conflict by name into a 409.

CREATE TABLE service (
    id               uuid        PRIMARY KEY,
    tenant_id        uuid        NOT NULL,
    name             text        NOT NULL,
    description      text,
    duration_minutes integer     NOT NULL,
    price_cents      integer,
    active           boolean     NOT NULL DEFAULT true,
    created_at       timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_service_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    -- Target of the composite foreign keys from staff_service and booking (ADR-001).
    CONSTRAINT uk_service_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT ck_service_name CHECK (char_length(name) BETWEEN 1 AND 100),
    CONSTRAINT ck_service_description CHECK (description IS NULL OR char_length(description) <= 500),
    -- 15-minute slot grid, at most 8 hours.
    CONSTRAINT ck_service_duration CHECK (duration_minutes BETWEEN 15 AND 480 AND duration_minutes % 15 = 0),
    CONSTRAINT ck_service_price CHECK (price_cents IS NULL OR price_cents >= 0)
);

-- One name per business, case-insensitive ("Haircut" and "haircut" clash). Also serves the
-- list, which is sorted by lower(name).
CREATE UNIQUE INDEX uk_service_tenant_name ON service (tenant_id, lower(name));
