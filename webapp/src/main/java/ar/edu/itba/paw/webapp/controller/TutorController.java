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
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.ZoneId;
import java.util.List;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.services.NeighborhoodService;
import ar.edu.itba.paw.services.RoleService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.webapp.form.ReservationForm;
import ar.edu.itba.paw.webapp.form.TutorProfileForm;
import ar.edu.itba.paw.webapp.form.TutorSearchForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;

@Controller
public class TutorController {

    private static final String NEW_VIEW = "tutor-new";
    private static final String EDIT_VIEW = "tutor-edit";
    private static final String PROFILE_FORM_ATTRIBUTE = "tutorProfileForm";

    private final TutorService tutorService;
    private final UserService userService;
    private final TutorDetailView tutorDetailView;
    private final LanguageNameMatcher languageNameMatcher;
    private final NeighborhoodService neighborhoodService;
    private final RoleService roleService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;
    private final MyClassesView myClassesView;

    @Autowired
    public TutorController(final TutorService tutorService, final TutorDetailView tutorDetailView,
                           final LanguageNameMatcher languageNameMatcher,
                           final NeighborhoodService neighborhoodService,
                           final RoleService roleService,
                           final UserService userService,
                           final SessionPrincipalRefresher sessionPrincipalRefresher,
                           final MyClassesView myClassesView) {
        this.tutorService = tutorService;
        this.userService = userService;
        this.tutorDetailView = tutorDetailView;
        this.languageNameMatcher = languageNameMatcher;
        this.neighborhoodService = neighborhoodService;
        this.roleService = roleService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
        this.myClassesView = myClassesView;
    }

    @ModelAttribute("allLanguages")
    public Language[] allLanguages() {
        return Language.values();
    }

    @ModelAttribute("allLevels")
    public ProficiencyLevel[] allLevels() {
        return ProficiencyLevel.values();
    }

    @ModelAttribute("allModalities")
    public Modality[] allModalities() {
        return Modality.values();
    }

    @ModelAttribute("allBands")
    public TimeBand[] allBands() {
        return TimeBand.values();
    }

    @ModelAttribute("allSortFields")
    public TutorSortField[] allSortFields() {
        return TutorSortField.values();
    }

    @ModelAttribute("allNeighborhoods")
    public List<Neighborhood> allNeighborhoods() {
        return neighborhoodService.listAll();
    }

    // The photo limit is defined by the validator: both tutor-new.jsp and
    // tutor-edit.jsp show it and JS warns before uploading, avoiding the
    // magic number in three places. A class-level producer, not a per-branch
    // .addObject(...), so the error-return path of every endpoint here gets
    // it automatically too.
    @ModelAttribute("maxPhotoBytes")
    public long maxPhotoBytes() {
        return ProfilePhotoValidator.MAX_BYTES;
    }

    @RequestMapping("/")
    public ModelAndView tutorList(
        @ModelAttribute("searchForm") final TutorSearchForm searchForm,
        @ModelAttribute("currentUser") final User currentUser) {

        final Language queryLanguage = languageNameMatcher.match(searchForm.getQ()).orElse(null);
        final Page<Tutor> tutors = tutorService.search(searchForm.toCriteria(queryLanguage));

        ModelAndView mav = new ModelAndView("tutores");
        // If password was never changed, tell the user
		if (currentUser != null && userService.isPasswordEmpty(currentUser)) {
			mav.addObject("changePsswdModal", true);
		} else {
			mav.addObject("changePsswdModal", false);
		}

        mav.addObject("tutors", tutors);

        return mav;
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
            final ZoneId viewerZone
    ) {
        return tutorDetailView.of(id, viewerZone);
    }

    @RequestMapping(value = "/nuevo-tutor", method = RequestMethod.GET)
    public ModelAndView newTutor(@ModelAttribute(PROFILE_FORM_ATTRIBUTE) final TutorProfileForm form) {
        return new ModelAndView(NEW_VIEW);
    }

    @RequestMapping(value = "/nuevo-tutor", method = RequestMethod.POST)
    public ModelAndView publish(
            @Valid @ModelAttribute(PROFILE_FORM_ATTRIBUTE) final TutorProfileForm form,
            final BindingResult errors,
            final RedirectAttributes redirectAttributes,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        if (errors.hasErrors()) {
            return newTutor(form);
        }

        final Tutor tutor = tutorService.publish(currentUser.getUserId(), form.toPublication());

        // Without this the session keeps ROLE_STUDENT-only authorities until
        // the next login: hasRole('ROLE_TUTOR') in navbar.tag would still be
        // false, so the dropdown keeps offering "Publicar mi perfil de
        // tutor" to a user who just became one, and clicking it again would
        // crash on the tutor_profiles primary key (AlreadyTutorException
        // above exists as a backstop, not as the fix for that). The User is
        // re-read too: a photo uploaded here is the account's photo now.
        sessionPrincipalRefresher.refresh(reloadCurrentUser(currentUser),
                roleService.findByUser(currentUser.getUserId()));

        redirectAttributes.addFlashAttribute("publishedTutorId", tutor.getId());
        redirectAttributes.addFlashAttribute("publishedTutorName", currentUser.getName());
        return new ModelAndView("redirect:/");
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
        final Tutor tutor = tutorService.getPublishedById(currentUser.getUserId());
        return editView(tutor)
                .addObject(PROFILE_FORM_ATTRIBUTE, TutorProfileForm.of(tutor));
    }

    @RequestMapping(value = "/tutor/profile/edit", method = RequestMethod.POST)
    @PreAuthorize("hasPermission(authentication.principal.user.userId, 'tutorProfile', 'owner')")
    public ModelAndView updateTutorProfile(
            @Valid @ModelAttribute(PROFILE_FORM_ATTRIBUTE) final TutorProfileForm form,
            final BindingResult errors,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        if (errors.hasErrors()) {
            // Same reason as editTutorProfile: the view reads tutor.profileImageId
            // for the existing photo, which the resubmitted form never carries.
            final Tutor current = tutorService.getPublishedById(currentUser.getUserId());
            return editView(current);
        }

        tutorService.updateProfile(currentUser.getUserId(), form.toPublication());

        // The photo is the account's: without this, /profile (which reads
        // currentUser off the session principal) would keep showing the old
        // one until re-login.
        sessionPrincipalRefresher.refresh(reloadCurrentUser(currentUser));

        return new ModelAndView("redirect:/tutors/" + currentUser.getUserId());
    }

    /**
     * The current user as the database now has them. Re-read rather than
     * rebuilt by hand: only the service knows whether the request stored a new
     * photo id or kept the old one.
     */
    private User reloadCurrentUser(final User currentUser) {
        return userService.findById(currentUser.getUserId())
                .orElseThrow(() -> new UserNotFoundException(currentUser.getUserId()));
    }

    /**
     * tutor-edit.jsp needs the raw {@link Tutor} too (e.g. its existing photo
     * id: {@code profilePhoto} is an upload-only {@code MultipartFile} and
     * never carries it), plus the "my classes" tab (H7.8): same controller,
     * same view, one more tab — not a separate route.
     */
    private ModelAndView editView(final Tutor tutor) {
        return new ModelAndView(EDIT_VIEW)
                .addObject("tutor", tutor)
                .addObject("myClasses", myClassesView.forTutor(tutor.getId()));
    }
}
