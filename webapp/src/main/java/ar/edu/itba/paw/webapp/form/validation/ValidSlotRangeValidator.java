package ar.edu.itba.paw.webapp.form.validation;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import ar.edu.itba.paw.webapp.form.SlotRangeForm;

/** Checks {@link ValidSlotRange}. */
public class ValidSlotRangeValidator implements ConstraintValidator<ValidSlotRange, SlotRangeForm> {

    private int maxDays;

    @Override
    public void initialize(final ValidSlotRange constraint) {
        this.maxDays = constraint.maxDays();
    }

    @Override
    public boolean isValid(final SlotRangeForm form, final ConstraintValidatorContext context) {
        if (form.getTo() == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        if (form.getFrom() == null) {
            return reject(context, "{api.validation.slots.fromRequired}", "from");
        }
        if (!form.getTo().isAfter(form.getFrom())) {
            return reject(context, "{api.validation.slots.order}", "to");
        }
        if (form.getTo().isAfter(form.getFrom().plusDays(maxDays))) {
            return reject(context, "{api.validation.slots.maxDays}", "to");
        }
        return true;
    }

    private static boolean reject(final ConstraintValidatorContext context, final String message,
                                  final String field) {
        context.buildConstraintViolationWithTemplate(message).addPropertyNode(field).addConstraintViolation();
        return false;
    }
}
