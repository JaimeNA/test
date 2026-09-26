package ar.edu.itba.paw.persistence.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * H7.1: users.profile_image_id exists, is nullable (defaults to null: most
 * users never upload a photo), is the one place a profile photo lives
 * (tutor_profiles has no copy of its own), and clears itself instead of
 * blocking a delete when the image goes away (ON DELETE SET NULL).
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class UsersProfileImageColumnTest {

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Test
    void newUserHasNoProfileImageByDefault() {
        // Arrange
        final String email = "noimg@test.com";

        // Act
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, "No Image", "es");

        // Assert
        final Long profileImageId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT profile_image_id FROM users WHERE email = ?", Long.class, email);
        assertNull(profileImageId);
    }

    @Test
    void deletingTheImageClearsTheUsersProfileImageIdInsteadOfBlockingTheDelete() {
        // Arrange
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO images (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                "image/png", 3, new byte[] {1, 2, 3});
        final long imageId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT image_id FROM images WHERE content_type = ?", Long.class, "image/png");
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale, profile_image_id) VALUES (?, ?, ?, ?)",
                "withimg@test.com", "With Image", "es", imageId);

        // Act
        jdbcTemplate.getJdbcOperations().update("DELETE FROM images WHERE image_id = ?", imageId);

        // Assert
        final Long profileImageId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT profile_image_id FROM users WHERE email = ?", Long.class, "withimg@test.com");
        assertNull(profileImageId);
    }
}
