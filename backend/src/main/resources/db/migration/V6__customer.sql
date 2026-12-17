-- CF-20: guests who booked at a business. Tenant table (ADR-001): the same person booking at two
-- businesses is two unrelated rows. No login; found or created by email when booking.

CREATE TABLE customer (
    id         uuid        PRIMARY KEY,
    tenant_id  uuid        NOT NULL,
    name       text        NOT NULL,
    email      text        NOT NULL,
    phone      text,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_customer_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    -- Target of the composite foreign key from booking.
    CONSTRAINT uk_customer_tenant_id UNIQUE (tenant_id, id),
    -- Find-or-create relies on this key (INSERT ... ON CONFLICT).
    CONSTRAINT uk_customer_tenant_email UNIQUE (tenant_id, email),
    CONSTRAINT ck_customer_name CHECK (char_length(name) BETWEEN 1 AND 100),
    CONSTRAINT ck_customer_email_normalized CHECK (email = lower(btrim(email))),
    CONSTRAINT ck_customer_phone CHECK (phone IS NULL OR char_length(phone) BETWEEN 1 AND 30)
);
