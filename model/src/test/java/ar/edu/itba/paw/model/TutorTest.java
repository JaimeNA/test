package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Derived data the view shows: shop-window price, agenda and what it covers. */
class TutorTest {

    private static final long TUTOR_ID = 7L;
    private static final short MONDAY = 0;
    private static final ZoneId BUENOS_AIRES = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    /** Midnight of an ordinary Monday on the tutor's clock, so weekday arithmetic has nothing special to it. */
    private static final OffsetDateTime A_MONDAY =
            LocalDate.of(2026, 9, 7).atStartOfDay(BUENOS_AIRES).toOffsetDateTime();

    private static User userIn(final ZoneId zone) {
        return new User(TUTOR_ID, "tutor@mail.com", null, "Bruno", null, "es", zone, OffsetDateTime.now());
    }

    private static Tutor withLanguages(final String... hourlyRates) {
        final List<TutorLanguage> languages = new ArrayList<>();
        for (int i = 0; i < hourlyRates.length; i++) {
            languages.add(new TutorLanguage(i, TUTOR_ID, Language.values()[i],
                    ProficiencyLevel.A1, ProficiencyLevel.C2,
                    new BigDecimal(hourlyRates[i]), TutorLanguage.DEFAULT_CURRENCY));
        }
        return Tutor.builder(TUTOR_ID).languages(languages).build();
    }

    private static Tutor withAvailability(final ZoneId zone, final WeeklyTimeRange... ranges) {
        return Tutor.builder(TUTOR_ID).user(userIn(zone)).availability(Arrays.asList(ranges)).build();
    }

    /** Monday 09:00-10:00 and 14:00-15:00 in Buenos Aires: two runs with a gap between them. */
    private static Tutor withGapInAgenda() {
        return withAvailability(BUENOS_AIRES,
                new WeeklyTimeRange(MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0)),
                new WeeklyTimeRange(MONDAY, LocalTime.of(14, 0), LocalTime.of(15, 0)));
    }

    @Test
    void thePriceIsTheCheapestOfTheLanguagesTheTutorTeaches() {
        assertEquals(0, new BigDecimal("6000").compareTo(withLanguages("9000", "6000", "7500").getHourlyRate()));
    }

    @Test
    void withNoLanguagesThereIsNoPriceToShow() {
        assertNull(withLanguages().getHourlyRate());
    }

    @Test
    void theAgendaIsWrittenInTheTutorsOwnZone() {
        assertEquals(MADRID, withAvailability(MADRID).getTimezone());
    }

    @Test
    void aSpanInsideOneRangeOfTheAgendaIsCovered() {
        assertTrue(withGapInAgenda().coversSpan(A_MONDAY.withHour(9), A_MONDAY.withHour(10)));
    }

    /**
     * The same instant written with another offset is the same block: a
     * student in Madrid sends Monday 14:00+02:00 for the tutor's 09:00-03:00.
     */
    @Test
    void aSpanIsReadOnTheTutorsClockWhateverOffsetItCarries() {
        final OffsetDateTime nineInMadridTerms = A_MONDAY.withHour(9).atZoneSameInstant(MADRID).toOffsetDateTime();

        assertTrue(withGapInAgenda().coversSpan(nineInMadridTerms, nineInMadridTerms.plusHours(1)));
    }

    /**
     * A tutor in Madrid offering Monday 09:00 on their clock: the same wall
     * clock in Buenos Aires is a different instant and is not covered.
     */
    @Test
    void aTutorInAnotherZoneCoversTheirOwnNineOClockNotBuenosAiresNine() {
        final Tutor inMadrid = withAvailability(MADRID,
                new WeeklyTimeRange(MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0)));
        final OffsetDateTime nineInMadrid = LocalDate.of(2026, 9, 7).atTime(9, 0).atZone(MADRID).toOffsetDateTime();

        assertTrue(inMadrid.coversSpan(nineInMadrid, nineInMadrid.plusHours(1)));
        assertFalse(inMadrid.coversSpan(A_MONDAY.withHour(9), A_MONDAY.withHour(10)));
    }

    /**
     * The last block of the day ends at 24:00, which the grid expresses as
     * midnight of the day after. It is the one span allowed to change date.
     */
    @Test
    void theLastBlockOfTheDayEndingAtMidnightIsCovered() {
        final Tutor tutor = withAvailability(BUENOS_AIRES, new WeeklyTimeRange(
                MONDAY, LocalTime.of(23, 0), LocalTime.MAX.truncatedTo(ChronoUnit.SECONDS)));

        assertTrue(tutor.coversSpan(A_MONDAY.withHour(23), A_MONDAY.plusDays(1)));
    }

    /**
     * The bug this pins down: picking 09:00 and 14:00 used to travel as the
     * single span 09:00-15:00, booking the hours in between that the tutor
     * never offered.
     */
    @Test
    void aSpanStretchingOverTheGapIsNotCovered() {
        assertFalse(withGapInAgenda().coversSpan(A_MONDAY.withHour(9), A_MONDAY.withHour(15)));
    }

    // The offset is the tutor's: these spans are the wall clock of the agenda,
    // written as the instant a browser in that same zone would send.
    @CsvSource({
            // start,                   end,                        what is wrong with it
            "2026-09-07T10:00-03:00,    2026-09-07T09:00-03:00,     inverted",
            "2026-09-07T09:00-03:00,    2026-09-07T09:00-03:00,     empty",
            "2026-09-07T09:10-03:00,    2026-09-07T09:40-03:00,     not aligned to the 30' grid",
            "2026-09-07T09:00-03:00,    2026-09-08T09:00-03:00,     spills into the next day",
            "2026-09-07T08:30-03:00,    2026-09-07T09:30-03:00,     starts before the agenda opens",
            "2026-09-07T09:30-03:00,    2026-09-07T10:30-03:00,     ends after the agenda closes",
            "2026-09-08T09:00-03:00,    2026-09-08T10:00-03:00,     a day the tutor does not work"
    })
    @ParameterizedTest(name = "{2}")
    void aMalformedOrOutOfAgendaSpanIsNotCovered(final OffsetDateTime start, final OffsetDateTime end,
                                                 final String reason) {
        assertFalse(withGapInAgenda().coversSpan(start, end));
    }

    /** The projection itself is WeeklyGrid's; here only that the agenda is handed over in the tutor's zone. */
    @Test
    void agendaForProjectsTheAgendaFromTheTutorsZoneIntoTheViewers() {
        final WeeklyGrid inMadrid = withGapInAgenda().agendaFor(MADRID, LocalDate.of(2026, 9, 7));

        // Buenos Aires 09:00-10:00 is Madrid 14:00-15:00 in September (UTC-3 vs UTC+2).
        assertTrue(inMadrid.getCells()[MONDAY][28]);
        assertTrue(inMadrid.getCells()[MONDAY][29]);
        assertFalse(inMadrid.getCells()[MONDAY][18]);
        assertEquals(MADRID, inMadrid.getZone());
    }
}
