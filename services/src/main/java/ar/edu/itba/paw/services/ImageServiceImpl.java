package ar.edu.itba.paw.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.dto.ImageContentDTO;
import ar.edu.itba.paw.persistence.ImageDao;
import ar.edu.itba.paw.model.exceptions.ImageNotFoundException;

@Service
public class ImageServiceImpl implements ImageService {

    private final ImageDao imageDao;

    @Autowired
    public ImageServiceImpl(final ImageDao imageDao) {
        this.imageDao = imageDao;
    }

    @Transactional
    @Override
    public Image store(final ImageContentDTO content) {
        return imageDao.create(content);
    }

    @Transactional(readOnly = true)
    @Override
    public Image getById(final long imageId) {
        return imageDao.findById(imageId)
                .orElseThrow(() -> new ImageNotFoundException(imageId));
    }

    @Transactional
    @Override
    public void delete(final long imageId) {
        imageDao.delete(imageId);
    }
}
