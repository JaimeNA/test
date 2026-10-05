package ar.edu.itba.paw.persistence;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.ImageContent;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class ImageJdbcDaoTest {

    private static final byte[] BYTES = new byte[] {1, 2, 3, 4};
    private static final String CONTENT_TYPE = "image/png";

    @Autowired
    private ImageJdbcDao imageDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Test
    void createPersistsImageAndReturnsIt() {
        // Arrange
        final ImageContent content = new ImageContent(BYTES, CONTENT_TYPE);

        // Act
        final Image created = imageDao.create(content);

        // Assert
        assertTrue(created.getImageId() > 0);
        assertArrayEquals(BYTES, created.getBytes());
        assertEquals(CONTENT_TYPE, created.getContentType());

        final String storedContentType = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT content_type FROM images WHERE image_id = ?", String.class, created.getImageId());
        assertEquals(CONTENT_TYPE, storedContentType);
    }

    @Test
    void findByIdReturnsImageWhenExists() {
        // Arrange
        final long imageId = insertImage(BYTES, CONTENT_TYPE);

        // Act
        final Optional<Image> found = imageDao.findById(imageId);

        // Assert
        assertTrue(found.isPresent());
        assertEquals(imageId, found.get().getImageId());
        assertArrayEquals(BYTES, found.get().getBytes());
        assertEquals(CONTENT_TYPE, found.get().getContentType());
    }

    @Test
    void findByIdReturnsEmptyWhenDoesNotExist() {
        // Arrange: an id strictly greater than any existing row
        final long nonExistentId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COALESCE(MAX(image_id), 0) + 1 FROM images", Long.class);

        // Act
        final Optional<Image> found = imageDao.findById(nonExistentId);

        // Assert
        assertTrue(found.isEmpty());
    }

    @Test
    void deleteRemovesImageFromDatabase() {
        // Arrange
        final long imageId = insertImage(BYTES, CONTENT_TYPE);

        // Act
        imageDao.delete(imageId);

        // Assert
        final Integer count = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM images WHERE image_id = ?", Integer.class, imageId);
        assertEquals(0, count);
    }

    private long insertImage(final byte[] bytes, final String contentType) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO images (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                contentType, bytes.length, bytes);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(image_id) FROM images", Long.class);
    }
}
