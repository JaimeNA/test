package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Los datos derivados que la vista muestra: precio de vidriera y agenda. */
class TutorTest {

    private static final long TUTOR_ID = 7L;
    private static final short MONDAY = 0;
    private static final short FRIDAY = 4;

    private static Tutor withLanguages(final String... hourlyRates) {
        final List<TutorLanguage> languages = new ArrayList<>();
        for (int i = 0; i < hourlyRates.length; i++) {
            languages.add(new TutorLanguage(i, TUTOR_ID, Language.values()[i],
                    ProficiencyLevel.A1, ProficiencyLevel.C2,
                    new BigDecimal(hourlyRates[i]), TutorLanguage.DEFAULT_CURRENCY));
        }
        return Tutor.builder(TUTOR_ID).languages(languages).build();
    }

    private static Tutor withAvailability(final WeeklyTimeRange... ranges) {
        return Tutor.builder(TUTOR_ID).availability(Arrays.asList(ranges)).build();
    }

    @Test
    void elPrecioEsElMasBaratoDeLosIdiomasQueEnsena() {
        assertEquals(0, new BigDecimal("6000").compareTo(withLanguages("9000", "6000", "7500").getHourlyRate()));
    }

    @Test
    void sinIdiomasNoHayPrecioQueMostrar() {
        assertNull(withLanguages().getHourlyRate());
    }

    @Test
    void laAgendaVaDeLaPrimeraHoraOcupadaALaUltima() {
        final Tutor tutor = withAvailability(
                new WeeklyTimeRange(FRIDAY, LocalTime.of(14, 0), LocalTime.of(18, 30)),
                new WeeklyTimeRange(MONDAY, LocalTime.of(8, 30), LocalTime.of(11, 0)));

        assertEquals(8, tutor.getAgendaStartHour());
        // 18:30 no entra en una fila de 18:00 a 19:00: la agenda llega hasta las 19.
        assertEquals(19, tutor.getAgendaEndHour());
    }

    @Test
    void laFranjaQueTerminaEnHoraEnPuntoNoAgregaUnaFilaDeMas() {
        final Tutor tutor = withAvailability(
                new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(18, 0)));

        assertEquals(18, tutor.getAgendaEndHour());
    }

    @Test
    void sinDisponibilidadLaAgendaEsElDiaEntero() {
        final Tutor tutor = Tutor.builder(TUTOR_ID).availability(Collections.emptyList()).build();

        assertEquals(0, tutor.getAgendaStartHour());
        assertEquals(24, tutor.getAgendaEndHour());
    }
}
