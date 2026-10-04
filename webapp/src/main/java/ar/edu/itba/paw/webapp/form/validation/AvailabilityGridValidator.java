package ar.edu.itba.paw.webapp.form.validation;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

public class AvailabilityGridValidator implements ConstraintValidator<AvailabilityGrid, boolean[][]> {

    public static final int MINUTES_PER_DAY = 24 * 60;
    public static final int DAYS_PER_WEEK = 7;

    private int slotMinutes;

    @Override
    public void initialize(final AvailabilityGrid constraint) {
        slotMinutes = constraint.slotMinutes();
        if (slotMinutes <= 0 || MINUTES_PER_DAY % slotMinutes != 0) {
            throw new IllegalArgumentException("slotMinutes must divide a day evenly: " + slotMinutes);
        }
    }

    @Override
    public boolean isValid(final boolean[][] grid, final ConstraintValidatorContext context) {
        if (grid == null || grid.length != DAYS_PER_WEEK) {
            return false;
        }
        boolean any = false;
        for (final boolean[] day : grid) {
            if (day == null || day.length != MINUTES_PER_DAY / slotMinutes) {
                return false;
            }
            for (final boolean slot : day) {
                any |= slot;
            }
        }
        return any;
    }
}