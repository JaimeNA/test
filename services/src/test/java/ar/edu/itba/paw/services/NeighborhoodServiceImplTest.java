package ar.edu.itba.paw.services;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.persistence.NeighborhoodDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NeighborhoodServiceImplTest {

    private static final Neighborhood PALERMO = new Neighborhood(22, "Palermo");

    @Mock
    private NeighborhoodDao neighborhoodDao;

    @InjectMocks
    private NeighborhoodServiceImpl neighborhoodService;

    @Test
    void listAllReturnsTheCatalogTheDaoHolds() {
        // Arrange
        final List<Neighborhood> catalog = Arrays.asList(new Neighborhood(1, "Agronomía"), PALERMO);
        when(neighborhoodDao.findAll()).thenReturn(catalog);

        // Act
        final List<Neighborhood> listed = neighborhoodService.listAll();

        // Assert
        assertEquals(catalog, listed);
    }

    @Test
    void findByIdReturnsTheNeighborhoodWhenItExists() {
        // Arrange
        when(neighborhoodDao.findById(22)).thenReturn(Optional.of(PALERMO));

        // Act
        final Optional<Neighborhood> found = neighborhoodService.findById(22);

        // Assert
        assertTrue(found.isPresent());
        assertEquals(PALERMO, found.get());
    }

    @Test
    void findByIdIsEmptyWhenTheNeighborhoodDoesNotExist() {
        // Arrange
        when(neighborhoodDao.findById(999)).thenReturn(Optional.empty());

        // Act
        final Optional<Neighborhood> found = neighborhoodService.findById(999);

        // Assert
        assertFalse(found.isPresent());
    }
}
