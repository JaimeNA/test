package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.AvailabilityRule;
import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.PendingCertificateDTO;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.model.dto.TutorRecommendationCriteriaDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;

/**
 * The profile updates change the managed {@link Tutor} and Hibernate writes
 * them at flush, like {@code UserJpaDao}: the service reads the tutor back
 * right after updating it, and a bulk statement would leave the instance this
 * transaction already loaded with the old values. Like the UPDATE statements
 * they replace, they do nothing for an unknown id.
 *
 * The search, its count and the recommendation stay in native SQL: they are
 * the id step of the 1 + 1 (grouped, ordered by an aggregate or a computed
 * score, and bounded with LIMIT/OFFSET), built by {@link TutorSearchQuery} and
 * {@link TutorRecommendationQuery}. The full tutors are then loaded in JPQL.
 */
@Repository
public class TutorJpaDao implements TutorDao {

    /**
     * Slots active today: valid_until is an exclusive bound, so a slot
     * expired earlier today (see EXPIRE_AVAILABILITY) no longer counts —
     * if it were >=, removing a time slot in an edit would not show up
     * until the next day. Shared with the search and recommendation filters,
     * which is why it is SQL and not JPQL.
     */
    static final String CURRENT_AVAILABILITY =
            " a.valid_from <= CURRENT_DATE AND (a.valid_until IS NULL OR a.valid_until > CURRENT_DATE)";

    /**
     * Expires the currently active slots, with valid_until as an exclusive
     * bound (see CURRENT_AVAILABILITY): the row is never deleted (reservations
     * references it with ON DELETE RESTRICT), but it stops counting as active
     * from today onward. CURRENT_DATE is always >= valid_from of an active
     * row, so it never violates the CHECK (valid_until >= valid_from) —
     * unlike "yesterday", which would violate it if the slot was created
     * today. "Active" means valid_until IS NULL: a slot already expired by a
     * previous edit is not touched again.
     */
    private static final String EXPIRE_AVAILABILITY =
            "UPDATE AvailabilityRule a SET a.validUntil = CURRENT_DATE "
            + "WHERE a.tutorId = :tutorId AND a.validUntil IS NULL";

    private static final String SELECT_AVAILABILITY =
            "SELECT a.* FROM availability_rules a"
            + " WHERE a.tutor_id = :tutorId AND" + CURRENT_AVAILABILITY
            + " ORDER BY a.weekday, a.time_start";

    private static final String FROM_TUTOR_JOINS =
            " FROM tutor_profiles p"
            + " JOIN users u ON u.user_id = p.tutor_id"
            + " JOIN tutor_languages l ON l.tutor_id = p.tutor_id";

    private static final String COUNT_SEARCH =
            "SELECT COUNT(DISTINCT p.tutor_id)" + FROM_TUTOR_JOINS;

    /**
     * The page of tutor ids first (grouped, ordered and bounded in SQL), only
     * then the full tutors: joining their languages earlier would multiply the
     * rows and LIMIT would stop counting tutors.
     */
    private static final String SEARCH_PAGE_IDS =
            "SELECT p.tutor_id" + FROM_TUTOR_JOINS;

    /**
     * The tutors of a page with their user, neighborhood and languages. An
     * inner join on the languages, as in the id queries: a profile without
     * any is not listed. Whether they must be published is up to the caller:
     * the id queries of the search and the recommendation already filter it.
     */
    private static final String TUTORS_WITH_LANGUAGES =
            "SELECT t FROM Tutor t"
            + " JOIN FETCH t.user"
            + " LEFT JOIN FETCH t.neighborhood"
            + " JOIN FETCH t.languages"
            + " WHERE t.id IN :ids";

    /**
     * The modalities and categories of the same tutors, in a query of their
     * own: fetched along with the languages, every language row would repeat
     * once per modality and category (and the language list with it).
     */
    private static final String MODALITIES_AND_CATEGORIES =
            "SELECT t FROM Tutor t"
            + " LEFT JOIN FETCH t.modalities"
            + " LEFT JOIN FETCH t.categories"
            + " WHERE t.id IN :ids";

    /** The certificates waiting for review: shared by the page of ids and the count. */
    private static final String PENDING_CERTIFICATES =
            " FROM tutor_languages WHERE certificate_id IS NOT NULL AND certificate_verified = FALSE";

    @PersistenceContext
    private EntityManager em;

    @Override
    public Tutor createProfile(final User user, final String headline, final String presentation,
                               final boolean published, final short minutesPerClass, final Set<Modality> modalities,
                               final Neighborhood neighborhood, final int minAdvanceDays, final int maxAdvanceDays) {
        final Tutor tutor = Tutor.builder(user.getUserId())
                .user(user)
                .headline(headline)
                .presentation(presentation)
                .published(published)
                .minutesPerClass(minutesPerClass)
                .minAdvanceDays(minAdvanceDays)
                .maxAdvanceDays(maxAdvanceDays)
                .modalities(modalities)
                .neighborhood(neighborhood)
                .createdAt(OffsetDateTime.now())
                .build();
        em.persist(tutor);
        return tutor;
    }

    @Override
    public void createLanguages(final long tutorId, final List<LanguageOffer> offers,
                                final BigDecimal hourlyRate, final String currency) {
        updateLanguages(tutorId, offers, hourlyRate, currency);
    }

    @Override
    public void createCategories(final long tutorId, final Set<TutorCategory> categories) {
        if (categories == null || categories.isEmpty()) {
            return;
        }
        updateCategories(tutorId, categories);
    }

    @Override
    public void createAvailability(final long tutorId, final List<WeeklyTimeRange> ranges) {
        for (final WeeklyTimeRange range : ranges) {
            em.persist(new AvailabilityRule(tutorId, range));
        }
    }

    @Override
    public void updateProfile(final long tutorId, final String headline, final String presentation,
                              final Set<Modality> modalities, final Neighborhood neighborhood,
                              final int minAdvanceDays, final int maxAdvanceDays) {
        managed(tutorId).ifPresent(tutor -> tutor.updateProfile(headline, presentation, modalities, neighborhood,
                minAdvanceDays, maxAdvanceDays));
    }

    @Override
    public void updateLanguages(final long tutorId, final List<LanguageOffer> offers, final BigDecimal hourlyRate,
                                final String currency) {
        managed(tutorId).ifPresent(tutor -> tutor.offerLanguages(offers, hourlyRate, currency));
    }

    @Override
    public void updateCategories(final long tutorId, final Set<TutorCategory> categories) {
        managed(tutorId).ifPresent(tutor -> tutor.replaceCategories(categories));
    }

    /**
     * On the instance the service holds, not on one looked up by id: a language
     * the tutor just started offering is still waiting for the flush that
     * inserts it, and gets inserted with its certificate.
     */
    @Override
    public void replaceCertificate(final TutorLanguage language, final Certificate certificate) {
        language.replaceCertificate(certificate.getCertificateId());
    }

    @Override
    public void removeCertificate(final TutorLanguage language) {
        language.removeCertificate();
    }

    @Override
    public void verifyCertificate(final TutorLanguage language) {
        language.verifyCertificate();
    }

    @Override
    public Optional<TutorLanguage> findLanguageById(final long tutorLanguageId) {
        return Optional.ofNullable(em.find(TutorLanguage.class, tutorLanguageId));
    }

    @Override
    public Optional<TutorLanguage> findLanguageByIdForUpdate(final long tutorLanguageId) {
        return Optional.ofNullable(em.find(TutorLanguage.class, tutorLanguageId, LockModeType.PESSIMISTIC_WRITE));
    }

    @Override
    public PageDTO<PendingCertificateDTO> findPendingCertificates(final int page, final int pageSize) {
        final int totalItems = countPendingCertificates();

        // 1 + 1 queries: the language ids of the page first...
        final List<?> rows = em.createNativeQuery("SELECT tutor_language_id" + PENDING_CERTIFICATES
                + " ORDER BY certificate_id, tutor_language_id")
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();
        final List<Long> ids = rows.stream()
                .map(id -> ((Number) id).longValue())
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return new PageDTO<>(Collections.emptyList(), page, pageSize, totalItems);
        }

        // ...then the languages and their tutors, in that same order.
        final Map<Long, TutorLanguage> languagesById = em.createQuery(
                "SELECT l FROM TutorLanguage l WHERE l.id IN :ids", TutorLanguage.class)
                .setParameter("ids", ids)
                .getResultList().stream()
                .collect(Collectors.toMap(TutorLanguage::getId, Function.identity()));
        final List<Long> tutorIds = languagesById.values().stream()
                .map(TutorLanguage::getTutorId)
                .distinct()
                .collect(Collectors.toList());
        final Map<Long, Tutor> tutorsById = findByIdsInOrder(tutorIds).stream()
                .collect(Collectors.toMap(Tutor::getId, Function.identity()));

        final List<PendingCertificateDTO> items = ids.stream()
                .map(languagesById::get)
                .map(language -> new PendingCertificateDTO(tutorsById.get(language.getTutorId()), language))
                .collect(Collectors.toList());
        return new PageDTO<>(items, page, pageSize, totalItems);
    }

    @Override
    public int countPendingCertificates() {
        return ((Number) em.createNativeQuery("SELECT COUNT(*)" + PENDING_CERTIFICATES)
                .getSingleResult()).intValue();
    }

    @Override
    public void updateAvailability(final long tutorId, final List<WeeklyTimeRange> ranges) {
        em.createQuery(EXPIRE_AVAILABILITY)
                .setParameter("tutorId", tutorId)
                .executeUpdate();
        createAvailability(tutorId, ranges);
    }

    private Optional<Tutor> managed(final long tutorId) {
        return Optional.ofNullable(em.find(Tutor.class, tutorId));
    }

    @Override
    public PageDTO<Tutor> search(final TutorSearchCriteriaDTO criteria) {
        final TutorSearchQuery query = new TutorSearchQuery(criteria);

        // Total of tutors matching the filters, built from the same WHERE as the page
        final int totalItems = ((Number) bind(em.createNativeQuery(COUNT_SEARCH + query.whereClause()),
                query.filterParams()).getSingleResult()).intValue();

        // 1 + 1 queries

        // First query, get ids
        final String idsSql = SEARCH_PAGE_IDS
                + query.whereClause()
                + " GROUP BY p.tutor_id, u.name, p.created_at"
                + " ORDER BY " + query.orderBy()
                + " LIMIT :limit OFFSET :offset";

        final List<?> rows = bind(em.createNativeQuery(idsSql), query.pageParams()).getResultList();
        final List<Long> ids = rows.stream()
                .map(id -> ((Number) id).longValue())
                .collect(Collectors.toList());

        // Second query, get the actual objects (an empty page yields no items)
        return new PageDTO<>(findByIdsInOrder(ids), criteria.getPage(), criteria.getPageSize(), totalItems);
    }

    /**
     * The full tutors of an already ranked page of ids, in that same order:
     * the ids query resolved it in SQL, this only preserves it. An id that is
     * not a tutor with languages is left out.
     */
    private List<Tutor> findByIdsInOrder(final List<Long> ids) {
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }

        final Map<Long, Tutor> tutorsById = em.createQuery(TUTORS_WITH_LANGUAGES, Tutor.class)
                .setParameter("ids", ids)
                .getResultList().stream()
                // One result per language row: the same managed tutor repeats.
                .collect(Collectors.toMap(Tutor::getId, Function.identity(), (first, same) -> first));

        // Initializes both sets on those same managed tutors; the result adds nothing else.
        em.createQuery(MODALITIES_AND_CATEGORIES, Tutor.class)
                .setParameter("ids", ids)
                .getResultList();

        return ids.stream()
                .map(tutorsById::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public int count(final TutorSearchCriteriaDTO criteria) {
        final TutorSearchQuery query = new TutorSearchQuery(criteria);

        final Number count = (Number) bind(em.createNativeQuery(COUNT_SEARCH + query.whereClause()),
                query.filterParams()).getSingleResult();
        return count.intValue();
    }

    @Override
    public Optional<Tutor> findPublishedById(final long tutorId) {
        return findProfile(tutorId)
                .filter(Tutor::isPublished)
                .map(this::withCurrentAvailability);
    }

    @Override
    public Optional<Tutor> findById(final long tutorId) {
        return findProfile(tutorId).map(this::withCurrentAvailability);
    }

    /** One row by its primary key: checking it is published needs no query of its own. */
    private Optional<Tutor> findProfile(final long tutorId) {
        return findByIdsInOrder(Collections.singletonList(tutorId)).stream().findFirst();
    }

    private Tutor withCurrentAvailability(final Tutor tutor) {
        return tutor.toBuilder().availability(currentAvailability(tutor.getId())).build();
    }

    /** On the managed instance: what the service holds is a detached copy (see findById). */
    @Override
    public void updatePublished(final Tutor tutor, final boolean published) {
        managed(tutor.getId()).ifPresent(managed -> managed.changePublished(published));
    }

    /** The tutor's weekly schedule as of today: the tutor page renders it. */
    @SuppressWarnings("unchecked")
    private List<WeeklyTimeRange> currentAvailability(final long tutorId) {
        final List<AvailabilityRule> rules = em.createNativeQuery(SELECT_AVAILABILITY, AvailabilityRule.class)
                .setParameter("tutorId", tutorId)
                .getResultList();
        return rules.stream().map(AvailabilityRule::toRange).collect(Collectors.toList());
    }

    @Override
    public List<TutorMatchDTO> recommend(final TutorRecommendationCriteriaDTO criteria) {
        final TutorRecommendationQuery query = new TutorRecommendationQuery(criteria);

        // 1 + 1 queries, as in search: the ranked ids with their affinity first...
        final List<?> rows = bind(em.createNativeQuery(query.sql()), query.params()).getResultList();
        final Map<Long, Integer> affinityById = new LinkedHashMap<>();
        for (final Object row : rows) {
            final Object[] columns = (Object[]) row;
            affinityById.put(((Number) columns[0]).longValue(), ((Number) columns[1]).intValue());
        }

        // ...then the full tutors, in that same order.
        return findByIdsInOrder(new ArrayList<>(affinityById.keySet())).stream()
                .map(tutor -> new TutorMatchDTO(tutor, affinityById.get(tutor.getId())))
                .collect(Collectors.toList());
    }

    /**
     * The CAST and the FROM are for HSQLDB (tests), which cannot type a bare
     * bound parameter in a SELECT list nor run a SELECT without FROM;
     * Postgres accepts both forms.
     */
    @Override
    public void addFavorite(final User student, final Tutor tutor) {
        em.createNativeQuery("INSERT INTO favorite_tutors (student_id, tutor_id)"
                + " SELECT CAST(:studentId AS BIGINT), CAST(:tutorId AS BIGINT) FROM (VALUES (0)) AS dummy (x)"
                + " WHERE NOT EXISTS (SELECT 1 FROM favorite_tutors f"
                + " WHERE f.student_id = :studentId AND f.tutor_id = :tutorId)")
                .setParameter("studentId", student.getUserId())
                .setParameter("tutorId", tutor.getId())
                .executeUpdate();
    }

    @Override
    public void removeFavorite(final User student, final Tutor tutor) {
        em.createNativeQuery("DELETE FROM favorite_tutors WHERE student_id = :studentId AND tutor_id = :tutorId")
                .setParameter("studentId", student.getUserId())
                .setParameter("tutorId", tutor.getId())
                .executeUpdate();
    }

    @Override
    public boolean isFavorite(final User student, final Tutor tutor) {
        final Number count = (Number) em.createNativeQuery("SELECT COUNT(*) FROM favorite_tutors"
                + " WHERE student_id = :studentId AND tutor_id = :tutorId")
                .setParameter("studentId", student.getUserId())
                .setParameter("tutorId", tutor.getId())
                .getSingleResult();
        return count.intValue() > 0;
    }

    @Override
    public boolean delete(final long tutorId) {
        final Tutor tutor = em.find(Tutor.class, tutorId);
        if (tutor == null) {
            return false;
        }
        em.remove(tutor);
        return true;
    }
    
    private static Query bind(final Query query, final Map<String, Object> params) {
        params.forEach(query::setParameter);
        return query;
    }
}
