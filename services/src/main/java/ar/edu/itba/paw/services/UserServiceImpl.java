package ar.edu.itba.paw.services;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.StudentLanguageDao;
import ar.edu.itba.paw.persistence.UserDao;
import ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserDao userDao;

    private final PasswordEncoder passwordEncoder;

    private final EmailService emailService;

    private final RoleService roleService;

    private final ImageService imageService;

    private final StudentLanguageDao studentLanguageDao;

    @Autowired
    public UserServiceImpl(
        final UserDao userDao,
        final PasswordEncoder passwordEncoder,
        final EmailService emailService,
        final RoleService roleService,
        final ImageService imageService,
        final StudentLanguageDao studentLanguageDao) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.roleService = roleService;
        this.imageService = imageService;
        this.studentLanguageDao = studentLanguageDao;
    }

    @Transactional
    @Override
    public User create(final String email, final String name, String password, final String locale) {
        try {
            final User user = userDao.create(email, name, passwordEncoder.encode(password), locale);
            roleService.assign(user.getUserId(), Role.STUDENT);

            // Send welcome email
            emailService.sendWelcomeEmail(user);

            LOGGER.info("Usuario creado: id={}", user.getUserId());
            return user;
        } catch (final DuplicateKeyException e) {
            // El unique de email es la unica fuente de verdad: consultarlo antes
            // de insertar dejaria una ventana de carrera entre el chequeo y el insert.
            throw new EmailAlreadyRegisteredException(email);
        }
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<User> findByEmail(final String email) {
        return userDao.findByEmail(email);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<User> findById(final long id) {
        return userDao.findById(id);
    }

    @Transactional
    @Override
    public User getOrCreate(final String email, final String name, final String password, final String locale) {
        return findByEmail(email).orElseGet(() -> create(email, name, password, locale));
    }

    @Transactional
    @Override
    public void updateProfile(final long userId, final String name, final String description, final String locale,
                               final String timezone) {
        final User current = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        updateProfile(userId, name, description, locale, timezone, null, current.getNativeLanguage(),
                studentLanguageDao.findByStudentId(userId));
    }

    @Transactional
    @Override
    public void updateProfile(final long userId, final String name, final String description, final String locale,
                               final String timezone, final byte[] profilePhoto, final Language nativeLanguage,
                               final List<StudentLanguage> languages) {
        final User current = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        requireNoRepeatedLanguage(languages);

        // Not a ternary: Long ?: long (Image.getImageId() returns a primitive)
        // forces the compiler to unbox the Long branch unconditionally, and
        // that branch is null exactly when there is no existing photo yet.
        final Long profileImageId;
        if (profilePhoto == null || profilePhoto.length == 0) {
            profileImageId = current.getProfileImageId();
        } else {
            profileImageId = imageService.store(profilePhoto).getImageId();
        }

        userDao.update(userId, name, description, locale, timezone, profileImageId,
                nativeLanguage == null ? null : nativeLanguage.getCode());
        studentLanguageDao.replaceAll(userId, languages);

        LOGGER.info("Perfil actualizado: userId={}", userId);
    }

    @Transactional(readOnly = true)
    @Override
    public List<StudentLanguage> getLanguages(final long userId) {
        return studentLanguageDao.findByStudentId(userId);
    }

    /** Un idioma repetido en la lista violaria el PK (student_id, language_code) como error crudo de la base. */
    private static void requireNoRepeatedLanguage(final List<StudentLanguage> languages) {
        final Set<Language> seen = new HashSet<>();
        for (final StudentLanguage language : languages) {
            if (!seen.add(language.getLanguage())) {
                throw new DuplicateStudentLanguageException(language.getLanguage());
            }
        }
    }

    @Transactional
    @Override
    public void changePassword(final long userId, final String currentPassword, final String newPassword) {
        final User user = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IncorrectPasswordException(userId);
        }
        userDao.updatePassword(userId, passwordEncoder.encode(newPassword));
        LOGGER.info("Contraseña cambiada: userId={}", userId);
    }
}

