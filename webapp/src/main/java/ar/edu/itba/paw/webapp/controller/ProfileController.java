package ar.edu.itba.paw.webapp.controller;

import java.util.List;
import java.util.stream.Collectors;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.webapp.form.ChangePasswordForm;
import ar.edu.itba.paw.webapp.form.EditProfileForm;
import ar.edu.itba.paw.webapp.form.StudentLanguageForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;
import ar.edu.itba.paw.webapp.i18n.TimeZones;

/**
 * The authenticated user's account. It never takes an id from the URL: the
 * user being edited is always the principal, resolved by {@link CurrentUserAdvice}.
 */
@Controller
@RequestMapping("/profile")
public class ProfileController {

    private static final String VIEW = "profile";
    private static final String EDIT_FORM_ATTRIBUTE = "editProfileForm";
    private static final String PASSWORD_FORM_ATTRIBUTE = "changePasswordForm";

    private final UserService userService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;
    private final MyClassesView myClassesView;

    @Autowired
    public ProfileController(final UserService userService,
                              final SessionPrincipalRefresher sessionPrincipalRefresher,
                              final MyClassesView myClassesView) {
        this.userService = userService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
        this.myClassesView = myClassesView;
    }

    @ModelAttribute(EDIT_FORM_ATTRIBUTE)
    public EditProfileForm editProfileForm(@ModelAttribute("currentUser") final User currentUser) {
        final EditProfileForm form = EditProfileForm.of(currentUser);
        form.setLanguages(userService.getLanguages(currentUser.getUserId()).stream()
                .map(ProfileController::toLanguageForm)
                .collect(Collectors.toList()));
        return form;
    }

    // profile.jsp renders both tabs on every request this controller handles,
    // so both model attributes must exist regardless of which endpoint ran —
    // not just the one whose form a request actually submitted.
    @ModelAttribute(PASSWORD_FORM_ATTRIBUTE)
    public ChangePasswordForm changePasswordForm() {
        return new ChangePasswordForm();
    }

    // Plain methods, not class-level @ModelAttribute: those run on every
    // request the controller handles, including updateProfile/changePassword
    // on their happy path, where Spring's RedirectView would otherwise expose
    // these arrays/primitive as ?allLanguages=EN&allLanguages=PT&... query
    // params on the redirect:/profile it returns. Added to the model only by
    // the three branches below that actually render VIEW.
    private static Language[] allLanguages() {
        return Language.values();
    }

    private static ProficiencyLevel[] allLevels() {
        return ProficiencyLevel.values();
    }

    private static long maxPhotoBytes() {
        return ProfilePhotoValidator.MAX_BYTES;
    }

    private static List<String> allTimezones() {
        return TimeZones.regionIds();
    }

    private ModelAndView viewWithCatalogs(final User currentUser) {
        return new ModelAndView(VIEW)
                .addObject("allLanguages", allLanguages())
                .addObject("allLevels", allLevels())
                .addObject("allTimezones", allTimezones())
                .addObject("maxPhotoBytes", maxPhotoBytes())
                .addObject("myClasses", myClassesView.forStudent(currentUser.getUserId()));
    }

    @RequestMapping(method = RequestMethod.GET)
    public ModelAndView profile(@ModelAttribute("currentUser") final User currentUser) {
        return viewWithCatalogs(currentUser);
    }

    @PostMapping
    public ModelAndView updateProfile(
            @Valid @ModelAttribute(EDIT_FORM_ATTRIBUTE) final EditProfileForm form,
            final BindingResult errors,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        if (errors.hasErrors()) {
            return viewWithCatalogs(currentUser);
        }

        final List<StudentLanguage> languages = form.getLanguages().stream()
                .map(languageForm -> languageForm.toStudentLanguage(currentUser.getUserId()))
                .collect(Collectors.toList());

        userService.updateProfile(currentUser.getUserId(), form.getName(), form.getDescription(),
                form.getLocale(), form.getTimezone(), form.getProfilePhotoBytes(), form.getNativeLanguage(),
                languages);

        // The session's Authentication still carries the pre-edit User until
        // re-login: without this, the next request's currentUser (resolved
        // from the session principal, not re-read from the DB) would show
        // the stale name/photo/native language even though the row already
        // changed. Re-reading rather than rebuilding the User by hand: the
        // service alone knows whether it kept the old photo id or stored a
        // new one.
        final User updatedUser = userService.findById(currentUser.getUserId())
                .orElseThrow(() -> new UserNotFoundException(currentUser.getUserId()));
        sessionPrincipalRefresher.refresh(updatedUser);

        return new ModelAndView("redirect:/profile");
    }

    @PostMapping("/password")
    public ModelAndView changePassword(
            @Valid @ModelAttribute(PASSWORD_FORM_ATTRIBUTE) final ChangePasswordForm form,
            final BindingResult errors,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        if (errors.hasErrors()) {
            return viewWithCatalogs(currentUser).addObject("activeTab", "password");
        }

        userService.changePassword(currentUser.getUserId(), form.getCurrentPassword(), form.getNewPassword());

        return new ModelAndView("redirect:/profile");
    }

    private static StudentLanguageForm toLanguageForm(final StudentLanguage language) {
        final StudentLanguageForm form = new StudentLanguageForm();
        form.setLanguage(language.getLanguage());
        form.setLevel(language.getLevel());
        form.setGoal(language.getGoal());
        return form;
    }
}
