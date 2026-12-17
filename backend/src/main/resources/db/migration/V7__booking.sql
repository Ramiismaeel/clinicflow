-- CF-20: bookings. Tenant table (ADR-001). start_at and end_at are fixed points in time (ADR-003).
-- The exclusion constraint that makes double booking impossible under concurrency follows in
-- CF-21 (ADR-002).

CREATE TABLE booking (
    id          uuid        PRIMARY KEY,
    tenant_id   uuid        NOT NULL,
    staff_id    uuid        NOT NULL,
    service_id  uuid        NOT NULL,
    customer_id uuid        NOT NULL,
    start_at    timestamptz NOT NULL,
    end_at      timestamptz NOT NULL,
    status      text        NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_booking_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    -- Composite: staff, service and customer must all belong to the booking's tenant.
    CONSTRAINT fk_booking_staff FOREIGN KEY (tenant_id, staff_id)
        REFERENCES staff_member (tenant_id, id),
    CONSTRAINT fk_booking_service FOREIGN KEY (tenant_id, service_id)
        REFERENCES service (tenant_id, id),
    CONSTRAINT fk_booking_customer FOREIGN KEY (tenant_id, customer_id)
        REFERENCES customer (tenant_id, id),
    CONSTRAINT ck_booking_order CHECK (start_at < end_at),
    CONSTRAINT ck_booking_status CHECK (status IN ('CONFIRMED', 'CANCELLED'))
);

-- "Is this staff member busy then?" (overlap check); also backs the staff foreign key.
CREATE INDEX ix_booking_tenant_staff_start ON booking (tenant_id, staff_id, start_at);
