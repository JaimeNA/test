package ar.edu.itba.paw.persistence;

import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.dto.FileContentDTO;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class ImageJpaDaoTest {

    private static final byte[] BYTES = new byte[] {1, 2, 3, 4};
    private static final String CONTENT_TYPE = "image/png";

    @Autowired
    private ImageJpaDao imageDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    @Test
    void createPersistsImageAndReturnsIt() {
        // Arrange
        final FileContentDTO content = new FileContentDTO(BYTES, CONTENT_TYPE);

        // Act
        final Image created = imageDao.create(content);

        // Assert
        em.flush();
        assertTrue(created.getImageId() > 0);
        assertArrayEquals(BYTES, created.getBytes());
        assertEquals(CONTENT_TYPE, created.getContentType());
        assertEquals(1, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "images",
                "image_id = " + created.getImageId()
                        + " AND content_type = '" + CONTENT_TYPE + "'"
                        + " AND size_bytes = " + BYTES.length));
        final byte[] storedBytes = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT bytes FROM images WHERE image_id = ?", byte[].class, created.getImageId());
        assertArrayEquals(BYTES, storedBytes);
    }

    /**
     * No em.flush() on purpose: signing up with a photo creates the user in the
     * same transaction, and its row (inserted right away) references the new
     * image through {@code users.profile_image_id}, so the image row has to
     * exist before any flush.
     */
    @Test
    void createInsertsRowWithoutWaitingForFlush() {
        // Arrange
        final FileContentDTO content = new FileContentDTO(BYTES, CONTENT_TYPE);

        // Act
        final Image created = imageDao.create(content);

        // Assert
        assertEquals(1, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "images",
                "image_id = " + created.getImageId()));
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
        assertEquals(BYTES.length, found.get().getSizeBytes());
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
        em.flush();
        assertEquals(0, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "images",
                "image_id = " + imageId));
    }

    private long insertImage(final byte[] bytes, final String contentType) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO images (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                contentType, bytes.length, bytes);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(image_id) FROM images", Long.class);
    }
}
