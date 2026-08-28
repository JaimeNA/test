package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.util.List;

import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.WeeklyTimeRange;

/**
 * Dueno de las tablas del agregado tutor: {@code tutor_profiles},
 * {@code tutor_languages} y {@code availability_rules}.
 */
public interface TutorDao {

    /**
     * Crea el perfil y lo devuelve tal como quedo la fila, todavia sin sus
     * colecciones (idiomas y disponibilidad se insertan aparte). El id es el
     * del usuario ya creado: {@code tutor_profiles} comparte PK con
     * {@code users}.
     */
    Tutor createProfile(long tutorId, String headline, String presentation, boolean published,
                        short minutesPerClass, Modality modality, String address, Long profileImageId);

    /** Inserta todos los idiomas del tutor en una sola sentencia batch. */
    void createLanguages(long tutorId, List<LanguageOffer> offers, BigDecimal hourlyRate, String currency);

    /** Inserta todas las franjas de disponibilidad en una sola sentencia batch. */
    void createAvailability(long tutorId, List<WeeklyTimeRange> ranges);
}
