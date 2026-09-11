package ar.edu.itba.paw.services;

import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.TutorPublication;
import ar.edu.itba.paw.model.TutorSearchCriteria;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.AlreadyTutorException;
import ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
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
    private final NeighborhoodService neighborhoodService;
    private final RoleService roleService;

    @Autowired
    public TutorServiceImpl(final TutorDao tutorDao, final UserService userService,
                            final ImageService imageService, final NeighborhoodService neighborhoodService,
                            final RoleService roleService) {
        this.tutorDao = tutorDao;
        this.userService = userService;
        this.imageService = imageService;
        this.neighborhoodService = neighborhoodService;
        this.roleService = roleService;
    }

    @Transactional
    @Override
    public Tutor publish(final long userId, final TutorPublication publication) {
        final User user = userService.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        // tutor_profiles.tutor_id is the user's own id (1:1, no surrogate),
        // so a second publish would otherwise reach the DAO and blow up on
        // the primary key: catch it here as the domain rule it actually is.
        if (tutorDao.findPublishedById(userId).isPresent()) {
            throw new AlreadyTutorException(userId);
        }
        roleService.assign(user.getUserId(), Role.TUTOR);

        // A freshly published tutor starts out looking like their account:
        // same photo, until they upload a different one for the tutor
        // profile. Without this a brand-new tutor profile showed the
        // placeholder even though the user already had a photo.
        //
        // Not a ternary: Long ?: long (Image.getImageId() returns a
        // primitive) forces the compiler to unbox the Long branch
        // unconditionally, and that branch is null exactly when the user
        // has no account photo either (see updateProfile below).
        final Long profileImageId;
        if (publication.hasProfilePhoto()) {
            profileImageId = imageService.store(publication.getProfilePhoto()).getImageId();
        } else {
            profileImageId = user.getProfileImageId();
        }

        final Neighborhood neighborhood = resolveNeighborhood(publication.getEffectiveNeighborhoodId());

        final Tutor tutor = tutorDao.createProfile(
                user,
                NO_HEADLINE,
                publication.getPresentation(),
                PUBLISHED_ON_CREATION,
                Tutor.DEFAULT_MINUTES_PER_CLASS,
                publication.getModalities(),
                neighborhood,
                profileImageId);

        tutorDao.createLanguages(tutor.getId(), publication.getLanguages(),
                publication.getHourlyRate(), TutorLanguage.DEFAULT_CURRENCY);

        final List<WeeklyTimeRange> availability = WeeklyTimeRange.merge(publication.getAvailability());
        tutorDao.createAvailability(tutor.getId(), availability);

        LOGGER.info("Perfil de tutor publicado: tutorId={}, idiomas={}, franjas={}",
                tutor.getId(), publication.getLanguages().size(), availability.size());

        return tutor;
    }

    /**
     * The catalog id the form sent, turned into a {@link Neighborhood}. The
     * foreign key would already reject an unknown id; resolving it here turns
     * that into a domain error instead of a raw constraint violation.
     */
    private Neighborhood resolveNeighborhood(final Long neighborhoodId) {
        if (neighborhoodId == null) {
            return null;
        }
        return neighborhoodService.findById(neighborhoodId)
                .orElseThrow(() -> new NeighborhoodNotFoundException(neighborhoodId));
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

    @Transactional
    @Override
    public Tutor updateProfile(final long tutorId, final TutorPublication publication) {
        final Tutor current = tutorDao.findPublishedById(tutorId)
                .orElseThrow(() -> new TutorNotFoundException(tutorId));

        final Neighborhood neighborhood = resolveNeighborhood(publication.getEffectiveNeighborhoodId());

        // Not a ternary: Long ?: long (Image.getImageId() returns a
        // primitive) forces the compiler to unbox the Long branch
        // unconditionally, and that branch is null exactly when the tutor
        // never had a photo before.
        final Long profileImageId;
        if (publication.hasProfilePhoto()) {
            profileImageId = imageService.store(publication.getProfilePhoto()).getImageId();
        } else {
            profileImageId = current.getProfileImageId();
        }

        tutorDao.updateProfile(tutorId, current.getHeadline(), publication.getPresentation(),
                publication.getModalities(), neighborhood, profileImageId);

        tutorDao.updateLanguages(tutorId, publication.getLanguages(), publication.getHourlyRate(),
                TutorLanguage.DEFAULT_CURRENCY);

        final List<WeeklyTimeRange> availability = WeeklyTimeRange.merge(publication.getAvailability());
        tutorDao.updateAvailability(tutorId, availability);

        LOGGER.info("Perfil de tutor actualizado: tutorId={}, idiomas={}, franjas={}",
                tutorId, publication.getLanguages().size(), availability.size());

        return tutorDao.findPublishedById(tutorId).orElseThrow(() -> new TutorNotFoundException(tutorId));
    }
}
