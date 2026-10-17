package ar.edu.itba.paw.services;

import java.util.Collection;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.persistence.CertificateDao;

@Service
public class CertificateServiceImpl implements CertificateService {

    private final CertificateDao certificateDao;

    @Autowired
    public CertificateServiceImpl(final CertificateDao certificateDao) {
        this.certificateDao = certificateDao;
    }

    @Transactional
    @Override
    public Certificate store(final FileContentDTO content) {
        return certificateDao.create(content);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<Certificate> findById(final long certificateId) {
        return certificateDao.findById(certificateId);
    }

    @Transactional
    @Override
    public void deleteAll(final Collection<Long> certificateIds) {
        certificateDao.deleteAll(certificateIds);
    }
}
