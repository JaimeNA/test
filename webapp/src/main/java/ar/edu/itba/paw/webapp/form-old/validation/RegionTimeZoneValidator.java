package ar.edu.itba.paw.webapp.form.validation;

import java.time.ZoneId;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import ar.edu.itba.paw.webapp.i18n.TimeZones;

public class RegionTimeZoneValidator implements ConstraintValidator<RegionTimeZone, ZoneId> {

    /** Null is left to {@code @NotNull}: this constraint only says which zones are acceptable. */
    @Override
    public boolean isValid(final ZoneId value, final ConstraintValidatorContext context) {
        return value == null || TimeZones.isRegion(value);
    }
}
