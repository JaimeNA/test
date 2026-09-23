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
        final List<Neighborhood> catalog = Arrays.asList(new Neighborhood(1, "Agronomía"), PALERMO);
        when(neighborhoodDao.findAll()).thenReturn(catalog);

        final List<Neighborhood> listed = neighborhoodService.listAll();

        assertEquals(catalog, listed);
    }

    @Test
    void findByIdReturnsTheNeighborhoodWhenItExists() {
        when(neighborhoodDao.findById(22)).thenReturn(Optional.of(PALERMO));

        final Optional<Neighborhood> found = neighborhoodService.findById(22);

        assertTrue(found.isPresent());
        assertEquals(PALERMO, found.get());
    }

    @Test
    void findByIdIsEmptyWhenTheNeighborhoodDoesNotExist() {
        when(neighborhoodDao.findById(999)).thenReturn(Optional.empty());

        final Optional<Neighborhood> found = neighborhoodService.findById(999);

        assertFalse(found.isPresent());
    }
}
