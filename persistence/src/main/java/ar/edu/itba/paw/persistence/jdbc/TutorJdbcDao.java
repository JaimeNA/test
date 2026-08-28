package ar.edu.itba.paw.persistence.jdbc;

import java.math.BigDecimal;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.persistence.TutorDao;

@Repository
public class TutorJdbcDao implements TutorDao {

    private static final String INSERT_PROFILE =
            "INSERT INTO tutor_profiles "
            + "(tutor_id, headline, presentation, published, minutes_per_class, modality, address, profile_image_id, created_at) "
            + "VALUES (:tutorId, :headline, :presentation, :published, :minutesPerClass, :modality, :address, :profileImageId, :createdAt)";

    private static final String INSERT_LANGUAGE =
            "INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency) "
            + "VALUES (:tutorId, :languageCode, :minLevel, :maxLevel, :hourlyRate, :currency)";

    private static final String INSERT_AVAILABILITY =
            "INSERT INTO availability_rules (tutor_id, weekday, time_start, time_end) "
            + "VALUES (:tutorId, :weekday, :timeStart, :timeEnd)";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public TutorJdbcDao(final DataSource dataSource) {
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public Tutor createProfile(final long tutorId, final String headline, final String presentation,
                               final boolean published, final short minutesPerClass, final Modality modality,
                               final String address, final Long profileImageId) {
        final LocalDateTime createdAt = LocalDateTime.now();

        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("tutorId", tutorId)
                .addValue("headline", headline)
                .addValue("presentation", presentation)
                .addValue("published", published)
                .addValue("minutesPerClass", minutesPerClass)
                .addValue("modality", modality.name())
                .addValue("address", address)
                .addValue("profileImageId", profileImageId)
                .addValue("createdAt", Timestamp.valueOf(createdAt));

        jdbcTemplate.update(INSERT_PROFILE, params);

        return Tutor.builder(tutorId)
                .headline(headline)
                .presentation(presentation)
                .published(published)
                .minutesPerClass(minutesPerClass)
                .modality(modality)
                .address(address)
                .profileImageId(profileImageId)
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
}
