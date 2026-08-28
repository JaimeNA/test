package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.Image;

public interface ImageService {

    /**
     * Guarda los bytes de una imagen. El formato se detecta de los bytes, no
     * del Content-Type que declara el cliente.
     *
     * @throws ar.edu.itba.paw.services.exceptions.UnsupportedImageFormatException
     *         si los bytes no son una imagen soportada.
     */
    Image store(byte[] bytes);

    /**
     * @throws ar.edu.itba.paw.services.exceptions.ImageNotFoundException
     *         si no existe esa imagen.
     */
    Image getById(long imageId);
}
