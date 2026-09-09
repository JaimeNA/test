package ar.edu.itba.paw.webapp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.services.ImageService;

/**
 * Sirve los binarios de las imagenes. Si la imagen no existe la respuesta es
 * 404: el placeholder lo decide la vista, no este endpoint.
 */
@Controller
public class ImageController {

    private final ImageService imageService;

    @Autowired
    public ImageController(final ImageService imageService) {
        this.imageService = imageService;
    }

    // FIXME: Change to images to be consistent with the rest of the webapp
    @RequestMapping(value = "/imagenes/{imageId:\\d+}", method = RequestMethod.GET)
    public ResponseEntity<byte[]> image(@PathVariable final long imageId) {
        final Image image = imageService.getById(imageId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .contentLength(image.getSizeBytes())
                .body(image.getBytes());
    }
}
