package ar.edu.itba.paw.persistence;

import java.util.Collection;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.dto.FileContentDTO;

@Repository
public class CertificateJpaDao implements CertificateDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public Certificate create(final FileContentDTO content) {
        final Certificate certificate = new Certificate(content.getBytes(), content.getContentType());
        em.persist(certificate);
        return certificate;
    }

    @Override
    public Optional<Certificate> findById(final long certificateId) {
        return Optional.ofNullable(em.find(Certificate.class, certificateId));
    }

    /** A bulk delete: {@code em.remove} would first load each certificate, bytes included. */
    @Override
    public void deleteAll(final Collection<Long> certificateIds) {
        if (certificateIds.isEmpty()) {
            return;
        }
        em.createQuery("DELETE FROM Certificate c WHERE c.certificateId IN :ids")
                .setParameter("ids", certificateIds)
                .executeUpdate();
    }
}
