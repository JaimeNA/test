package ar.edu.itba.paw.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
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
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;

/**
 * Agrupa en memoria el result set del JOIN perfil-usuario-idiomas: una fila por
 * idioma se convierte en un {@link Tutor} con su lista. Se agrupa aca y no con
 * una subquery por tutor, que seria un N+1 disfrazado.
 *
 * El orden de los tutores es el que trajo la query: la paginacion y el
 * ORDER BY los resuelve el SQL.
 */
final class TutorResultSetExtractor implements ResultSetExtractor<List<Tutor>> {

    @Override
    public List<Tutor> extractData(final ResultSet rs) throws SQLException, DataAccessException {
        final Map<Long, Tutor.Builder> profiles = new LinkedHashMap<>();
        final Map<Long, List<TutorLanguage>> languages = new LinkedHashMap<>();

        while (rs.next()) {
            final long tutorId = rs.getLong("tutor_id");
            if (!profiles.containsKey(tutorId)) {
                profiles.put(tutorId, mapProfile(rs, tutorId));
                languages.put(tutorId, new ArrayList<>());
            }
            languages.get(tutorId).add(mapLanguage(rs, tutorId));
        }

        return profiles.entrySet().stream()
                .map(entry -> entry.getValue().languages(languages.get(entry.getKey())).build())
                .collect(Collectors.toList());
    }

    private static Tutor.Builder mapProfile(final ResultSet rs, final long tutorId) throws SQLException {
        return Tutor.builder(tutorId)
                .user(new User(tutorId, rs.getString("email"), null, rs.getString("name"),
                        null, rs.getString("locale"), rs.getString("user_timezone"),
                        offsetOf(rs.getTimestamp("user_created_at"))))
                .headline(rs.getString("headline"))
                .presentation(rs.getString("presentation"))
                .published(rs.getBoolean("published"))
                .minutesPerClass(rs.getShort("minutes_per_class"))
                .modalities(modalitiesOf(rs))
                .neighborhood(neighborhoodOf(rs))
                .profileImageId(nullableLong(rs, "profile_image_id"))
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

    /** getLong devolveria 0 para un NULL: la foto de perfil es opcional. */
    private static Long nullableLong(final ResultSet rs, final String column) throws SQLException {
        final long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private static OffsetDateTime offsetOf(final Timestamp timestamp) {
        return OffsetDateTime.ofInstant(timestamp.toInstant(), ZoneId.systemDefault());
    }
}
