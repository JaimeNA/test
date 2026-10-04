package ar.edu.itba.paw.webapp.form.validation;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import ar.edu.itba.paw.webapp.form.ReservationForm;

public class MaxDurationValidator implements ConstraintValidator<MaxDuration, ReservationForm> {

    private static final int MINUTES_PER_HOUR = 60;

    private int slotMinutes;

    private int maxBlocks;

    @Override
    public void initialize(final MaxDuration constraint) {
        slotMinutes = constraint.slotMinutes();
        maxBlocks = constraint.hours() * MINUTES_PER_HOUR / slotMinutes;
    }

    /**
     * Missing ends are {@code @NotNull}'s to report, and an empty or inverted
     * run is refused by the service as a span the agenda does not cover: this
     * only caps how long a run may be.
     */
    @Override
    public boolean isValid(final ReservationForm form, final ConstraintValidatorContext context) {
        if (form == null || form.getFromSlot() == null || form.getToSlot() == null) {
            return true;
        }
        if (form.getToSlot() - form.getFromSlot() <= maxBlocks) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("toSlot")
                .addConstraintViolation();
        return false;
    }
}
