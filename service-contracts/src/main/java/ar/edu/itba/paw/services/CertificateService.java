package ar.edu.itba.paw.services;

import java.util.Collection;
import java.util.Optional;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.dto.FileContentDTO;

/**
 * The files tutors upload as proof of level. Which language a certificate
 * backs is {@link TutorService}'s business: this service only stores, serves
 * and deletes the files.
 */
public interface CertificateService {

    /**
     * Stores a certificate. Its content type was already detected from the
     * bytes by whoever received the upload; it is stored as given.
     */
    Certificate store(FileContentDTO content);

    /**
     * Empty if there is none: the caller knows which tutor and language it was
     * looking for, so it is the one that reports it.
     */
    Optional<Certificate> findById(long certificateId);

    /** Deletes them all at once; an empty collection deletes nothing. */
    void deleteAll(Collection<Long> certificateIds);
}
