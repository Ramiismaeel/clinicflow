package com.clinicflow.workinghours;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

import org.hibernate.annotations.JdbcType;
import org.hibernate.type.descriptor.jdbc.LocalTimeJdbcType;

import com.clinicflow.tenant.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One row of {@code working_hours}: a staff member works on {@code dayOfWeek} from {@code startTime}
 * to {@code endTime}, local time in the tenant's timezone (ADR-003). A day can have several windows
 * (e.g. a lunch break between two). Never updated: a new week replaces all rows.
 */
@Entity
@Table(name = "working_hours")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkingWindow extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "staff_id", nullable = false, updatable = false)
    private UUID staffId;

    @Convert(converter = IsoDayOfWeekConverter.class)
    @Column(name = "day_of_week", nullable = false, updatable = false)
    private DayOfWeek dayOfWeek;

    // LocalTimeJdbcType passes the LocalTime to the driver as is. The default TIME binding applies
    // hibernate.jdbc.time_zone=UTC and would shift a wall-clock time by the JVM's offset (09:00 in
    // Berlin was stored as 08:00). Checked by WorkingHoursIntegrationTest.
    @JdbcType(LocalTimeJdbcType.class)
    @Column(name = "start_time", nullable = false, updatable = false)
    private LocalTime startTime;

    @JdbcType(LocalTimeJdbcType.class)
    @Column(name = "end_time", nullable = false, updatable = false)
    private LocalTime endTime;

    WorkingWindow(UUID staffId, DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
        this.staffId = staffId;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
    }
}
