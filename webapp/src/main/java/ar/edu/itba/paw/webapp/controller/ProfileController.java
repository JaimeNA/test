package ar.edu.itba.paw.webapp.controller;

import java.time.ZoneId;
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

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.webapp.form.ChangePasswordForm;
import ar.edu.itba.paw.webapp.form.EditProfileForm;
import ar.edu.itba.paw.webapp.form.NotificationPreferencesForm;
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
    private static final String NOTIFICATIONS_FORM_ATTRIBUTE = "notificationPreferencesForm";
    private static final String NOTIFICATIONS_TAB = "notifications";

    private final UserService userService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;

    @Autowired
    public ProfileController(final UserService userService,
                              final SessionPrincipalRefresher sessionPrincipalRefresher) {
        this.userService = userService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
    }

    /**
     * {@code languages} starts empty here on purpose (see {@link EditProfileForm#of}):
     * this same object is what {@link #updateProfile} binds the POST onto, and
     * Spring's indexed-list binding only ever grows a list or overwrites an
     * existing index — it never truncates one. Pre-loading the student's
     * current languages here would leave a stale tail behind whenever they
     * remove one (or all) on the account tab: the submitted indices would
     * overwrite the first entries, but a longer pre-loaded list would keep
     * its extra old entries past that point, and removing every language
     * would bind no {@code languages[...]} param at all and change nothing.
     * The two branches that actually need to show the real, current
     * languages ({@link #profile} and a failed {@link #changePassword})
     * load them explicitly instead, onto this same instance.
     */
    @ModelAttribute(EDIT_FORM_ATTRIBUTE)
    public EditProfileForm editProfileForm(@ModelAttribute("currentUser") final User currentUser) {
        return EditProfileForm.of(currentUser);
    }

    // profile.jsp renders every tab on every request this controller handles,
    // so every model attribute must exist regardless of which endpoint ran —
    // not just the one whose form a request actually submitted.
    @ModelAttribute(PASSWORD_FORM_ATTRIBUTE)
    public ChangePasswordForm changePasswordForm() {
        return new ChangePasswordForm();
    }

    @ModelAttribute(NOTIFICATIONS_FORM_ATTRIBUTE)
    public NotificationPreferencesForm notificationPreferencesForm(
            @ModelAttribute("currentUser") final User currentUser) {
        return NotificationPreferencesForm.of(currentUser);
    }

    // Plain methods, not class-level @ModelAttribute: those run on every
    // request the controller handles, including updateProfile/changePassword
    // on their happy path, where Spring's RedirectView would otherwise expose
    // these arrays/primitive as ?allLanguages=EN&allLanguages=PT&... query
    // params on the redirect:/profile it returns. Added to the model only by
    // the three branches below that actually render VIEW.
    private static AppLocale[] allLocales() {
        return AppLocale.values();
    }

    private static Language[] allLanguages() {
        return Language.values();
    }

    private static ProficiencyLevel[] allLevels() {
        return ProficiencyLevel.values();
    }

    private static long maxPhotoBytes() {
        return ProfilePhotoValidator.MAX_BYTES;
    }

    private static List<ZoneId> allTimezones() {
        return TimeZones.regionsByOffset();
    }

    private ModelAndView viewWithCatalogs() {
        return new ModelAndView(VIEW)
                .addObject("allLocales", allLocales())
                .addObject("allLanguages", allLanguages())
                .addObject("allLevels", allLevels())
                .addObject("allTimezones", allTimezones())
                .addObject("maxPhotoBytes", maxPhotoBytes());
    }

    @RequestMapping(method = RequestMethod.GET)
    public ModelAndView profile(
            @ModelAttribute(EDIT_FORM_ATTRIBUTE) final EditProfileForm form,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        loadLanguages(form, currentUser.getUserId());
        return viewWithCatalogs();
    }

    @PostMapping
    public ModelAndView updateProfile(
            @Valid @ModelAttribute(EDIT_FORM_ATTRIBUTE) final EditProfileForm form,
            final BindingResult errors,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        if (errors.hasErrors()) {
            return viewWithCatalogs();
        }

        final List<StudentLanguage> languages = form.getLanguages().stream()
                .map(languageForm -> languageForm.toStudentLanguage(currentUser.getUserId()))
                .collect(Collectors.toList());

        final User updatedUser = userService.updateProfile(currentUser.getUserId(), form.getName(),
                form.getLocale(), form.getTimezone(), form.getProfilePhotoContent(),
                form.getNativeLanguage(), languages);

        // The session's Authentication still carries the pre-edit User until
        // re-login: without this, the next request's currentUser (resolved
        // from the session principal, not re-read from the DB) would show
        // the stale name/photo/native language even though the row already
        // changed, and the locale resolver would keep the old site language.
        sessionPrincipalRefresher.refresh(updatedUser);

        return new ModelAndView("redirect:/profile");
    }

    @PostMapping("/password")
    public ModelAndView changePassword(
            @Valid @ModelAttribute(PASSWORD_FORM_ATTRIBUTE) final ChangePasswordForm form,
            final BindingResult errors,
            @ModelAttribute(EDIT_FORM_ATTRIBUTE) final EditProfileForm editProfileForm,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        if (errors.hasErrors()) {
            // The account tab is still in the DOM (hidden) on this same
            // response: without this it would render with no languages,
            // since editProfileForm starts empty (see editProfileForm above).
            loadLanguages(editProfileForm, currentUser.getUserId());
            return viewWithCatalogs().addObject("activeTab", "password");
        }

        final User updatedUser = userService.changePassword(currentUser.getUserId(),
                form.getCurrentPassword(), form.getNewPassword());

        // Same staleness as updateProfile: the session principal keeps the
        // old hash, so isPasswordEmpty(currentUser) would keep showing the
        // "change your password" modal to a migrated user until re-login.
        sessionPrincipalRefresher.refresh(updatedUser);

        return new ModelAndView("redirect:/profile");
    }

    @RequestMapping(value = "/notifications", method = RequestMethod.GET)
    public ModelAndView notificationSettings(
            @ModelAttribute(EDIT_FORM_ATTRIBUTE) final EditProfileForm editProfileForm,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        // The account tab is in the same page (hidden): it needs its languages too.
        loadLanguages(editProfileForm, currentUser.getUserId());
        return viewWithCatalogs().addObject("activeTab", NOTIFICATIONS_TAB);
    }

    @PostMapping("/notifications")
    public ModelAndView updateNotificationPreferences(
            @Valid @ModelAttribute(NOTIFICATIONS_FORM_ATTRIBUTE) final NotificationPreferencesForm form,
            final BindingResult errors,
            @ModelAttribute(EDIT_FORM_ATTRIBUTE) final EditProfileForm editProfileForm,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        if (errors.hasErrors()) {
            loadLanguages(editProfileForm, currentUser.getUserId());
            return viewWithCatalogs().addObject("activeTab", NOTIFICATIONS_TAB);
        }

        final User updatedUser = userService.updateNotificationPreferences(currentUser.getUserId(),
                form.toPreferences());

        // Same staleness as updateProfile: the session principal still carries the old switches,
        // and the next GET prefills this form from it.
        sessionPrincipalRefresher.refresh(updatedUser);

        return new ModelAndView("redirect:/profile/notifications");
    }

    private void loadLanguages(final EditProfileForm form, final long userId) {
        form.setLanguages(userService.getLanguages(userId).stream()
                .map(ProfileController::toLanguageForm)
                .collect(Collectors.toList()));
    }

    private static StudentLanguageForm toLanguageForm(final StudentLanguage language) {
        final StudentLanguageForm form = new StudentLanguageForm();
        form.setLanguage(language.getLanguage());
        form.setLevel(language.getLevel());
        form.setGoal(language.getGoal());
        return form;
    }
}
