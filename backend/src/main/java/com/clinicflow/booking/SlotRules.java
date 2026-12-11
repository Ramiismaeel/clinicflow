package com.clinicflow.booking;

import java.time.Duration;
import java.util.Objects;

/**
 * The booking rules for slot generation, in one place.
 *
 * @param grid      distance between slot starts, counted from the start of each working window
 * @param minNotice how far ahead of now a slot must start at the earliest (inclusive)
 * @param horizon   how far ahead of now a slot may start at the latest (inclusive); real elapsed
 *                  time, so 30 days are exactly 30 × 24 hours even across a DST change
 */
record SlotRules(Duration grid, Duration minNotice, Duration horizon) {

    /** 15-minute grid, at least 1 hour notice, at most 30 days ahead (docs/decisions.md). */
    static final SlotRules DEFAULT = new SlotRules(Duration.ofMinutes(15), Duration.ofHours(1), Duration.ofDays(30));

    SlotRules {
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(minNotice, "minNotice");
        Objects.requireNonNull(horizon, "horizon");
        if (!grid.isPositive()) {
            throw new IllegalArgumentException("grid must be positive");
        }
        if (minNotice.isNegative() || horizon.compareTo(minNotice) < 0) {
            throw new IllegalArgumentException("need 0 <= minNotice <= horizon");
        }
    }
}
