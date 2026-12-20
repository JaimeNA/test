package ar.edu.itba.paw.webapp.form.validation;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.webapp.form.AvailabilityForm;
import ar.edu.itba.paw.webapp.form.LanguageOfferForm;
import ar.edu.itba.paw.webapp.form.TutorForm;
import ar.edu.itba.paw.webapp.representation.ApiModality;

/**
 * Checks {@link ConsistentTutorForm}. A value that is missing or malformed is
 * already reported by the constraint of its own field, so each rule here skips it.
 */
public class ConsistentTutorFormValidator implements ConstraintValidator<ConsistentTutorForm, TutorForm> {

    private static final String AVAILABILITY = "availability";

    @Override
    public boolean isValid(final TutorForm form, final ConstraintValidatorContext context) {
        context.disableDefaultConstraintViolation();
        boolean valid = true;
        if (form.getModalities() != null && form.getModalities().contains(ApiModality.IN_PERSON)
                && form.getNeighborhoodId() == null) {
            valid = reject(context, "{api.validation.tutor.neighborhoodRequired}", "neighborhoodId");
        }
        if (form.getMinAdvanceDays() != null && form.getMaxAdvanceDays() != null
                && form.getMinAdvanceDays() > form.getMaxAdvanceDays()) {
            valid = reject(context, "{api.validation.tutor.advanceDaysOrder}", "maxAdvanceDays");
        }
        return checkLanguages(form.getLanguages(), context)
                & checkAvailability(form.getAvailability(), context)
                & valid;
    }

    private static boolean checkLanguages(final List<LanguageOfferForm> languages,
                                          final ConstraintValidatorContext context) {
        if (languages == null) {
            return true;
        }
        boolean valid = true;
        final Set<Language> seen = EnumSet.noneOf(Language.class);
        for (int i = 0; i < languages.size(); i++) {
            final LanguageOfferForm offer = languages.get(i);
            if (offer != null && offer.getLanguage() != null && !seen.add(offer.getLanguage())) {
                valid = rejectAt(context, "{api.validation.tutor.repeatedLanguage}", "languages", i, "language");
            }
        }
        return valid;
    }

    private static boolean checkAvailability(final List<AvailabilityForm> availability,
                                             final ConstraintValidatorContext context) {
        if (availability == null) {
            return true;
        }
        boolean valid = true;
        for (int i = 0; i < availability.size(); i++) {
            final AvailabilityForm range = availability.get(i);
            if (range == null || !range.wellFormed()) {
                continue;
            }
            if (!range.endsAfterStart()) {
                valid = rejectAt(context, "{api.validation.availability.order}", AVAILABILITY, i, "end");
                continue;
            }
            for (int j = 0; j < i; j++) {
                final AvailabilityForm earlier = availability.get(j);
                if (earlier != null && earlier.wellFormed() && earlier.endsAfterStart() && earlier.overlaps(range)) {
                    valid = rejectAt(context, "{api.validation.availability.overlap}", AVAILABILITY, i, "start");
                    break;
                }
            }
        }
        return valid;
    }

    private static boolean reject(final ConstraintValidatorContext context, final String message,
                                  final String field) {
        context.buildConstraintViolationWithTemplate(message).addPropertyNode(field).addConstraintViolation();
        return false;
    }

    /** Reports {@code list[index].field}. */
    private static boolean rejectAt(final ConstraintValidatorContext context, final String message,
                                    final String list, final int index, final String field) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(list)
                .addPropertyNode(field).inIterable().atIndex(index)
                .addConstraintViolation();
        return false;
    }
}
