package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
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
            short minutesPerClass, Set<Modality> modalities, Neighborhood neighborhood);

    /** Inserta todos los idiomas del tutor en una sola sentencia batch. */
    void createLanguages(long tutorId, List<LanguageOffer> offers, BigDecimal hourlyRate, String currency);

    /** Inserta todas las franjas de disponibilidad en una sola sentencia batch. */
    void createAvailability(long tutorId, List<WeeklyTimeRange> ranges);

    /**
     * Reemplaza presentacion, modalidades y barrio de un perfil ya
     * publicado. Las modalidades se reemplazan atomicamente (DELETE +
     * INSERT batch de {@code tutor_modalities}): nada las referencia desde
     * afuera, asi que borrarlas es seguro.
     */
    void updateProfile(long tutorId, String headline, String presentation, Set<Modality> modalities,
            Neighborhood neighborhood);

    /**
     * Reemplazo atomico (DELETE + INSERT batch) de los idiomas ofrecidos.
     * Igual que {@link #createLanguages}, pero sobre un perfil que ya tenia
     * idiomas cargados: nada referencia {@code tutor_languages} desde
     * afuera, asi que borrarlas es seguro.
     */
    void updateLanguages(long tutorId, List<LanguageOffer> offers, BigDecimal hourlyRate, String currency);

    /**
     * Reemplaza la disponibilidad semanal vigente por las franjas dadas. A
     * diferencia de los otros dos reemplazos, esto no borra las filas
     * anteriores: {@code reservations.availability_id} las referencia con
     * {@code ON DELETE RESTRICT}, asi que un DELETE fallaria en cuanto
     * existiera una reserva sobre la agenda vieja. En cambio, las expira
     * ({@code valid_until}) e inserta las nuevas desde hoy.
     */
    void updateAvailability(long tutorId, List<WeeklyTimeRange> ranges);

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

    /**
     * Returns the top {@code limit} published tutors ranked by affinity with
     * the given wizard criteria. The affinity is a score computed in SQL based
     * on how many criteria each tutor satisfies. The result is a map from
     * tutor id to affinity percentage (0–100). Every published tutor is
     * eligible, even if it matches none of the criteria (affinity 0).
     */
    Map<Long, Integer> recommend(Language language, ProficiencyLevel level,
            Set<Modality> modalities, Set<TimeBand> timeBands, boolean weekend,
            BigDecimal maxHourlyRate, int limit);
}
