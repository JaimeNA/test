package ar.edu.itba.paw.webapp.form.validation;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.webapp.form.TutorProfileForm;

/**
 * A presencial tutor must pick a neighborhood. That the picked id is a real
 * catalog entry is guaranteed downstream (the {@code <select>} only offers
 * catalog ids, the FK rejects anything else, and the service turns an unknown
 * id into a domain error), so this validator only checks that a choice was made.
 */
public class NeighborhoodRequiredWhenPresencialValidator
        implements ConstraintValidator<NeighborhoodRequiredWhenPresencial, TutorProfileForm> {

    private static final String NEIGHBORHOOD_PROPERTY = "neighborhoodId";

    @Override
    public boolean isValid(final TutorProfileForm form, final ConstraintValidatorContext context) {
        if (!form.getModalities().contains(Modality.PRESENCIAL) || form.getNeighborhoodId() != null) {
            return true;
        }

        // Reported on neighborhoodId so the error shows next to the field.
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode(NEIGHBORHOOD_PROPERTY)
                .addConstraintViolation();
        return false;
    }
}
