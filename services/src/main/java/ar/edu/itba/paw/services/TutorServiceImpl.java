package ar.edu.itba.paw.services;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.PendingCertificateDTO;
import ar.edu.itba.paw.model.dto.RatingSummaryDTO;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.model.dto.TutorPublicationDTO;
import ar.edu.itba.paw.model.dto.TutorRecommendationCriteriaDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.AlreadyTutorException;
import ar.edu.itba.paw.model.exceptions.CertificateChangedException;
import ar.edu.itba.paw.model.exceptions.CertificateLanguageNotOfferedException;
import ar.edu.itba.paw.model.exceptions.CertificateNotFoundException;
import ar.edu.itba.paw.model.exceptions.DuplicateTutorLanguageException;
import ar.edu.itba.paw.model.exceptions.FavoriteAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.InvalidAdvanceDaysException;
import ar.edu.itba.paw.model.exceptions.SelfFavoriteException;
import ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException;
import ar.edu.itba.paw.model.exceptions.TooManyCategoriesException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotFoundException;
import ar.edu.itba.paw.persistence.TutorDao;

@Service
public class TutorServiceImpl implements TutorService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TutorServiceImpl.class);

    /**
     * Publishing a profile is exactly what creating it does: it is born visible.
     */
    private static final boolean PUBLISHED_ON_CREATION = true;

    /**
     * Sign-up doesn't ask for a headline yet; the profile shows its presentation
     * instead.
     */
    private static final String NO_HEADLINE = null;

    private final TutorDao tutorDao;
    private final UserService userService;
    private final RoleService roleService;
    private final NeighborhoodService neighborhoodService;
    private final LanguageNameMatcher languageNameMatcher;
    private final ReviewService reviewService;
    private final CertificateService certificateService;
    private final EmailService emailService;

    @Autowired
    public TutorServiceImpl(final TutorDao tutorDao,
            final UserService userService,
            final RoleService roleService,
            final NeighborhoodService neighborhoodService,
            final LanguageNameMatcher languageNameMatcher,
            final ReviewService reviewService,
            final CertificateService certificateService,
            final EmailService emailService) {
        this.tutorDao = tutorDao;
        this.userService = userService;
        this.roleService = roleService;
        this.neighborhoodService = neighborhoodService;
        this.languageNameMatcher = languageNameMatcher;
        this.reviewService = reviewService;
        this.certificateService = certificateService;
        this.emailService = emailService;
    }

    @Transactional
    @Override
    public Tutor publish(final long userId, final TutorPublicationDTO publication) {
        // tutor_profiles.tutor_id is the user's own id (1:1, no surrogate),
        // so a second publish would otherwise reach the DAO and blow up on
        // the primary key: catch it here as the domain rule it actually is.
        // A paused profile still holds that key, so it counts as well.
        if (tutorDao.findById(userId).isPresent()) {
            throw new AlreadyTutorException(userId);
        }
        requireNoRepeatedLanguage(publication.getLanguages());
        requireAtMostMaxCategories(publication.getCategories());
        requireCertificatesOfOfferedLanguages(publication);
        requireValidAdvanceDays(publication.getMinAdvanceDays(), publication.getMaxAdvanceDays());

        // assignRole doubles as the existence check: it throws UserNotFoundException
        // for an unknown id, so no separate lookup is needed.
        User user = userService.assignRole(userId, Role.TUTOR);

        // One photo per user: a photo uploaded while publishing becomes the
        // account's photo, which is the one the tutor page shows. Without an
        // upload the profile simply shows whatever photo the account has.
        if (publication.hasProfilePhoto()) {
            user = userService.updateProfilePhoto(userId, publication.getProfilePhoto());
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
                publication.getMinAdvanceDays(),
                publication.getMaxAdvanceDays());

        tutorDao.createLanguages(tutor.getId(), publication.getLanguages(),
                publication.getHourlyRate(), TutorLanguage.DEFAULT_CURRENCY);
        attachCertificates(tutor, publication.getCertificates());

        tutorDao.createCategories(tutor.getId(), publication.getCategories());

        final List<WeeklyTimeRange> availability = publication.getAvailability();

        tutorDao.createAvailability(tutor.getId(), availability);

        LOGGER.info("Tutor profile published: tutorId={}, languages={}, certificates={}, ranges={}",
                tutor.getId(), publication.getLanguages().size(), publication.getCertificates().size(),
                availability.size());

        return tutor;
    }

    /**
     * A language repeated in the list would violate the
     * {@code UNIQUE (tutor_id, language_code)} constraint as a raw database
     * error (the same rule {@code UserServiceImpl} enforces for a student's
     * learning languages).
     */
    private static void requireNoRepeatedLanguage(final List<LanguageOffer> languages) {
        final Set<Language> seen = new HashSet<>();
        for (final LanguageOffer offer : languages) {
            if (!seen.add(offer.getLanguage())) {
                throw new DuplicateTutorLanguageException(offer.getLanguage());
            }
        }
    }

    /**
     * The form already caps the categories, but the rule is the domain's, not
     * the web layer's: any caller of the service gets the same answer instead
     * of a profile with more categories than allowed.
     */
    private static void requireAtMostMaxCategories(final Set<TutorCategory> categories) {
        if (categories.size() > TutorCategory.MAX_PER_TUTOR) {
            throw new TooManyCategoriesException(categories.size(), TutorCategory.MAX_PER_TUTOR);
        }
    }

    /** A certificate always backs one of the languages the same publication offers. */
    private static void requireCertificatesOfOfferedLanguages(final TutorPublicationDTO publication) {
        final Set<Language> offered = languagesOf(publication.getLanguages());
        for (final Language language : publication.getCertificates().keySet()) {
            if (!offered.contains(language)) {
                throw new CertificateLanguageNotOfferedException(language);
            }
        }
    }

    private static void requireValidAdvanceDays(final int minAdvanceDays, final int maxAdvanceDays) {
        if (minAdvanceDays < Tutor.MIN_ADVANCE_DAYS_LOWER_LIMIT
                || minAdvanceDays > Tutor.MIN_ADVANCE_DAYS_UPPER_LIMIT
                || maxAdvanceDays < Tutor.MAX_ADVANCE_DAYS_LOWER_LIMIT
                || maxAdvanceDays > Tutor.MAX_ADVANCE_DAYS_UPPER_LIMIT
                || minAdvanceDays > maxAdvanceDays) {
            throw new InvalidAdvanceDaysException(minAdvanceDays, maxAdvanceDays);
        }
    }

    private static Set<Language> languagesOf(final List<LanguageOffer> offers) {
        final Set<Language> languages = EnumSet.noneOf(Language.class);
        offers.forEach(offer -> languages.add(offer.getLanguage()));
        return languages;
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
    public PageDTO<Tutor> search(final TutorSearchCriteriaDTO criteria) {
        final TutorSearchCriteriaDTO forYou = withForYouLanguages(criteria);
        // Typing a language's name (e.g. "aleman") also finds the tutors teaching it.
        final TutorSearchCriteriaDTO resolved = languageNameMatcher.match(forYou.getQuery())
                .map(forYou::withQueryLanguage)
                .orElse(forYou);

        final PageDTO<Tutor> page = tutorDao.search(resolved);

        return new PageDTO<>(withRatings(page.getItems()), page.getPage(), page.getPageSize(), page.getTotalItems());
    }

    /**
     * "Tutors for you": the languages the student is learning replace the
     * language/level filters they picked by hand. A student with none loaded
     * gets the search as filtered, so the shortcut never empties the listing.
     */
    private TutorSearchCriteriaDTO withForYouLanguages(final TutorSearchCriteriaDTO criteria) {
        if (criteria.getForYouUserId() == null) {
            return criteria;
        }
        final List<StudentLanguage> languages = userService.getLanguages(criteria.getForYouUserId());
        if (languages.isEmpty()) {
            return criteria;
        }
        return criteria.toBuilder()
                .language(null)
                .minLevel(null)
                .studentLanguages(languages)
                .build();
    }

    /** One grouped query for the whole page, never one lookup per tutor. */
    private List<Tutor> withRatings(final List<Tutor> tutors) {
        if (tutors.isEmpty()) {
            return tutors;
        }
        final List<Long> ids = tutors.stream().map(Tutor::getId).collect(Collectors.toList());
        final Map<Long, RatingSummaryDTO> summaries = reviewService.getSummaries(ids);
        return tutors.stream()
                .map(tutor -> withRating(tutor, summaries))
                .collect(Collectors.toList());
    }

    private static Tutor withRating(final Tutor tutor, final Map<Long, RatingSummaryDTO> summaries) {
        return tutor.toBuilder()
                .rating(summaries.getOrDefault(tutor.getId(), RatingSummaryDTO.EMPTY))
                .build();
    }

    @Transactional(readOnly = true)
    @Override
    public Tutor getPublishedById(final long tutorId) {
        final Tutor tutor = tutorDao.findPublishedById(tutorId)
                .orElseThrow(() -> new TutorNotFoundException(tutorId));
        return withRating(tutor);
    }

    @Transactional(readOnly = true)
    @Override
    public Tutor getById(final long tutorId) {
        return withRating(requireProfile(tutorId));
    }

    @Transactional(readOnly = true)
    @Override
    public Tutor getVisibleById(final long tutorId, final User viewer) {
        return withRating(requireVisible(tutorId, viewer));
    }

    /** A paused profile is hidden from everyone but its own tutor and the admins. */
    private Tutor requireVisible(final long tutorId, final User viewer) {
        return tutorDao.findById(tutorId)
                .filter(tutor -> tutor.isPublished() || mayViewPaused(viewer, tutorId))
                .orElseThrow(() -> new TutorNotFoundException(tutorId));
    }

    private static boolean mayViewPaused(final User viewer, final long tutorId) {
        return viewer != null
                && (viewer.getUserId() == tutorId || viewer.isEnabled() && viewer.getRoles().contains(Role.ADMIN));
    }

    private Tutor requireProfile(final long tutorId) {
        return tutorDao.findById(tutorId).orElseThrow(() -> new TutorNotFoundException(tutorId));
    }

    private Tutor withRating(final Tutor tutor) {
        return tutor.toBuilder()
                .rating(reviewService.getSummary(tutor.getId()))
                .build();
    }

    @Transactional
    @Override
    public void pausePublication(final long tutorId) {
        tutorDao.updatePublished(requireProfile(tutorId), false);
        LOGGER.info("Tutor publication paused: tutorId={}", tutorId);
    }

    @Transactional
    @Override
    public void resumePublication(final long tutorId) {
        tutorDao.updatePublished(requireProfile(tutorId), true);
        LOGGER.info("Tutor publication resumed: tutorId={}", tutorId);
    }

    @Transactional
    @Override
    public Tutor updateProfile(final long tutorId, final TutorPublicationDTO publication) {
        final Tutor current = requireProfile(tutorId);
        requireNoRepeatedLanguage(publication.getLanguages());
        requireAtMostMaxCategories(publication.getCategories());
        requireCertificatesOfOfferedLanguages(publication);
        requireValidAdvanceDays(publication.getMinAdvanceDays(), publication.getMaxAdvanceDays());

        final Neighborhood neighborhood = resolveNeighborhood(publication.getEffectiveNeighborhoodId());

        // Same photo as the account (see publish): a blank file input keeps it.
        final User account = publication.hasProfilePhoto()
                ? userService.updateProfilePhoto(tutorId, publication.getProfilePhoto())
                : userService.findById(tutorId).orElseThrow(() -> new UserNotFoundException(tutorId));

        tutorDao.updateProfile(tutorId, current.getHeadline(), publication.getPresentation(),
                publication.getModalities(), neighborhood,
                publication.getMinAdvanceDays(), publication.getMaxAdvanceDays());

        final int deletedCertificates = updateLanguagesAndCertificates(current, publication);

        tutorDao.updateCategories(tutorId, publication.getCategories());

        final List<WeeklyTimeRange> availability = publication.getAvailability();

        tutorDao.updateAvailability(tutorId, availability);

        LOGGER.info("Tutor profile updated: tutorId={}, languages={}, certificatesAttached={}, "
                + "certificatesDeleted={}, ranges={}", tutorId, publication.getLanguages().size(),
                publication.getCertificates().size(), deletedCertificates, availability.size());

        return requireProfile(tutorId)
                .toBuilder()
                .user(account)
                .build();
    }

    /**
     * The offered languages and their certificates. {@code current} is the
     * instance {@code updateLanguages} changes (same persistence context), so
     * after that call it already holds the languages just added, which can
     * receive a certificate too. Returns how many stored certificates were
     * deleted: those of the languages dropped, replaced or removed, in one
     * statement.
     */
    private int updateLanguagesAndCertificates(final Tutor current, final TutorPublicationDTO publication) {
        final List<Long> discarded = discardedCertificates(current, publication);

        tutorDao.updateLanguages(current.getId(), publication.getLanguages(), publication.getHourlyRate(),
                TutorLanguage.DEFAULT_CURRENCY);

        final Set<Language> removed = EnumSet.noneOf(Language.class);
        removed.addAll(publication.getRemovedCertificates());
        // A new file for the same language wins: it replaces the stored one instead.
        removed.removeAll(publication.getCertificates().keySet());
        detachCertificates(current, removed);
        attachCertificates(current, publication.getCertificates());

        certificateService.deleteAll(discarded);
        return discarded.size();
    }

    /** The stored certificates this publication leaves without a language: dropped, replaced or removed. */
    private static List<Long> discardedCertificates(final Tutor current, final TutorPublicationDTO publication) {
        final Set<Language> offered = languagesOf(publication.getLanguages());
        return current.getLanguages().stream()
                .filter(TutorLanguage::hasCertificate)
                .filter(language -> !offered.contains(language.getLanguage())
                        || publication.getCertificates().containsKey(language.getLanguage())
                        || publication.getRemovedCertificates().contains(language.getLanguage()))
                .map(TutorLanguage::getCertificateId)
                .collect(Collectors.toList());
    }

    /** Stores each new certificate and attaches it to its language, unverified. */
    private void attachCertificates(final Tutor tutor, final Map<Language, FileContentDTO> certificates) {
        certificates.forEach((language, content) -> {
            final TutorLanguage offered = tutor.findLanguage(language)
                    .orElseThrow(() -> new CertificateLanguageNotOfferedException(language));
            tutorDao.replaceCertificate(offered, certificateService.store(content));
        });
    }

    /**
     * A language no longer offered is skipped: it is gone already, and its
     * certificate with it. One without a certificate is skipped too: the end
     * state is the one asked for.
     */
    private void detachCertificates(final Tutor tutor, final Set<Language> languages) {
        for (final Language language : languages) {
            tutor.findLanguage(language)
                    .filter(TutorLanguage::hasCertificate)
                    .ifPresent(tutorDao::removeCertificate);
        }
    }

    @Transactional(readOnly = true)
    @Override
    public Certificate getCertificate(final long tutorId, final Language language, final User viewer) {
        final Tutor tutor = requireVisible(tutorId, viewer);
        final TutorLanguage certified = tutor.findLanguage(language)
                .filter(TutorLanguage::hasCertificate)
                .orElseThrow(() -> new CertificateNotFoundException(tutorId, language));
        return certificateService.findById(certified.getCertificateId())
                .orElseThrow(() -> new CertificateNotFoundException(tutorId, language));
    }

    @Transactional(readOnly = true)
    @Override
    public List<TutorMatchDTO> recommend(final TutorRecommendationCriteriaDTO criteria) {
        final List<TutorMatchDTO> matches = tutorDao.recommend(criteria);
        if (matches.isEmpty()) {
            return matches;
        }
        final Map<Long, RatingSummaryDTO> summaries = reviewService.getSummaries(matches.stream()
                .map(match -> match.getTutor().getId())
                .collect(Collectors.toList()));
        return matches.stream()
                .map(match -> new TutorMatchDTO(withRating(match.getTutor(), summaries), match.getAffinityPercent()))
                .collect(Collectors.toList());
    }

    @Transactional
    @Override
    public void addFavorite(final User student, final long tutorId) {

        final Tutor tutor = tutorDao.findById(tutorId)
            .orElseThrow(() -> new TutorNotFoundException(tutorId));

        if (tutor.getId() == student.getUserId()) {
            throw new SelfFavoriteException(tutor.getId());
        }
        try {
            tutorDao.addFavorite(student, tutor);
        } catch (final DuplicateKeyException e) {
            throw new FavoriteAlreadyExistsException(tutor.getId(), student.getUserId());
        }
        LOGGER.info("Tutor favorited: studentId={}, tutorId={}", student.getUserId(), tutor.getId());
    }

    @Transactional
    @Override
    public void removeFavorite(final User student, final long tutorId) {

        final Tutor tutor = tutorDao.findById(tutorId)
            .orElseThrow(() -> new TutorNotFoundException(tutorId));

        tutorDao.removeFavorite(student, tutor);
        LOGGER.info("Tutor unfavorited: studentId={}, tutorId={}", student.getUserId(), tutor.getId());
    }
    
    @Transactional
    @Override
    public void delete(long tutorId) {
        if (!tutorDao.delete(tutorId)) {
            throw new TutorNotFoundException(tutorId); 
        }

        // Remove the TUTOR role from the user
        roleService.remove(tutorId, Role.TUTOR);
    }

    @Transactional(readOnly = true)
    @Override
    public boolean isFavorite(final User student, final Tutor tutor) {
        return tutorDao.isFavorite(student, tutor);
    }

    @Transactional(readOnly = true)
    @Override
    public TutorLanguage getLanguageById(final long tutorLanguageId) {
        return tutorDao.findLanguageById(tutorLanguageId)
                .orElseThrow(() -> new TutorLanguageNotFoundException(tutorLanguageId));
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<PendingCertificateDTO> findPendingCertificates(final int page, final int pageSize) {
        return tutorDao.findPendingCertificates(page, pageSize);
    }

    @Transactional(readOnly = true)
    @Override
    public int countPendingCertificates() {
        return tutorDao.countPendingCertificates();
    }

    @Transactional
    @Override
    public void verifyCertificate(final TutorLanguage language, final long reviewedCertificateId) {
        final TutorLanguage current = lockReviewedCertificate(language, reviewedCertificateId);
        tutorDao.verifyCertificate(current);
        LOGGER.info("Certificate verified: tutorLanguageId={}, certificateId={}", current.getId(),
                reviewedCertificateId);
    }

    @Transactional
    @Override
    public void rejectCertificate(final TutorLanguage language, final long reviewedCertificateId) {
        final TutorLanguage current = lockReviewedCertificate(language, reviewedCertificateId);
        final Tutor tutor = requireProfile(current.getTutorId());
        tutorDao.removeCertificate(current);
        certificateService.deleteAll(List.of(reviewedCertificateId));
        emailService.sendCertificateRejectedEmail(tutor.getUser(), current.getLanguage());
        LOGGER.info("Certificate rejected: tutorLanguageId={}, certificateId={}", current.getId(),
                reviewedCertificateId);
    }

    /**
     * Rereads the language with a row lock and checks that the certificate on
     * file is still the one the admin looked at: the tutor may have replaced
     * or removed it since.
     */
    private TutorLanguage lockReviewedCertificate(final TutorLanguage language, final long reviewedCertificateId) {
        final TutorLanguage current = tutorDao.findLanguageByIdForUpdate(language.getId())
                .orElseThrow(() -> new TutorLanguageNotFoundException(language.getId()));
        if (!current.hasCertificate()) {
            throw new CertificateNotFoundException(current.getTutorId(), current.getLanguage());
        }
        if (current.getCertificateId() != reviewedCertificateId) {
            throw new CertificateChangedException(current.getId());
        }
        return current;
    }
}
