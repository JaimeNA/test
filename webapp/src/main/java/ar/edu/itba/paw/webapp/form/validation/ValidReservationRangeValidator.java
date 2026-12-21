package ar.edu.itba.paw.webapp.form.validation;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import ar.edu.itba.paw.webapp.form.ReservationSearchForm;

/** Checks {@link ValidReservationRange}. */
public class ValidReservationRangeValidator
        implements ConstraintValidator<ValidReservationRange, ReservationSearchForm> {

    @Override
    public boolean isValid(final ReservationSearchForm form, final ConstraintValidatorContext context) {
        if (form.getFrom() == null || form.getTo() == null || form.getTo().isAfter(form.getFrom())) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("to").addConstraintViolation();
        return false;
    }
}
