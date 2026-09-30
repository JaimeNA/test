package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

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
import ar.edu.itba.paw.persistence.TutorDao;

@Repository
public class TutorJdbcDao implements TutorDao {

        private static final String INSERT_PROFILE = "INSERT INTO tutor_profiles "
                        + "(tutor_id, headline, presentation, published, minutes_per_class, neighborhood_id, created_at) "
                        + "VALUES (:tutorId, :headline, :presentation, :published, :minutesPerClass, :neighborhoodId, :createdAt)";

        private static final String INSERT_MODALITY = "INSERT INTO tutor_modalities (tutor_id, modality) VALUES (:tutorId, :modality)";

        private static final String INSERT_LANGUAGE = "INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency) "
                        + "VALUES (:tutorId, :languageCode, :minLevel, :maxLevel, :hourlyRate, :currency)";

        private static final String INSERT_AVAILABILITY = "INSERT INTO availability_rules (tutor_id, weekday, time_start, time_end) "
                        + "VALUES (:tutorId, :weekday, :timeStart, :timeEnd)";

        private static final String UPDATE_PROFILE = "UPDATE tutor_profiles SET headline = :headline, presentation = :presentation, "
                        + "neighborhood_id = :neighborhoodId WHERE tutor_id = :tutorId";

        private static final String DELETE_MODALITIES = "DELETE FROM tutor_modalities WHERE tutor_id = :tutorId";

        private static final String DELETE_LANGUAGES = "DELETE FROM tutor_languages WHERE tutor_id = :tutorId";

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
        private static final String EXPIRE_AVAILABILITY = "UPDATE availability_rules SET valid_until = CURRENT_DATE "
                        + "WHERE tutor_id = :tutorId AND valid_until IS NULL";

        /**
         * Profile + the user owning it + one row per language; the extractor
         * groups them. offers_virtual/offers_presencial are scalar subqueries
         * (not joins): a tutor has at most 2 rows in tutor_modalities, so an
         * EXISTS per value does not multiply rows against the languages join.
         */
        private static final String SELECT_TUTOR_COLUMNS = "p.tutor_id AS tutor_id, p.headline AS headline, p.presentation AS presentation, "
                        + "p.published AS published, p.minutes_per_class AS minutes_per_class, "
                        + "EXISTS (SELECT 1 FROM tutor_modalities tm WHERE tm.tutor_id = p.tutor_id AND tm.modality = 'VIRTUAL') AS offers_virtual, "
                        + "EXISTS (SELECT 1 FROM tutor_modalities tm WHERE tm.tutor_id = p.tutor_id AND tm.modality = 'PRESENCIAL') AS offers_presencial, "
                        + "n.neighborhood_id AS neighborhood_id, n.name AS neighborhood_name, "
                        + "p.created_at AS profile_created_at, "
                        + "u.email AS email, u.name AS name, u.enabled AS enabled, u.locale AS locale, u.timezone AS user_timezone, "
                        + "u.profile_image_id AS profile_image_id, "
                        + "u.created_at AS user_created_at, "
                        + "l.tutor_language_id AS tutor_language_id, l.language_code AS language_code, "
                        + "l.min_level AS min_level, l.max_level AS max_level, l.hourly_rate AS hourly_rate, l.currency AS currency";

        private static final String FROM_TUTOR_JOINS = " FROM tutor_profiles p"
                        + " JOIN users u ON u.user_id = p.tutor_id"
                        + " JOIN tutor_languages l ON l.tutor_id = p.tutor_id"
                        + " LEFT JOIN neighborhoods n ON n.neighborhood_id = p.neighborhood_id";

        private static final String SELECT_BY_ID = "SELECT " + SELECT_TUTOR_COLUMNS + FROM_TUTOR_JOINS
                        + " WHERE p.tutor_id = :tutorId AND p.published = TRUE"
                        + " ORDER BY l.language_code";

        /**
         * Slots active today: valid_until is an exclusive bound, so a slot
         * expired earlier today (see EXPIRE_AVAILABILITY) no longer counts —
         * if it were >=, removing a time slot in an edit would not show up
         * until the next day.
         */
        static final String CURRENT_AVAILABILITY = " a.valid_from <= CURRENT_DATE AND (a.valid_until IS NULL OR a.valid_until > CURRENT_DATE)";

        private static final String SELECT_AVAILABILITY = "SELECT a.weekday AS weekday, a.time_start AS time_start, a.time_end AS time_end"
                        + " FROM availability_rules a"
                        + " WHERE a.tutor_id = :tutorId AND" + CURRENT_AVAILABILITY
                        + " ORDER BY a.weekday, a.time_start";

        private static final String COUNT_SEARCH = "SELECT COUNT(DISTINCT p.tutor_id)" + FROM_TUTOR_JOINS;

        /**
         * The page of tutor ids first (grouped, ordered and bounded in SQL), only
         * then the full tutors: joining their languages earlier would multiply the
         * rows and LIMIT would stop counting tutors.
         */
        private static final String SEARCH_PAGE_IDS = "SELECT p.tutor_id AS tutor_id, MIN(l.hourly_rate) AS sort_rate,"
                        + " u.name AS sort_name, p.created_at AS sort_created" + FROM_TUTOR_JOINS;

        private static final String SEARCH_PAGE_BY_IDS = "SELECT " + SELECT_TUTOR_COLUMNS + FROM_TUTOR_JOINS
                        + " WHERE p.tutor_id IN (:ids)"
                        + " ORDER BY p.tutor_id, l.language_code";

        private static final ResultSetExtractor<List<Tutor>> TUTORS_EXTRACTOR = new TutorResultSetExtractor();

        private static final RowMapper<WeeklyTimeRange> AVAILABILITY_MAPPER = (rs, rowNum) -> new WeeklyTimeRange(
                        rs.getShort("weekday"),
                        rs.getTime("time_start").toLocalTime(),
                        rs.getTime("time_end").toLocalTime());

        private final NamedParameterJdbcTemplate jdbcTemplate;

        @Autowired
        public TutorJdbcDao(final DataSource dataSource) {
                this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
        }

        @Override
        public Tutor createProfile(final User user, final String headline, final String presentation,
                        final boolean published, final short minutesPerClass, final Set<Modality> modalities,
                        final Neighborhood neighborhood) {
                final OffsetDateTime createdAt = OffsetDateTime.now();

                jdbcTemplate.update(INSERT_PROFILE, new MapSqlParameterSource()
                                .addValue("tutorId", user.getUserId())
                                .addValue("headline", headline)
                                .addValue("presentation", presentation)
                                .addValue("published", published)
                                .addValue("minutesPerClass", minutesPerClass)
                                .addValue("neighborhoodId", neighborhood == null ? null : neighborhood.getId())
                                .addValue("createdAt", Timestamp.from(createdAt.toInstant())));

                final SqlParameterSource[] modalityBatch = modalities.stream()
                                .map(modality -> new MapSqlParameterSource()
                                                .addValue("tutorId", user.getUserId())
                                                .addValue("modality", modality.name()))
                                .toArray(SqlParameterSource[]::new);
                jdbcTemplate.batchUpdate(INSERT_MODALITY, modalityBatch);

                return Tutor.builder(user.getUserId())
                                .user(user)
                                .headline(headline)
                                .presentation(presentation)
                                .published(published)
                                .minutesPerClass(minutesPerClass)
                                .modalities(modalities)
                                .neighborhood(neighborhood)
                                .createdAt(createdAt)
                                .build();
        }

        @Override
        public void createLanguages(final long tutorId, final List<LanguageOffer> offers,
                        final BigDecimal hourlyRate, final String currency) {
                if (offers.isEmpty()) {
                        return;
                }

                final SqlParameterSource[] batch = offers.stream()
                                .map(offer -> new MapSqlParameterSource()
                                                .addValue("tutorId", tutorId)
                                                .addValue("languageCode", offer.getLanguage().getCode())
                                                .addValue("minLevel", offer.getMinLevel().name())
                                                .addValue("maxLevel", offer.getMaxLevel().name())
                                                .addValue("hourlyRate", hourlyRate)
                                                .addValue("currency", currency))
                                .toArray(SqlParameterSource[]::new);

                jdbcTemplate.batchUpdate(INSERT_LANGUAGE, batch);
        }

        @Override
        public void createAvailability(final long tutorId, final List<WeeklyTimeRange> ranges) {
                insertAvailabilityBatch(tutorId, ranges);
        }

        @Override
        public void updateProfile(final long tutorId, final String headline, final String presentation,
                        final Set<Modality> modalities, final Neighborhood neighborhood) {
                jdbcTemplate.update(UPDATE_PROFILE, new MapSqlParameterSource()
                                .addValue("headline", headline)
                                .addValue("presentation", presentation)
                                .addValue("neighborhoodId", neighborhood == null ? null : neighborhood.getId())
                                .addValue("tutorId", tutorId));

                jdbcTemplate.update(DELETE_MODALITIES, new MapSqlParameterSource("tutorId", tutorId));
                final SqlParameterSource[] batch = modalities.stream()
                                .map(modality -> new MapSqlParameterSource()
                                                .addValue("tutorId", tutorId)
                                                .addValue("modality", modality.name()))
                                .toArray(SqlParameterSource[]::new);
                jdbcTemplate.batchUpdate(INSERT_MODALITY, batch);
        }

        @Override
        public void updateLanguages(final long tutorId, final List<LanguageOffer> offers, final BigDecimal hourlyRate,
                        final String currency) {
                jdbcTemplate.update(DELETE_LANGUAGES, new MapSqlParameterSource("tutorId", tutorId));
                createLanguages(tutorId, offers, hourlyRate, currency);
        }

        @Override
        public void updateAvailability(final long tutorId, final List<WeeklyTimeRange> ranges) {
                jdbcTemplate.update(EXPIRE_AVAILABILITY, new MapSqlParameterSource("tutorId", tutorId));
                insertAvailabilityBatch(tutorId, ranges);
        }

        private void insertAvailabilityBatch(final long tutorId, final List<WeeklyTimeRange> ranges) {
                if (ranges.isEmpty()) {
                        return;
                }

                final SqlParameterSource[] batch = ranges.stream()
                                .map(range -> new MapSqlParameterSource()
                                                .addValue("tutorId", tutorId)
                                                .addValue("weekday", range.getWeekday())
                                                .addValue("timeStart", Time.valueOf(range.getTimeStart()))
                                                .addValue("timeEnd", Time.valueOf(range.getTimeEnd())))
                                .toArray(SqlParameterSource[]::new);

                jdbcTemplate.batchUpdate(INSERT_AVAILABILITY, batch);
        }

        @Override
        public List<Tutor> search(final TutorSearchCriteria criteria) {
                final TutorSearchQuery query = new TutorSearchQuery(criteria);

                // 1 + 1 queries

                // First query, get ids
                final String idsSql = SEARCH_PAGE_IDS
                                + query.whereClause()
                                + " GROUP BY p.tutor_id, u.name, p.created_at"
                                + " ORDER BY " + query.orderBy()
                                + " LIMIT :limit OFFSET :offset";

                final List<Long> ids = jdbcTemplate.query(idsSql, query.pageParams(),
                                (rs, rowNum) -> rs.getLong("tutor_id"));

                if (ids.isEmpty()) {
                        return Collections.emptyList();
                }

                // Second query, get the actual objects
                final List<Tutor> tutors = jdbcTemplate.query(
                                SEARCH_PAGE_BY_IDS, new MapSqlParameterSource("ids", ids), TUTORS_EXTRACTOR);

                final Map<Long, Tutor> tutorsById = tutors.stream()
                                .collect(Collectors.toMap(Tutor::getId, tutor -> tutor));

                return ids.stream()
                                .map(tutorsById::get)
                                .collect(Collectors.toList());
        }

        @Override
        public int count(final TutorSearchCriteria criteria) {
                final TutorSearchQuery query = new TutorSearchQuery(criteria);

                return jdbcTemplate.queryForObject(
                                COUNT_SEARCH + query.whereClause(), query.filterParams(), Integer.class);
        }

        @Override
        public Optional<Tutor> findPublishedById(final long tutorId) {
                final SqlParameterSource params = new MapSqlParameterSource("tutorId", tutorId);

                return jdbcTemplate.query(SELECT_BY_ID, params, TUTORS_EXTRACTOR).stream()
                                .findFirst()
                                .map(tutor -> withAvailability(tutor, params));
        }

        /**
         * The same profile, now with its weekly schedule: the tutor page renders it.
         */
        private Tutor withAvailability(final Tutor tutor, final SqlParameterSource params) {
                return tutor.toBuilder()
                                .availability(jdbcTemplate.query(SELECT_AVAILABILITY, params, AVAILABILITY_MAPPER))
                                .build();
        }

        @Override
        public Map<Long, Integer> recommend(final Language language, final ProficiencyLevel level,
                        final Set<Modality> modalities, final Set<TimeBand> timeBands, final boolean weekend,
                        final BigDecimal maxHourlyRate, final int limit) {

                final MapSqlParameterSource params = new MapSqlParameterSource();
                final List<String> scoreClauses = new ArrayList<>();
                int totalCriteria = 0;

                final StringBuilder where = new StringBuilder(" WHERE p.published = TRUE");
                if (language != null) {
                        where.append(" AND EXISTS ("
                                + "SELECT 1 FROM tutor_languages tl WHERE tl.tutor_id = p.tutor_id"
                                + " AND tl.language_code = :recLanguage"
                                + ")");
                        params.addValue("recLanguage", language.getCode());
                }

                // 1. Level match: a tutor teaching that language covers this level.
                if (level != null) {
                        totalCriteria++;
                        if (language != null) {
                                scoreClauses.add("CASE WHEN EXISTS ("
                                        + "SELECT 1 FROM tutor_languages tl WHERE tl.tutor_id = p.tutor_id"
                                        + " AND tl.language_code = :recLanguage"
                                        + " AND tl.min_level <= :recLevel AND tl.max_level >= :recLevel"
                                        + ") THEN 1 ELSE 0 END");
                        } else {
                                scoreClauses.add("CASE WHEN EXISTS ("
                                        + "SELECT 1 FROM tutor_languages tl WHERE tl.tutor_id = p.tutor_id"
                                        + " AND tl.min_level <= :recLevel AND tl.max_level >= :recLevel"
                                        + ") THEN 1 ELSE 0 END");
                        }
                        params.addValue("recLevel", level.name());
                }

                // 2. Modality match: the tutor offers at least one of the requested modalities.
                if (!modalities.isEmpty()) {
                        totalCriteria++;
                        scoreClauses.add("CASE WHEN EXISTS ("
                                + "SELECT 1 FROM tutor_modalities tm WHERE tm.tutor_id = p.tutor_id"
                                + " AND tm.modality IN (:recModalities)"
                                + ") THEN 1 ELSE 0 END");
                        params.addValue("recModalities", modalities.stream()
                                .map(Modality::name).collect(Collectors.toList()));
                }

                // 3. Time band / weekend match: the tutor has availability in at least one of the
                //    selected time bands or on weekends.
                if (!timeBands.isEmpty() || weekend) {
                        totalCriteria++;
                        final List<String> scheduleClauses = new ArrayList<>();
                        int bandIdx = 0;
                        for (final TimeBand band : timeBands) {
                                final String startParam = "recBandStart" + bandIdx;
                                final String endParam = "recBandEnd" + bandIdx;
                                scheduleClauses.add("(a.time_start < :" + endParam
                                        + " AND a.time_end > :" + startParam + ")");
                                params.addValue(startParam, Time.valueOf(band.getStart()));
                                params.addValue(endParam, Time.valueOf(band.getEnd()));
                                bandIdx++;
                        }
                        if (weekend) {
                                scheduleClauses.add("a.weekday IN (5, 6)");
                        }
                        scoreClauses.add("CASE WHEN EXISTS ("
                                + "SELECT 1 FROM availability_rules a WHERE a.tutor_id = p.tutor_id AND"
                                + CURRENT_AVAILABILITY
                                + " AND (" + String.join(" OR ", scheduleClauses) + ")"
                                + ") THEN 1 ELSE 0 END");
                }

                // 4. Price match: the tutor's rate for the selected language is within budget.
                if (maxHourlyRate != null) {
                        totalCriteria++;
                        if (language != null) {
                                scoreClauses.add("CASE WHEN EXISTS ("
                                        + "SELECT 1 FROM tutor_languages tl WHERE tl.tutor_id = p.tutor_id"
                                        + " AND tl.language_code = :recLanguage"
                                        + " AND tl.hourly_rate <= :recMaxRate"
                                        + ") THEN 1 ELSE 0 END");
                        } else {
                                scoreClauses.add("CASE WHEN EXISTS ("
                                        + "SELECT 1 FROM tutor_languages tl WHERE tl.tutor_id = p.tutor_id"
                                        + " AND tl.hourly_rate <= :recMaxRate"
                                        + ") THEN 1 ELSE 0 END");
                        }
                        params.addValue("recMaxRate", maxHourlyRate);
                }

                // Build the score expression: if no criteria specified, everyone scores 100.
                final String scoreExpr;
                if (totalCriteria == 0) {
                        scoreExpr = "100";
                } else {
                        scoreExpr = "CAST((" + String.join(" + ", scoreClauses)
                                + ") * 100 / " + totalCriteria + " AS INTEGER)";
                }

                final String sql = "SELECT p.tutor_id AS tutor_id, "
                        + scoreExpr + " AS affinity"
                        + " FROM tutor_profiles p"
                        + where.toString()
                        + " ORDER BY affinity DESC, p.created_at DESC, p.tutor_id DESC"
                        + " LIMIT :recLimit";
                params.addValue("recLimit", limit);

                final Map<Long, Integer> result = new LinkedHashMap<>();
                jdbcTemplate.query(sql, params, (rs, rowNum) -> {
                        result.put(rs.getLong("tutor_id"), rs.getInt("affinity"));
                        return null;
                });
                return result;
        }
}
