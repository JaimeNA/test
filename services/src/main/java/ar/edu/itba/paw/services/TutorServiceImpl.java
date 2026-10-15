package ar.edu.itba.paw.services;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.dto.PageDTO;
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
import ar.edu.itba.paw.model.exceptions.DuplicateTutorLanguageException;
import ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException;
import ar.edu.itba.paw.model.exceptions.TooManyCategoriesException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.persistence.TutorCategoryDao;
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
    private final TutorCategoryDao tutorCategoryDao;
    private final UserService userService;
    private final NeighborhoodService neighborhoodService;
    private final LanguageNameMatcher languageNameMatcher;
    private final ReviewService reviewService;

    @Autowired
    public TutorServiceImpl(final TutorDao tutorDao, final TutorCategoryDao tutorCategoryDao,
            final UserService userService,
            final NeighborhoodService neighborhoodService,
            final LanguageNameMatcher languageNameMatcher,
            final ReviewService reviewService) {
        this.tutorDao = tutorDao;
        this.tutorCategoryDao = tutorCategoryDao;
        this.userService = userService;
        this.neighborhoodService = neighborhoodService;
        this.languageNameMatcher = languageNameMatcher;
        this.reviewService = reviewService;
    }

    @Transactional
    @Override
    public Tutor publish(final long userId, final TutorPublicationDTO publication) {
        // tutor_profiles.tutor_id is the user's own id (1:1, no surrogate),
        // so a second publish would otherwise reach the DAO and blow up on
        // the primary key: catch it here as the domain rule it actually is.
        if (tutorDao.findPublishedById(userId).isPresent()) {
            throw new AlreadyTutorException(userId);
        }
        requireNoRepeatedLanguage(publication.getLanguages());
        requireAtMostMaxCategories(publication.getCategories());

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
                neighborhood);

        tutorDao.createLanguages(tutor.getId(), publication.getLanguages(),
                publication.getHourlyRate(), TutorLanguage.DEFAULT_CURRENCY);

        tutorCategoryDao.createCategories(tutor.getId(), publication.getCategories());

        final List<WeeklyTimeRange> availability = publication.getAvailability();

        tutorDao.createAvailability(tutor.getId(), availability);

        LOGGER.info("Tutor profile published: tutorId={}, languages={}, ranges={}",
                tutor.getId(), publication.getLanguages().size(), availability.size());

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

        final int totalItems = tutorDao.count(resolved);
        final List<Tutor> tutors = totalItems == 0 ? Collections.emptyList() : tutorDao.search(resolved);

        return new PageDTO<>(withRatings(tutors), resolved.getPage(), resolved.getPageSize(), totalItems);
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
        return tutor.toBuilder()
                .rating(reviewService.getSummary(tutorId))
                .build();
    }

    @Transactional
    @Override
    public Tutor updateProfile(final long tutorId, final TutorPublicationDTO publication) {
        final Tutor current = tutorDao.findPublishedById(tutorId)
                .orElseThrow(() -> new TutorNotFoundException(tutorId));
        requireNoRepeatedLanguage(publication.getLanguages());
        requireAtMostMaxCategories(publication.getCategories());

        final Neighborhood neighborhood = resolveNeighborhood(publication.getEffectiveNeighborhoodId());

        // Same photo as the account (see publish): a blank file input keeps it.
        final User account = publication.hasProfilePhoto()
                ? userService.updateProfilePhoto(tutorId, publication.getProfilePhoto())
                : userService.findById(tutorId).orElseThrow(() -> new UserNotFoundException(tutorId));

        tutorDao.updateProfile(tutorId, current.getHeadline(), publication.getPresentation(),
                publication.getModalities(), neighborhood);

        tutorDao.updateLanguages(tutorId, publication.getLanguages(), publication.getHourlyRate(),
                TutorLanguage.DEFAULT_CURRENCY);

        tutorCategoryDao.updateCategories(tutorId, publication.getCategories());

        final List<WeeklyTimeRange> availability = publication.getAvailability();

        tutorDao.updateAvailability(tutorId, availability);

        LOGGER.info("Tutor profile updated: tutorId={}, languages={}, ranges={}",
                tutorId, publication.getLanguages().size(), availability.size());

        return tutorDao.findPublishedById(tutorId)
                .orElseThrow(() -> new TutorNotFoundException(tutorId))
                .toBuilder()
                .user(account)
                .build();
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
}
