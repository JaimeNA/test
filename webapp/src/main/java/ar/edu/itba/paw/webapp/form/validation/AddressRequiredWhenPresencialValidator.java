package ar.edu.itba.paw.webapp.form.validation;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.webapp.form.TutorPublishForm;

public class AddressRequiredWhenPresencialValidator
        implements ConstraintValidator<AddressRequiredWhenPresencial, TutorPublishForm> {

    private static final String ADDRESS_PROPERTY = "address";

    @Override
    public boolean isValid(final TutorPublishForm form, final ConstraintValidatorContext context) {
        if (!form.getModalities().contains(Modality.PRESENCIAL)) {
            return true;
        }
        final String address = form.getAddress();
        if (address != null && !address.isEmpty()) {
            return true;
        }

        // Reportado sobre address para que el error salga al lado del campo.
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode(ADDRESS_PROPERTY)
                .addConstraintViolation();
        return false;
    }
}
