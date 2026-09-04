package ar.edu.itba.paw.services;

import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.TutorPublication;
import ar.edu.itba.paw.model.TutorSearchCriteria;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.persistence.TutorDao;

@Service
public class TutorServiceImpl implements TutorService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TutorServiceImpl.class);

    /** Publicar el perfil es justamente lo que hace el alta: nace visible. */
    private static final boolean PUBLISHED_ON_CREATION = true;

    /** Hasta que el alta pregunte el idioma, el perfil nace en es. */
    private static final String DEFAULT_LOCALE = "es";

    /** El alta todavia no pide un titular; el perfil se muestra por su descripcion. */
    private static final String NO_HEADLINE = null;

    private final TutorDao tutorDao;
    private final UserService userService;
    private final ImageService imageService;

    @Autowired
    public TutorServiceImpl(final TutorDao tutorDao, final UserService userService,
                            final ImageService imageService) {
        this.tutorDao = tutorDao;
        this.userService = userService;
        this.imageService = imageService;
    }

    @Transactional
    @Override
    public Tutor publish(final TutorPublication publication) {
        final User user = userService.create(publication.getEmail(), publication.getName(), DEFAULT_LOCALE);

        final Long profileImageId = publication.hasProfilePhoto()
                ? imageService.store(publication.getProfilePhoto()).getImageId()
                : null;

        final Tutor tutor = tutorDao.createProfile(
                user,
                NO_HEADLINE,
                publication.getPresentation(),
                PUBLISHED_ON_CREATION,
                Tutor.DEFAULT_MINUTES_PER_CLASS,
                publication.getModalities(),
                publication.getEffectiveAddress(),
                profileImageId);

        tutorDao.createLanguages(tutor.getId(), publication.getLanguages(),
                publication.getHourlyRate(), TutorLanguage.DEFAULT_CURRENCY);

        final List<WeeklyTimeRange> availability = WeeklyTimeRange.merge(publication.getAvailability());
        tutorDao.createAvailability(tutor.getId(), availability);

        LOGGER.info("Perfil de tutor publicado: tutorId={}, idiomas={}, franjas={}",
                tutor.getId(), publication.getLanguages().size(), availability.size());

        return tutor;
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Tutor> search(final TutorSearchCriteria criteria) {
        final int totalItems = tutorDao.count(criteria);
        final List<Tutor> tutors = totalItems == 0 ? Collections.emptyList() : tutorDao.search(criteria);

        return new Page<>(tutors, criteria.getPage(), criteria.getPageSize(), totalItems);
    }

    @Transactional(readOnly = true)
    @Override
    public Tutor getPublishedById(final long tutorId) {
        return tutorDao.findPublishedById(tutorId)
                .orElseThrow(() -> new TutorNotFoundException(tutorId));
    }

}
