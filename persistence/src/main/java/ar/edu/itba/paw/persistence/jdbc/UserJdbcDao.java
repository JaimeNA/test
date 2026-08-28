package ar.edu.itba.paw.persistence.jdbc;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.UserDao;

@Repository
public class UserJdbcDao implements UserDao {

    private static final String TABLE = "users";
    private static final String ID_COLUMN = "user_id";

    private final SimpleJdbcInsert insert;

    @Autowired
    public UserJdbcDao(final DataSource dataSource) {
        this.insert = new SimpleJdbcInsert(dataSource)
                .withTableName(TABLE)
                .usingGeneratedKeyColumns(ID_COLUMN);
    }

    @Override
    public User create(final String email, final String name, final String locale) {
        final OffsetDateTime createdAt = OffsetDateTime.now();

        final Map<String, Object> values = new HashMap<>();
        values.put("email", email);
        values.put("name", name);
        values.put("locale", locale);
        values.put("created_at", Timestamp.from(createdAt.toInstant()));

        final long userId = insert.executeAndReturnKey(values).longValue();

        return new User(userId, email, null, name, null, locale, createdAt);
    }
}
