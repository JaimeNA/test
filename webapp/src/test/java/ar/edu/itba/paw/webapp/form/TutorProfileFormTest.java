package ar.edu.itba.paw.webapp.form;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeSlot;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TutorProfileFormTest {

    private static User user() {
        return new User(1L, "ana@mail.com", "hash", "Ana Pérez", null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now());
    }

    @Test
    void ofPrefillsTheBasicFieldsFromTheGivenTutor() {
        final Tutor tutor = Tutor.builder(1L)
                .user(user())
                .presentation("Clases de conversación.")
                .modalities(EnumSet.of(Modality.PRESENCIAL))
                .neighborhood(new Neighborhood(22, "Palermo"))
                .languages(Collections.singletonList(
                        new TutorLanguage(1L, 1L, Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1,
                                new BigDecimal("7000"), "ARS")))
                .build();

        final TutorProfileForm form = TutorProfileForm.of(tutor);

        assertEquals("Ana Pérez", form.getName());
        assertEquals("Clases de conversación.", form.getPresentation());
        assertEquals(EnumSet.of(Modality.PRESENCIAL), form.getModalities());
        assertEquals(22L, form.getNeighborhoodId());
        assertEquals(0, new BigDecimal("7000").compareTo(form.getHourlyRate()));
    }

    @Test
    void ofPrefillsOneLanguageFormPerLanguageTheTutorOffers() {
        final Tutor tutor = Tutor.builder(1L)
                .user(user())
                .modalities(EnumSet.of(Modality.VIRTUAL))
                .languages(Collections.singletonList(
                        new TutorLanguage(1L, 1L, Language.DE, ProficiencyLevel.A1, ProficiencyLevel.A2,
                                new BigDecimal("5000"), "ARS")))
                .build();

        final TutorProfileForm form = TutorProfileForm.of(tutor);

        assertEquals(1, form.getLanguages().size());
        assertEquals(Language.DE, form.getLanguages().get(0).getLanguage());
        assertEquals(ProficiencyLevel.A1, form.getLanguages().get(0).getMinLevel());
        assertEquals(ProficiencyLevel.A2, form.getLanguages().get(0).getMaxLevel());
    }

    @Test
    void ofExpandsTheWeeklyRangesBackIntoIndividualTimeSlots() {
        final Tutor tutor = Tutor.builder(1L)
                .user(user())
                .modalities(EnumSet.of(Modality.VIRTUAL))
                .availability(Collections.singletonList(
                        new WeeklyTimeRange((short) 0, LocalTime.of(8, 0), LocalTime.of(9, 0))))
                .build();

        final List<TimeSlot> slots = TutorProfileForm.of(tutor).getAvailability();

        assertEquals(2, slots.size());
        assertTrue(slots.contains(new TimeSlot((short) 0, (short) 16)));
        assertTrue(slots.contains(new TimeSlot((short) 0, (short) 17)));
    }

    @Test
    void ofLeavesNeighborhoodIdNullForAVirtualOnlyTutor() {
        final Tutor tutor = Tutor.builder(1L).user(user()).modalities(EnumSet.of(Modality.VIRTUAL)).build();

        assertNull(TutorProfileForm.of(tutor).getNeighborhoodId());
    }
}
