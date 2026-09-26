package ar.edu.itba.paw.persistence;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class NeighborhoodJdbcDaoTest {

    /** The 48 official CABA neighborhoods, seeded by schema.sql. */
    private static final int TOTAL_NEIGHBORHOODS = 48;

    @Autowired
    private NeighborhoodJdbcDao neighborhoodDao;

    @Test
    void findAllReturnsTheWholeCatalogOrderedByName() {
        // Arrange: nothing to insert, schema.sql seeds the catalog

        // Act
        final List<Neighborhood> all = neighborhoodDao.findAll();

        // Assert
        final List<String> names = all.stream().map(Neighborhood::getName).collect(Collectors.toList());
        assertEquals(TOTAL_NEIGHBORHOODS, all.size());
        assertEquals(TOTAL_NEIGHBORHOODS, names.stream().distinct().count());
        assertEquals("Agronomía", names.get(0));
        // The ASCII-named majority is in order; accent collation is the DB's call.
        assertEquals(Arrays.asList("Almagro", "Balvanera", "Barracas", "Belgrano"), names.subList(1, 5));
        assertTrue(names.containsAll(Arrays.asList("Palermo", "Recoleta", "Villa Urquiza")));
    }

    @Test
    void findByIdReturnsTheCatalogNeighborhood() {
        // Arrange
        final long palermoId = 22L; // seeded by schema.sql

        // Act
        final Optional<Neighborhood> found = neighborhoodDao.findById(palermoId);

        // Assert
        final Neighborhood palermo = found.orElseThrow(AssertionError::new);
        assertEquals(palermoId, palermo.getId());
        assertEquals("Palermo", palermo.getName());
    }

    @ParameterizedTest
    @ValueSource(longs = {999, 0})
    void findByIdIsEmptyForAnIdOutsideTheCatalog(final long id) {
        // Arrange: nothing to insert, the seeded catalog has no row with this id

        // Act
        final Optional<Neighborhood> found = neighborhoodDao.findById(id);

        // Assert
        assertFalse(found.isPresent());
    }
}
