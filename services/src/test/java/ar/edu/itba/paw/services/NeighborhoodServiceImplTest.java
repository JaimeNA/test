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

    @Mock
    private NeighborhoodDao neighborhoodDao;

    @InjectMocks
    private NeighborhoodServiceImpl neighborhoodService;

    @Test
    void listAllDevuelveElCatalogoDelDao() {
        final List<Neighborhood> catalog = Arrays.asList(
                new Neighborhood(1, "Agronomía"), new Neighborhood(22, "Palermo"));
        when(neighborhoodDao.findAll()).thenReturn(catalog);

        assertEquals(catalog, neighborhoodService.listAll());
    }

    @Test
    void findByIdDevuelveElBarrioCuandoExiste() {
        final Neighborhood palermo = new Neighborhood(22, "Palermo");
        when(neighborhoodDao.findById(22)).thenReturn(Optional.of(palermo));

        assertTrue(neighborhoodService.findById(22).isPresent());
        assertEquals(palermo, neighborhoodService.findById(22).get());
    }

    @Test
    void findByIdVacioCuandoNoExiste() {
        when(neighborhoodDao.findById(999)).thenReturn(Optional.empty());

        assertFalse(neighborhoodService.findById(999).isPresent());
    }
}
