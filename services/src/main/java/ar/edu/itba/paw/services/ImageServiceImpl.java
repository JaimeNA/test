package ar.edu.itba.paw.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.ImageFormat;
import ar.edu.itba.paw.persistence.ImageDao;
import ar.edu.itba.paw.model.exceptions.ImageNotFoundException;
import ar.edu.itba.paw.model.exceptions.UnsupportedImageFormatException;

@Service
public class ImageServiceImpl implements ImageService {

    private final ImageDao imageDao;

    @Autowired
    public ImageServiceImpl(final ImageDao imageDao) {
        this.imageDao = imageDao;
    }

    @Transactional
    @Override
    public Image store(final byte[] bytes) {
        final ImageFormat format = ImageFormat.detect(bytes)
                .orElseThrow(UnsupportedImageFormatException::new);

        return imageDao.create(bytes, format);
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
