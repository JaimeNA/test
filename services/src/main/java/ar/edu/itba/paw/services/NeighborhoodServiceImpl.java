package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.persistence.NeighborhoodDao;

@Service
public class NeighborhoodServiceImpl implements NeighborhoodService {

    private final NeighborhoodDao neighborhoodDao;

    @Autowired
    public NeighborhoodServiceImpl(final NeighborhoodDao neighborhoodDao) {
        this.neighborhoodDao = neighborhoodDao;
    }

    @Transactional(readOnly = true)
    @Override
    public List<Neighborhood> listAll() {
        return neighborhoodDao.findAll();
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<Neighborhood> findById(final long id) {
        return neighborhoodDao.findById(id);
    }
}
