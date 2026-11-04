package ar.edu.itba.paw.webapp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.TutorService;

/**
 * Serves the certificates of the languages a tutor teaches, to anyone who
 * can see the profile (a paused one, only its tutor).
 * Uploading, replacing and removing them is part of the profile form
 * ({@code TutorController}).
 */
@Controller
public class CertificateController {

    private final TutorService tutorService;

    @Autowired
    public CertificateController(final TutorService tutorService) {
        this.tutorService = tutorService;
    }

    /**
     * Shown in the browser rather than downloaded. nosniff keeps the browser
     * from second-guessing the content type that was detected from the bytes.
     */
    @RequestMapping(value = "/tutors/{tutorId:\\d+}/certificates/{language}", method = RequestMethod.GET)
    public ResponseEntity<byte[]> certificate(@PathVariable final long tutorId,
                                              @PathVariable final Language language,
                                              @ModelAttribute("currentUser") final User currentUser) {
        final Long viewerId = currentUser == null ? null : currentUser.getUserId();
        final Certificate certificate = tutorService.getCertificate(tutorId, language, viewerId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(certificate.getContentType()))
                .contentLength(certificate.getSizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(certificate.getBytes());
    }
}
