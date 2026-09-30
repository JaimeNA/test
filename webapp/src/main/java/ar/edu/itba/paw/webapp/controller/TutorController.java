package ar.edu.itba.paw.webapp.controller;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.ZoneId;
import java.util.Collections;
import java.util.List;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorMatch;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.NeighborhoodService;
import ar.edu.itba.paw.services.ReviewService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.webapp.form.ReservationForm;
import ar.edu.itba.paw.webapp.form.ReviewForm;
import ar.edu.itba.paw.webapp.form.TutorProfileForm;
import ar.edu.itba.paw.webapp.form.TutorSearchForm;

@Controller
public class TutorController {

    private static final String NEW_VIEW = "tutor-new";
    private static final String EDIT_VIEW = "tutor-edit";
    private static final String PROFILE_FORM_ATTRIBUTE = "tutorProfileForm";

    private final TutorService tutorService;
    private final UserService userService;
    private final TutorDetailView tutorDetailView;
    private final NeighborhoodService neighborhoodService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;
    private final ReviewService reviewService;

    @Autowired
    public TutorController(final TutorService tutorService, final TutorDetailView tutorDetailView,
            final NeighborhoodService neighborhoodService,
            final UserService userService,
            final SessionPrincipalRefresher sessionPrincipalRefresher,
            final ReviewService reviewService) {
        this.tutorService = tutorService;
        this.userService = userService;
        this.tutorDetailView = tutorDetailView;
        this.neighborhoodService = neighborhoodService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
        this.reviewService = reviewService;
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

    @RequestMapping("/")
    public ModelAndView tutorList(// VARIAS LLAMADAS A SERVICE PARA HACER UNA VISTA
            @ModelAttribute("searchForm") final TutorSearchForm searchForm,
            @ModelAttribute("currentUser") final User currentUser) {

        // Needed both to build "tutors for you" (toCriteria) and to decide
        // whether that button is shown at all (userLanguages below).
        final List<StudentLanguage> userLanguages = currentUser == null
                ? Collections.emptyList()
                : userService.getLanguages(currentUser.getUserId());
        final Page<Tutor> tutors = tutorService.search(searchForm.toCriteria(userLanguages));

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

    @RequestMapping(value = "/assistant", method = RequestMethod.GET)
    public ModelAndView assistant(
            @RequestParam(name = "selectedLanguage", required = false) final Language selectedLanguage,
            @RequestParam(name = "selectedLevel", required = false) final String selectedLevel,
            @RequestParam(name = "selectedModality", required = false) final String selectedModality,
            @RequestParam(name = "selectedBands", required = false) final String[] selectedBands,
            @RequestParam(name = "selectedPrice", required = false) final String selectedPrice) {

        final ModelAndView mav = withCatalogs(new ModelAndView("assistant"));

        // No language param means the wizard is loading fresh — no results to compute.
        if (selectedLanguage == null) {
            return mav;
        }

        // Map the wizard's level string (beginner/intermediate/advanced) to a CEFR level.
        final ProficiencyLevel level = mapWizardLevel(selectedLevel);

        // Resolve modality.
        final java.util.Set<Modality> modalities = resolveModalities(selectedModality);

        // Resolve time bands and weekend flag.
        final java.util.Set<TimeBand> timeBands = java.util.EnumSet.noneOf(TimeBand.class);
        boolean weekend = false;
        if (selectedBands != null) {
            for (final String band : selectedBands) {
                if ("WEEKEND".equalsIgnoreCase(band)) {
                    weekend = true;
                } else {
                    try {
                        timeBands.add(TimeBand.valueOf(band.toUpperCase()));
                    } catch (IllegalArgumentException ignored) {
                        // ignore unmapped band string
                    }
                }
            }
        }

        // Resolve max price.
        final java.math.BigDecimal maxPrice = "any".equals(selectedPrice) || selectedPrice == null
                ? null
                : new java.math.BigDecimal(selectedPrice);

        final java.util.List<ar.edu.itba.paw.model.TutorMatch> matches = tutorService.recommend(
                selectedLanguage, level, modalities, timeBands, weekend, maxPrice, 3);

        return mav.addObject("recommendedTutors", matches)
                  .addObject("hasResults", true);
    }

    /** Maps the wizard's user-friendly level names to CEFR codes. */
    private static ProficiencyLevel mapWizardLevel(final String wizardLevel) {
        if (wizardLevel == null) {
            return null;
        }
        switch (wizardLevel) {
            case "beginner":     return ProficiencyLevel.A1;
            case "intermediate": return ProficiencyLevel.B1;
            case "advanced":     return ProficiencyLevel.C1;
            default:             return null;
        }
    }

    private static java.util.Set<Modality> resolveModalities(final String selectedModality) {
        if (selectedModality == null || "BOTH".equals(selectedModality)) {
            return java.util.Collections.emptySet();
        }
        try {
            return java.util.EnumSet.of(Modality.valueOf(selectedModality));
        } catch (IllegalArgumentException e) {
            return java.util.Collections.emptySet();
        }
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
            @ModelAttribute(TutorDetailView.RESERVATION_FORM_ATTRIBUTE) final ReservationForm reservationForm,
            @RequestParam(name = "reviewPage", defaultValue = "1") final int reviewPage,
            @ModelAttribute("currentUser") final User currentUser,
            final ZoneId viewerZone) {
        return tutorDetailView.of(id, viewerZone, currentUser, reviewPage);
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

    /**
     * Ownership is redundant here in practice (the id checked is always the
     * caller's own — there is no id in this URL to tamper with), but CLAUDE.md
     * wants every access rule centralized in config regardless, via the same
     * PawPermissionEvaluator mechanism reservations already use — not left to
     * "the controller always reads currentUser.getUserId()" as an implicit,
     * unenforced convention.
     */
    @RequestMapping(value = "/tutor/profile/edit", method = RequestMethod.GET)
    @PreAuthorize("hasPermission(authentication.principal.user.userId, 'tutorProfile', 'owner')")
    public ModelAndView editTutorProfile(@ModelAttribute("currentUser") final User currentUser) {
        final Tutor tutor = tutorService.getPublishedById(currentUser.getUserId());// VARIAS LLAMADAS A SERVICE PARA
                                                                                   // HACER UNA VISTA
        return editView(tutor)// editView llama a withCatalogs, que llama a neighborhoodService.listAll()
                .addObject(PROFILE_FORM_ATTRIBUTE, TutorProfileForm.of(tutor));
    }

    @RequestMapping(value = "/tutor/profile/edit", method = RequestMethod.POST)
    @PreAuthorize("hasPermission(authentication.principal.user.userId, 'tutorProfile', 'owner')")
    public ModelAndView updateTutorProfile(
            @Valid @ModelAttribute(PROFILE_FORM_ATTRIBUTE) final TutorProfileForm form,
            final BindingResult errors,
            @ModelAttribute("currentUser") final User currentUser) {
        if (errors.hasErrors()) {
            // Same reason as editTutorProfile: the view reads tutor.profileImageId
            // for the existing photo, which the resubmitted form never carries.
            final Tutor current = tutorService.getPublishedById(currentUser.getUserId());
            return editView(current);// VARIAS LLAMADAS A SERVICE PARA HACER UNA VISTA, lo mismo que arriba
        }

        final Tutor tutor = tutorService.updateProfile(currentUser.getUserId(), form.toPublication());

        // The photo is the account's: without this, /profile (which reads
        // currentUser off the session principal) would keep showing the old
        // one until re-login.
        sessionPrincipalRefresher.refresh(tutor.getUser());

        return new ModelAndView("redirect:/tutors/" + currentUser.getUserId());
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
