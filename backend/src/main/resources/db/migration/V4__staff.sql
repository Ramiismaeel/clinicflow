-- CF-17: staff members and the services each one offers. Both are tenant tables (ADR-001).

CREATE TABLE staff_member (
    id         uuid        PRIMARY KEY,
    tenant_id  uuid        NOT NULL,
    name       text        NOT NULL,
    title      text,
    active     boolean     NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_staff_member_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    -- Target of the composite foreign keys from staff_service, working_hours and booking.
    CONSTRAINT uk_staff_member_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT ck_staff_member_name CHECK (char_length(name) BETWEEN 1 AND 100),
    CONSTRAINT ck_staff_member_title CHECK (title IS NULL OR char_length(title) BETWEEN 1 AND 100)
);

-- Which staff member offers which service. The composite foreign keys make a link between two
-- businesses impossible: staff and service must both belong to the row's tenant_id.
CREATE TABLE staff_service (
    tenant_id  uuid NOT NULL,
    staff_id   uuid NOT NULL,
    service_id uuid NOT NULL,
    CONSTRAINT pk_staff_service PRIMARY KEY (staff_id, service_id),
    CONSTRAINT fk_staff_service_staff FOREIGN KEY (tenant_id, staff_id)
        REFERENCES staff_member (tenant_id, id),
    CONSTRAINT fk_staff_service_service FOREIGN KEY (tenant_id, service_id)
        REFERENCES service (tenant_id, id)
);

-- "Who offers this service?" (slot search, CF-19) and the service-side foreign key.
CREATE INDEX ix_staff_service_tenant_service ON staff_service (tenant_id, service_id);
