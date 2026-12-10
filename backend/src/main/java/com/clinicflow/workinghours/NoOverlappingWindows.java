package com.clinicflow.workinghours;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * Windows on the same day must not overlap. Touching is fine (09:00–12:00 and 12:00–17:00). Each
 * window that starts inside an earlier one is reported by its index, e.g. {@code windows[2]}.
 * Malformed windows are skipped here; their own constraints report them.
 */
@Constraint(validatedBy = NoOverlappingWindows.Validator.class)
@Documented
@Target(TYPE)
@Retention(RUNTIME)
public @interface NoOverlappingWindows {

    String message() default "Overlaps another window on the same day.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<NoOverlappingWindows, WorkingHoursRequest> {

        @Override
        public boolean isValid(WorkingHoursRequest request, ConstraintValidatorContext context) {
            if (request == null || request.windows() == null) {
                return true;
            }
            List<TimeWindow> windows = request.windows();
            // Indexes of the well-formed windows, sorted by day and start (stable: equal windows
            // keep their input order, so the later duplicate is the one reported).
            List<Integer> sorted = IntStream.range(0, windows.size())
                    .filter(i -> windows.get(i) != null && windows.get(i).wellFormed())
                    .boxed()
                    .sorted(Comparator.comparing((Integer i) -> windows.get(i).dayOfWeek())
                            .thenComparing(i -> windows.get(i).start()))
                    .toList();

            boolean valid = true;
            // The window with the latest end so far on the current day: a window inside a long
            // one must still clash with the windows after it.
            TimeWindow latest = null;
            for (int i : sorted) {
                TimeWindow window = windows.get(i);
                boolean sameDay = latest != null && latest.dayOfWeek().equals(window.dayOfWeek());
                if (sameDay && window.start().isBefore(latest.end())) {
                    if (valid) {
                        context.disableDefaultConstraintViolation();
                        valid = false;
                    }
                    context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                            .addPropertyNode("windows")
                            .addBeanNode().inIterable().atIndex(i)
                            .addConstraintViolation();
                }
                if (!sameDay || window.end().isAfter(latest.end())) {
                    latest = window;
                }
            }
            return valid;
        }
    }
}
