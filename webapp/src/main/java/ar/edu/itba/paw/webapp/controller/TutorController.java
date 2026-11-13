package ar.edu.itba.paw.webapp.controller;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.NeighborhoodService;
import ar.edu.itba.paw.services.ReviewService;
import ar.edu.itba.paw.services.ReviewReportService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.webapp.form.AssistantForm;
import ar.edu.itba.paw.webapp.form.PageForm;
import ar.edu.itba.paw.webapp.form.ReservationForm;
import ar.edu.itba.paw.webapp.form.ReviewForm;
import ar.edu.itba.paw.webapp.form.TutorProfileForm;
import ar.edu.itba.paw.webapp.form.TutorSearchForm;

@Controller
public class TutorController {

    private static final String NEW_VIEW = "tutor-new";
    private static final String EDIT_VIEW = "tutor-edit";
    private static final String PROFILE_FORM_ATTRIBUTE = "tutorProfileForm";
    private static final String ASSISTANT_VIEW = "assistant";
    private static final String ASSISTANT_FORM_ATTRIBUTE = "assistantForm";

    private final TutorService tutorService;
    private final UserService userService;
    private final TutorDetailView tutorDetailView;
    private final NeighborhoodService neighborhoodService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;
    private final ReviewService reviewService;
    private final ReviewReportService reviewReportService;

    @Autowired
    public TutorController(final TutorService tutorService, final TutorDetailView tutorDetailView,
            final NeighborhoodService neighborhoodService,
            final UserService userService,
            final SessionPrincipalRefresher sessionPrincipalRefresher,
            final ReviewService reviewService,
            final ReviewReportService reviewReportService) {
        this.tutorService = tutorService;
        this.userService = userService;
        this.tutorDetailView = tutorDetailView;
        this.neighborhoodService = neighborhoodService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
        this.reviewService = reviewService;
        this.reviewReportService = reviewReportService;
    }

    // Added per view branch, not as class-level @ModelAttribute: those run on
    // every request here, including the redirects, where RedirectView would
    // append them as ?allLanguages=EN&... query params (see ProfileController).
    private ModelAndView withCatalogs(final ModelAndView mav) {
        return mav.addObject("allLanguages", Language.values())
                .addObject("allLevels", ProficiencyLevel.values())
                .addObject("allCategories", TutorCategory.values())
                .addObject("maxCategories", TutorCategory.MAX_PER_TUTOR)
                .addObject("allNeighborhoods", neighborhoodService.listAll());
    }

    /** A filter that fails to convert or validate is a 400, the same as in {@link #recommend}. */
    @RequestMapping("/")
    public ModelAndView tutorList(
            @Valid @ModelAttribute("searchForm") final TutorSearchForm searchForm,
            @ModelAttribute("currentUser") final User currentUser) {

        final Long userId = currentUser == null ? null : currentUser.getUserId();
        final PageDTO<Tutor> tutors = tutorService.search(searchForm.toCriteria(userId));

        // Only to decide whether the "tutors for you" button is shown: what that
        // button means is the service's business, resolved from the user id.
        final List<StudentLanguage> userLanguages = currentUser == null
                ? Collections.emptyList()
                : userService.getLanguages(currentUser.getUserId());

        final ModelAndView mav = withCatalogs(new ModelAndView("tutores"))
                .addObject("allModalities", Modality.values())
                .addObject("allBands", TimeBand.values())
                .addObject("allSortFields", TutorSortField.values())
                .addObject("userLanguages", userLanguages)
                .addObject("tutors", tutors);

        // If password was never changed, tell the user
        mav.addObject("changePsswdModal", userService.isPasswordEmpty(currentUser));

        return mav;
    }

    /** The search assistant, before it has any answers. */
    @RequestMapping(value = "/assistant", method = RequestMethod.GET)
    public ModelAndView assistant(@ModelAttribute(ASSISTANT_FORM_ATTRIBUTE) final AssistantForm form) {
        return new ModelAndView(ASSISTANT_VIEW)
                .addObject("allLanguages", Language.values())
                .addObject("allCategories", TutorCategory.values())
                .addObject("allBands", TimeBand.values());
    }

    /**
     * The assistant's answers, submitted as the query string of its GET form.
     * The language is the one required answer, so its presence is what selects
     * this mapping; a value that fails to convert or validate is a 400.
     */
    @RequestMapping(value = "/assistant", method = RequestMethod.GET, params = "language")
    public ModelAndView recommend(@Valid @ModelAttribute(ASSISTANT_FORM_ATTRIBUTE) final AssistantForm form,
            @ModelAttribute("currentUser") final User currentUser) {
        final Long userId = currentUser == null ? null : currentUser.getUserId();
        return assistant(form).addObject("matches", tutorService.recommend(form.toCriteria(userId)));
    }

    /**
     * The tutor profile. The empty booking form travels with it so the page can
     * bind the enrollment fields; a submission that comes back rejected reaches
     * the same view with the student's own values in it. The grid is painted on
     * the viewer's clock: Spring hands the zone the locale resolver settled on.
     */
    @RequestMapping(value = "/tutors/{id:\\d+}", method = RequestMethod.GET)
    public ModelAndView detail(
            @PathVariable("id") final long id,
            @RequestParam(value = "week", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate week,
            @ModelAttribute(TutorDetailView.RESERVATION_FORM_ATTRIBUTE) final ReservationForm reservationForm,
            @Valid @ModelAttribute final PageForm reviewPageForm,
            @ModelAttribute("currentUser") final User currentUser,
            final ZoneId viewerZone) {
        return tutorDetailView.of(id, viewerZone, currentUser, reviewPageForm.getPage(), week);
    }

    /**
     * A student's review of this tutor. The author is always the
     * authenticated principal, never a form or path value: nothing here lets
     * one student post a review as another.
     */
    @RequestMapping(value = "/tutors/{id:\\d+}/review", method = RequestMethod.POST)
    public ModelAndView saveReview(
            @PathVariable("id") final long id,
            @Valid @ModelAttribute(TutorDetailView.REVIEW_FORM_ATTRIBUTE) final ReviewForm form,
            final BindingResult errors,
            @ModelAttribute(TutorDetailView.RESERVATION_FORM_ATTRIBUTE) final ReservationForm reservationForm,
            @ModelAttribute("currentUser") final User currentUser,
            final ZoneId viewerZone) {
        if (errors.hasErrors()) {
            return tutorDetailView.of(id, viewerZone, currentUser, 1, form);
        }

        reviewService.saveReview(currentUser.getUserId(), id, form.getRating(), form.getComment());

        return new ModelAndView("redirect:/tutors/" + id);
    }

    @RequestMapping(value = "/tutors/{id:\\d+}/reviews/{reviewId:\\d+}/delete", method = RequestMethod.POST)
    @PreAuthorize("hasPermission(#reviewId, 'review', 'admin')")
    public ModelAndView deleteReview(
            @PathVariable("id") final long id,
            @PathVariable("reviewId") final long reviewId) {
        reviewService.deleteReview(reviewService.getById(reviewId));
        return new ModelAndView("redirect:/tutors/" + id + "#reviews");
    }

    @RequestMapping(value = "/tutors/{id:\\d+}/reviews/{reviewId:\\d+}/report", method = RequestMethod.POST)
    public ModelAndView deleteReview(
            @PathVariable("id") final long id,
            @PathVariable("reviewId") final long reviewId,
            @ModelAttribute("currentUser") final User currentUser,
            final RedirectAttributes redirectAttributes) {

        reviewReportService.reportReview(reviewId, currentUser.getUserId());

        redirectAttributes.addFlashAttribute("reviewReported", true);
        return new ModelAndView("redirect:/tutors/" + id);
    }
    
    /**
     * Idempotent, so a stale tab or a double click cannot flip the state the
     * way a toggle would. The student is always the authenticated principal.
     */
    @RequestMapping(value = "/tutors/{id:\\d+}/favorite", method = RequestMethod.POST)
    public ModelAndView favorite(
            @PathVariable("id") final long id,
            @ModelAttribute("currentUser") final User currentUser) {
        tutorService.addFavorite(currentUser, tutorService.getPublishedById(id));
        return new ModelAndView("redirect:/tutors/" + id);
    }

    @RequestMapping(value = "/tutors/{id:\\d+}/unfavorite", method = RequestMethod.POST)
    public ModelAndView unfavorite(
            @PathVariable("id") final long id,
            @ModelAttribute("currentUser") final User currentUser) {
        tutorService.removeFavorite(currentUser, tutorService.getPublishedById(id));
        return new ModelAndView("redirect:/tutors/" + id);
    }

    @RequestMapping(value = "/new-tutor", method = RequestMethod.GET)
    public ModelAndView newTutor(@ModelAttribute(PROFILE_FORM_ATTRIBUTE) final TutorProfileForm form) {
        return withCatalogs(new ModelAndView(NEW_VIEW));
    }

    @RequestMapping(value = "/new-tutor", method = RequestMethod.POST)
    public ModelAndView publish(
            @Valid @ModelAttribute(PROFILE_FORM_ATTRIBUTE) final TutorProfileForm form,
            final BindingResult errors,
            final RedirectAttributes redirectAttributes,
            @ModelAttribute("currentUser") final User currentUser) {
        if (errors.hasErrors()) {
            return newTutor(form);
        }

        final Tutor tutor = tutorService.publish(currentUser.getUserId(), form.toPublication());

        // Without this the session keeps its pre-publish authorities until the
        // next login: hasRole('ROLE_TUTOR') in navbar.tag would still be false.
        sessionPrincipalRefresher.refresh(tutor.getUser());

        redirectAttributes.addFlashAttribute("tutorPublished", true);
        return new ModelAndView("redirect:/tutors/" + tutor.getId());
    }

    @RequestMapping(value = "/tutor/profile/edit", method = RequestMethod.GET)
    public ModelAndView editTutorProfile(@ModelAttribute("currentUser") final User currentUser) {
        final Tutor tutor = tutorService.getById(currentUser.getUserId());
        return editView(tutor)
                .addObject(PROFILE_FORM_ATTRIBUTE, TutorProfileForm.of(tutor));
    }

    @RequestMapping(value = "/tutor/profile/edit", method = RequestMethod.POST)
    public ModelAndView updateTutorProfile(
            @Valid @ModelAttribute(PROFILE_FORM_ATTRIBUTE) final TutorProfileForm form,
            final BindingResult errors,
            @ModelAttribute("currentUser") final User currentUser) {
        if (errors.hasErrors()) {
            // Same reason as editTutorProfile: the view reads tutor.profileImageId
            // for the existing photo, which the resubmitted form never carries.
            final Tutor current = tutorService.getById(currentUser.getUserId());
            return editView(current);
        }

        final Tutor tutor = tutorService.updateProfile(currentUser.getUserId(), form.toPublication());

        // The photo is the account's: without this, /profile (which reads
        // currentUser off the session principal) would keep showing the old
        // one until re-login.
        sessionPrincipalRefresher.refresh(tutor.getUser());

        return new ModelAndView("redirect:/tutors/" + currentUser.getUserId());
    }

    /**
     * Back to the tutor's own page, which is where the publication's state
     * shows: a paused one is still visible to them, with a notice.
     */
    @RequestMapping(value = "/tutor/profile/pause", method = RequestMethod.POST)
    public ModelAndView pausePublication(final RedirectAttributes redirectAttributes,
            @ModelAttribute("currentUser") final User currentUser) {
        tutorService.pausePublication(currentUser.getUserId());
        redirectAttributes.addFlashAttribute("publicationPaused", true);
        return new ModelAndView("redirect:/tutors/" + currentUser.getUserId());
    }

    @RequestMapping(value = "/tutor/profile/resume", method = RequestMethod.POST)
    public ModelAndView resumePublication(final RedirectAttributes redirectAttributes,
            @ModelAttribute("currentUser") final User currentUser) {
        tutorService.resumePublication(currentUser.getUserId());
        redirectAttributes.addFlashAttribute("publicationResumed", true);
        return new ModelAndView("redirect:/tutors/" + currentUser.getUserId());
    }

    @RequestMapping(value = "/tutors/{id:\\d+}/delete", method = RequestMethod.POST)
    @PreAuthorize("hasPermission(#id, 'tutorProfile', 'admin')")
    public ModelAndView deleteTutor(@PathVariable("id") final long id) {
        tutorService.delete(id);
        return new ModelAndView("redirect:/");
    }
    
    @RequestMapping(value = "/tutors/{id:\\d+}/verify/{tutorLanguageId:\\d+}", method = RequestMethod.POST)
    @PreAuthorize("hasPermission(#id, 'tutorProfile', 'admin')")
    public ModelAndView verifyCertificate(
        @PathVariable("id") final long id, 
        @PathVariable("tutorLanguageId") final long tutorLanguageId
    ) {

        tutorService.setCertificateVerified(id, tutorLanguageId, true);
        
        return new ModelAndView("redirect:/tutors/" + id);
    }

    @RequestMapping(value = "/tutors/{id:\\d+}/unverify/{tutorLanguageId:\\d+}", method = RequestMethod.POST)
    @PreAuthorize("hasPermission(#id, 'tutorProfile', 'admin')")
    public ModelAndView unverifyCertificate(
        @PathVariable("id") final long id, 
        @PathVariable("tutorLanguageId") final long tutorLanguageId
    ) {
        tutorService.setCertificateVerified(id, tutorLanguageId, false);
        
        return new ModelAndView("redirect:/tutors/" + id);
    }
    /**
     * tutor-edit.jsp needs the raw {@link Tutor} too (e.g. its existing photo
     * id: {@code profilePhoto} is an upload-only {@code MultipartFile} and
     * never carries it).
     */
    private ModelAndView editView(final Tutor tutor) {
        return withCatalogs(new ModelAndView(EDIT_VIEW))
                .addObject("tutor", tutor);
    }
}
