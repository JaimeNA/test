package ar.edu.itba.paw.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ResultSetExtractor;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;

/**
 * Groups the profile-user-languages-categories JOIN result set in memory: the
 * rows of one tutor (one per language and category pair) become one
 * {@link Tutor} with its languages and its category set. Grouped here rather
 * than with a subquery per tutor, which would be an N+1 in disguise.
 *
 * The two joins multiply rows, so a language shows up once per category: it
 * is kept by its id, only the first time.
 *
 * The tutors keep the order the query returned them in: pagination and the
 * ORDER BY are the SQL's job.
 */
final class TutorResultSetExtractor implements ResultSetExtractor<List<Tutor>> {

    @Override
    public List<Tutor> extractData(final ResultSet rs) throws SQLException, DataAccessException {
        final Map<Long, Tutor.Builder> profiles = new LinkedHashMap<>();
        final Map<Long, Map<Long, TutorLanguage>> languages = new HashMap<>();
        final Map<Long, Set<TutorCategory>> categories = new HashMap<>();

        while (rs.next()) {
            final long tutorId = rs.getLong("tutor_id");
            if (!profiles.containsKey(tutorId)) {
                profiles.put(tutorId, mapProfile(rs, tutorId));
                languages.put(tutorId, new LinkedHashMap<>());
                categories.put(tutorId, EnumSet.noneOf(TutorCategory.class));
            }
            final TutorLanguage language = mapLanguage(rs, tutorId);
            languages.get(tutorId).putIfAbsent(language.getId(), language);

            final String category = rs.getString("category");
            if (category != null) {
                categories.get(tutorId).add(TutorCategory.valueOf(category));
            }
        }

        return profiles.entrySet().stream()
                .map(entry -> entry.getValue()
                        .languages(new ArrayList<>(languages.get(entry.getKey()).values()))
                        .categories(categories.get(entry.getKey()))
                        .build())
                .collect(Collectors.toList());
    }

    private static Tutor.Builder mapProfile(final ResultSet rs, final long tutorId) throws SQLException {
        return Tutor.builder(tutorId)
                .user(new User(
                    tutorId, 
                    rs.getString("email"), 
                    null, 
                    rs.getString("name"),
                    null, 
                    rs.getString("locale"), 
                    ZoneId.of(rs.getString("user_timezone")),
                    offsetOf(rs.getTimestamp("user_created_at")),
                    nullableLong(rs, "profile_image_id"), 
                    null,
                    rs.getBoolean("enabled")
                ))
                .headline(rs.getString("headline"))
                .presentation(rs.getString("presentation"))
                .published(rs.getBoolean("published"))
                .minutesPerClass(rs.getShort("minutes_per_class"))
                .modalities(modalitiesOf(rs))
                .neighborhood(neighborhoodOf(rs))
                .createdAt(offsetOf(rs.getTimestamp("profile_created_at")));
    }

    /** {@code null} for a tutor with no neighborhood (only teaches online). */
    private static Neighborhood neighborhoodOf(final ResultSet rs) throws SQLException {
        final long id = rs.getLong("neighborhood_id");
        return rs.wasNull() ? null : new Neighborhood(id, rs.getString("neighborhood_name"));
    }

    private static Set<Modality> modalitiesOf(final ResultSet rs) throws SQLException {
        final Set<Modality> modalities = EnumSet.noneOf(Modality.class);
        if (rs.getBoolean("offers_virtual")) modalities.add(Modality.VIRTUAL);
        if (rs.getBoolean("offers_presencial")) modalities.add(Modality.PRESENCIAL);
        return modalities;
    }

    private static TutorLanguage mapLanguage(final ResultSet rs, final long tutorId) throws SQLException {
        return new TutorLanguage(
                rs.getLong("tutor_language_id"),
                tutorId,
                Language.fromCode(rs.getString("language_code")),
                ProficiencyLevel.valueOf(rs.getString("min_level")),
                ProficiencyLevel.valueOf(rs.getString("max_level")),
                rs.getBigDecimal("hourly_rate"),
                rs.getString("currency").trim());
    }

    /** getLong would return 0 for a NULL: the profile photo is optional. */
    private static Long nullableLong(final ResultSet rs, final String column) throws SQLException {
        final long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    /** Read as the instant it is; the offset it is shown with is the viewer's business, not the server's. */
    private static OffsetDateTime offsetOf(final Timestamp timestamp) {
        return timestamp.toInstant().atOffset(ZoneOffset.UTC);
    }
}
