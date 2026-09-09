package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorSearchCriteria;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;

/**
 * Dueno de las tablas del agregado tutor: {@code tutor_profiles},
 * {@code tutor_languages} y {@code availability_rules}. Las lee joineando
 * {@code users}, que es de {@code UserDao}, para no hacer una consulta por
 * tutor listado.
 */
public interface TutorDao {

    /**
     * Crea el perfil del usuario dado y lo devuelve tal como quedo la fila,
     * todavia sin sus colecciones (idiomas y disponibilidad se insertan
     * aparte). El id es el del usuario: {@code tutor_profiles} comparte PK
     * con {@code users}.
     */
    Tutor createProfile(User user, String headline, String presentation, boolean published,
                        short minutesPerClass, Set<Modality> modalities, Neighborhood neighborhood,
                        Long profileImageId);

    /** Inserta todos los idiomas del tutor en una sola sentencia batch. */
    void createLanguages(long tutorId, List<LanguageOffer> offers, BigDecimal hourlyRate, String currency);

    /** Inserta todas las franjas de disponibilidad en una sola sentencia batch. */
    void createAvailability(long tutorId, List<WeeklyTimeRange> ranges);

    /**
     * Pagina de tutores publicados que cumplen los criterios, ordenada y
     * acotada en SQL. Cada tutor viene con su usuario y todos sus idiomas;
     * la disponibilidad no (el listado no la muestra).
     */
    List<Tutor> search(TutorSearchCriteria criteria);

    /** Cuantos tutores cumplen los criterios, ignorando pagina y orden. */
    int count(TutorSearchCriteria criteria);

    /** El perfil publicado con ese id, con su usuario, idiomas y disponibilidad. */
    Optional<Tutor> findPublishedById(long tutorId);
}
