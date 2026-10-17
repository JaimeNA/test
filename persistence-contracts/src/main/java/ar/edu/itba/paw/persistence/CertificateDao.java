package ar.edu.itba.paw.persistence;

import java.util.Collection;
import java.util.Optional;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.dto.FileContentDTO;

/**
 * Owner of the {@code certificates} table. The bytes live here rather than in
 * {@code tutor_languages}, so no tutor listing ever loads them.
 */
public interface CertificateDao {

    Certificate create(FileContentDTO content);

    Optional<Certificate> findById(long certificateId);

    /** Deletes them all in a single statement; an empty collection deletes nothing. */
    void deleteAll(Collection<Long> certificateIds);
}
