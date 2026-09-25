package ar.edu.itba.paw.persistence.config;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
public class SchemaCreationTest {

    private static final List<String> EXPECTED_TABLES = List.of(
            "USERS", "ROLES", "USER_ROLES", "IMAGES", "TUTOR_PROFILES", "TUTOR_LANGUAGES", "NEIGHBORHOODS",
            "CLASS_RECORDS", "REVIEWS");

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Test
    void schemaCreatesAllTables() {
        final List<String> tables = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC'",
                String.class);

        assertTrue(tables.containsAll(EXPECTED_TABLES),
                "Faltan tablas: esperadas " + EXPECTED_TABLES + " pero el schema tiene " + tables);
    }

    @Test
    void schemaSeedsCatalogRoles() {
        final List<String> roles = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT role_name FROM roles ORDER BY role_name", String.class);

        assertEquals(List.of("ROLE_STUDENT", "ROLE_TUTOR"), roles);
    }

    @Test
    void schemaSeedsThe48CabaNeighborhoods() {
        final Integer count = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM neighborhoods", Integer.class);
        final String first = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT name FROM neighborhoods WHERE neighborhood_id = 1", String.class);

        assertEquals(48, count);
        assertEquals("Agronomía", first);
    }
}
