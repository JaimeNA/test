package ar.edu.itba.paw.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;

@Repository
public class UserJdbcDao implements UserDao {

    private static final String TABLE = "users";
    private static final String ID_COLUMN = "user_id";

    private static final RowMapper<User> ROW_MAPPER = (rs, rowNum) -> {
        final long userId = rs.getLong("user_id");
        final String email = rs.getString("email");
        final String password = rs.getString("password");
        final String name = rs.getString("name");
        final String description = rs.getString("description");
        final String locale = rs.getString("locale");
        final ZoneId timezone = ZoneId.of(rs.getString("timezone"));
        final Timestamp timestamp = rs.getTimestamp("created_at");
        final OffsetDateTime createdAt = timestamp != null ? timestamp.toInstant().atOffset(ZoneOffset.UTC) : null;
        final Long profileImageId = nullableLong(rs, "profile_image_id");
        final String nativeLanguageCode = rs.getString("native_language_code");
        final Language nativeLanguage = nativeLanguageCode == null ? null : Language.fromCode(nativeLanguageCode);
        final Boolean enabled = rs.getBoolean("enabled");
        return new User(userId, email, password, name, description, locale, timezone, createdAt,
                profileImageId, nativeLanguage, enabled);
    };

    /** getLong returns 0 for a NULL: the profile photo is optional. */
    private static Long nullableLong(final ResultSet rs, final String column) throws SQLException {
        final long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private final SimpleJdbcInsert insert;
    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public UserJdbcDao(final DataSource dataSource) {
        this.insert = new SimpleJdbcInsert(dataSource)
                .withTableName(TABLE)
                .usingGeneratedKeyColumns(ID_COLUMN);
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public User create(final String email, final String name, final String password, final String locale,
                       final ZoneId timezone, final Long profileImageId) {
        final OffsetDateTime createdAt = OffsetDateTime.now();

        final Map<String, Object> values = new HashMap<>();
        values.put("email", email);
        values.put("name", name);
        values.put("password", password);
        values.put("locale", locale);
        values.put("timezone", timezone.getId());
        values.put("created_at", Timestamp.from(createdAt.toInstant()));
        values.put("profile_image_id", profileImageId);
        values.put("enabled", false);

        final long userId = insert.executeAndReturnKey(values).longValue();

        return new User(userId, email, password, name, null, locale, timezone, createdAt, profileImageId, null, false);
    }

    private static final String SELECT_COLUMNS =
            "user_id, email, password, name, description, locale, timezone, created_at, "
            + "profile_image_id, native_language_code, enabled";

    @Override
    public Optional<User> findByEmail(final String email) {
        final String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE email = :email";
        return jdbcTemplate.query(sql, new MapSqlParameterSource("email", email), ROW_MAPPER)
                .stream()
                .findFirst();
    }

    @Override
    public Optional<User> findById(final long id) {
        final String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE user_id = :userId";
        return jdbcTemplate.query(sql, new MapSqlParameterSource("userId", id), ROW_MAPPER)
                .stream()
                .findFirst();
    }

    @Override
    public void update(final long userId, final String name, final String locale,
                        final ZoneId timezone, final Long profileImageId, final String nativeLanguageCode) {
        final String sql = "UPDATE users SET name = :name, locale = :locale, "
                + "timezone = :timezone, profile_image_id = :profileImageId, "
                + "native_language_code = :nativeLanguageCode WHERE user_id = :userId";
        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("name", name)
                .addValue("locale", locale)
                .addValue("timezone", timezone.getId())
                .addValue("profileImageId", profileImageId)
                .addValue("nativeLanguageCode", nativeLanguageCode)
                .addValue("userId", userId);
        jdbcTemplate.update(sql, params);
    }

    @Override
    public void updatePassword(final long userId, final String passwordHash) {
        final String sql = "UPDATE users SET password = :password WHERE user_id = :userId";
        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("password", passwordHash)
                .addValue("userId", userId);
        jdbcTemplate.update(sql, params);
    }

    @Override
    public void updateProfileImage(final long userId, final long profileImageId) {
        final String sql = "UPDATE users SET profile_image_id = :profileImageId WHERE user_id = :userId";
        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("profileImageId", profileImageId)
                .addValue("userId", userId);
        jdbcTemplate.update(sql, params);
    }

    @Override
    public void enable(final long userId) {
        jdbcTemplate.update(
            "UPDATE users SET enabled = true WHERE user_id = :userId",
            new MapSqlParameterSource().addValue("userId", userId)
        );
    }
}
