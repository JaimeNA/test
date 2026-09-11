package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;

public interface UserService {

    /**
     * Da de alta un usuario.
     *
     * @throws ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException
     *         si ya hay una cuenta con ese email.
     */
    User create(String email, String name, String password, String locale);

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    User getOrCreate(final String email, final String name, final String password, final String locale);

    /**
     * Updates just name/description/locale/timezone; the photo, native
     * language and learning languages stay exactly as they were. A thin
     * convenience over the full overload below for callers that only edit
     * those four fields.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if there is no user with that id.
     */
    void updateProfile(long userId, String name, String description, String locale, String timezone);

    /**
     * Updates the full editable profile in one transaction: the basic
     * fields, the photo (stored via {@code ImageService} when
     * {@code profilePhoto} is non-empty; the existing one is kept
     * otherwise — a blank file input never means "remove the photo"),
     * the native language, and the languages being learned (an atomic
     * replace via {@code StudentLanguageDao.replaceAll}).
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if there is no user with that id.
     * @throws ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException
     *         if the same language appears more than once in {@code languages}.
     */
    void updateProfile(long userId, String name, String description, String locale, String timezone,
                        byte[] profilePhoto, Language nativeLanguage, List<StudentLanguage> languages);

    /** The languages the given user is learning, in no particular order. */
    List<StudentLanguage> getLanguages(long userId);

    /**
     * Changes the password after checking the current one matches.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if there is no user with that id.
     * @throws ar.edu.itba.paw.model.exceptions.IncorrectPasswordException if currentPassword doesn't match.
     */
    void changePassword(long userId, String currentPassword, String newPassword);
}

