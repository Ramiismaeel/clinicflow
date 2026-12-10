-- CF-18: weekly working hours, several windows per weekday and staff member. Tenant table
-- (ADR-001). Times are local time in tenant.timezone (ADR-003); slot search (CF-19) turns them
-- into instants. The checks repeat the API validation as a last line of defense; overlapping
-- windows on the same day are rejected by the API only.

CREATE TABLE working_hours (
    id          uuid     PRIMARY KEY,
    tenant_id   uuid     NOT NULL,
    staff_id    uuid     NOT NULL,
    -- ISO weekday: 1 = Monday ... 7 = Sunday.
    day_of_week smallint NOT NULL,
    start_time  time     NOT NULL,
    end_time    time     NOT NULL,
    CONSTRAINT fk_working_hours_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    -- Composite: a window can only belong to a staff member of the same tenant.
    CONSTRAINT fk_working_hours_staff FOREIGN KEY (tenant_id, staff_id)
        REFERENCES staff_member (tenant_id, id),
    CONSTRAINT ck_working_hours_day CHECK (day_of_week BETWEEN 1 AND 7),
    -- No window crosses midnight.
    CONSTRAINT ck_working_hours_order CHECK (start_time < end_time),
    -- 15-minute slot grid, no seconds.
    CONSTRAINT ck_working_hours_grid CHECK (
        extract(minute FROM start_time) % 15 = 0 AND extract(second FROM start_time) = 0
        AND extract(minute FROM end_time) % 15 = 0 AND extract(second FROM end_time) = 0)
);

-- A staff member's week in display order (GET and slot search); also backs the staff foreign key.
CREATE INDEX ix_working_hours_tenant_staff ON working_hours (tenant_id, staff_id, day_of_week, start_time);
