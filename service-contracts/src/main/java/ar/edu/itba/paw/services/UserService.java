package ar.edu.itba.paw.services;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;

public interface UserService {

    /**
     * Registers a user. The time zone is the one the visitor was browsing in
     * when they signed up, so the site keeps showing them the clock they
     * already saw; they can change it on their profile. {@code profilePhoto}
     * may be null (nothing uploaded); when present it is stored and becomes
     * the account's photo as part of the same registration.
     *
     * @throws ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException
     *         if there is already an account with that email.
     */
    User create(String email, String name, String password, AppLocale locale, ZoneId timezone, FileContentDTO profilePhoto);

    /**
     * The account with that email, roles included: every {@link User} this
     * service hands out is the whole aggregate, so a caller (the login, the
     * session principal) never has to fetch the roles separately.
     */
    Optional<User> findByEmail(String email);

    /** The account with that id, roles included (see {@link #findByEmail}). */
    Optional<User> findById(long id);

    /**
     * Updates the full editable profile in one transaction: the basic
     * fields, the photo (stored via {@code ImageService} when
     * {@code profilePhoto} is non-null; the existing one is kept
     * otherwise — a blank file input never means "remove the photo"),
     * the native language, and the languages being learned (an atomic
     * replace via {@code UserDao.replaceLanguages}). Returns the user
     * as it now reads.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if there is no user with that id.
     * @throws ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException
     *         if the same language appears more than once in {@code languages}.
     */
    User updateProfile(final long userId, final String name, final AppLocale locale,
                          final ZoneId timezone, final FileContentDTO profilePhoto, final Language nativeLanguage,
                          final List<StudentLanguage> languages);

    /**
     * Replaces the user's notification switches and returns the user as it is now, so the caller can
     * refresh the session.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if the user does not exist.
     */
    User updateNotificationPreferences(long userId, NotificationPreferences preferences);

    /**
     * Stores {@code profilePhoto} and makes it the user's one profile photo,
     * the same one their account page and their tutor page show. Returns the
     * user as they now read from the database.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if there is no user with that id.
     */
    User updateProfilePhoto(long userId, FileContentDTO profilePhoto);

    /** The languages the given user is learning, in no particular order. */
    List<StudentLanguage> getLanguages(long userId);

    /**
     * Changes the password after checking the current one matches. Returns
     * the user as it now reads, new password hash included.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if there is no user with that id.
     * @throws ar.edu.itba.paw.model.exceptions.IncorrectPasswordException if currentPassword doesn't match.
     */
    User changePassword(long userId, String currentPassword, String newPassword);

    User changePasswordBytToken(String token, String newPassword);

    boolean isPasswordEmpty(User usr);

    /**
     * Grants {@code role} to the user and returns the user as it now reads,
     * roles included. Idempotent.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if there is no user with that id.
     */
    User assignRole(long userId, Role role);
    
    /**
     * Makes the account with that email an administrator and returns it, roles
     * included. The
     * email is matched case-insensitively. Idempotent: an account that is
     * already an administrator is returned unchanged, with no notification.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if no account has that email.
     */
    User makeAdmin(String email);

    /** One page of the administrators, ordered by user id; the users carry no roles. */
    PageDTO<User> findAdmins(int page, int pageSize);

    /**
     * Enables the account and returns the user as it now reads, roles
     * included, so the caller can log it in without a second read.
     *
     * @throws ar.edu.itba.paw.model.exceptions.InvalidVerificationTokenException if the token is unknown or expired.
     */
    User verify(final String token);

    /**
     * Sends the user a new verification email. The state is read from the DB:
     * the caller's session may still say "not verified" after the account was verified.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if there is no user with that id.
     * @throws ar.edu.itba.paw.model.exceptions.UserAlreadyVerifiedException if the account is already verified.
     */
    void resendVerificationEmail(long userId);
}

