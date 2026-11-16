package ar.edu.itba.paw.services;

import java.time.ZoneId;
import java.util.HashSet;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.persistence.UserDao;
import ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.model.exceptions.UserAlreadyVerifiedException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.model.exceptions.InvalidVerificationTokenException;
import ar.edu.itba.paw.model.exceptions.InvalidPasswordTokenException;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserDao userDao;

    private final PasswordEncoder passwordEncoder;

    private final RoleService roleService;

    private final ImageService imageService;

    private final TokenService tokenService;

    private final EmailService emailService;

    private final NotificationService notificationService;

    @Autowired
    public UserServiceImpl(
        final UserDao userDao,
        final PasswordEncoder passwordEncoder,
        final RoleService roleService,
        final ImageService imageService,
        @Lazy final TokenService tokenService,
        final EmailService emailService,
        final NotificationService notificationService) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
        this.roleService = roleService;
        this.imageService = imageService;
        this.tokenService = tokenService;
        this.emailService = emailService;
        this.notificationService = notificationService;
    }

    /**
     * The row plus its roles: the aggregate the rest of the app (and the
     * session principal) needs. {@code user_roles} belongs to RoleDao, so
     * the roles are attached here rather than read by UserDao's own query.
     */
    private User withRoles(final User user) {
        return user.withRoles(roleService.findByUser(user.getUserId()));
    }

    /** The user as it now reads, roles included; an unknown id is the domain error. */
    private User reload(final long userId) {
        return userDao.findById(userId).map(this::withRoles).orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Transactional
    @Override
    public User create(final String email, final String name, final String password, final AppLocale locale,
                       final ZoneId timezone, final FileContentDTO profilePhoto) {
        // Stored first so the user row is born pointing at its photo: no
        // second UPDATE, and a duplicate email below rolls the orphan image
        // back with the rest of the transaction.
        final Long profileImageId = profilePhoto == null ? null : imageService.store(profilePhoto).getImageId();
        try {
            final User created = userDao.create(User.normalizeEmail(email), name, passwordEncoder.encode(password), locale, timezone,
                    profileImageId);
            roleService.assign(created.getUserId(), Role.STUDENT);
            // Roles attached before anyone sees the user: the registration
            // flow logs the returned User in, and its authorities come from it.
            final User user = withRoles(created);

            // Create token and send email for email verification
            tokenService.createTokenForUser(user, TokenType.VERIFICATION);

            LOGGER.info("User created: id={}", user.getUserId());
            return user;
        } catch (final DuplicateKeyException e) {
            // The unique index on email is the only source of truth: checking it
            // before inserting would leave a race window between the check and the insert.
            throw new EmailAlreadyRegisteredException(email);
        }
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<User> findByEmail(final String email) {
        // Also the login lookup (PawUserDetailsService): whatever case the
        // user types, it finds the row create() stored normalized.
        return userDao.findByEmail(User.normalizeEmail(email)).map(this::withRoles);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<User> findById(final long id) {
        return userDao.findById(id).map(this::withRoles);
    }

    @Transactional
    @Override
    public User updateProfile(final long userId, final String name, final AppLocale locale,
                          final ZoneId timezone, final FileContentDTO profilePhoto, final Language nativeLanguage,
                          final List<StudentLanguage> languages) {
        final User current = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        requireNoRepeatedLanguage(languages);

        final Long oldProfileImageId = current.getProfileImageId();
        final Long profileImageId;
        final boolean hasNewPhoto = profilePhoto != null;
        if (hasNewPhoto) {
            profileImageId = imageService.store(profilePhoto).getImageId();
        } else {
            profileImageId = oldProfileImageId;
        }
            
        userDao.update(userId, name, locale, timezone, profileImageId, nativeLanguage);
        userDao.replaceLanguages(userId, languages);

        if (hasNewPhoto && oldProfileImageId != null) {
            imageService.delete(oldProfileImageId);
        }

        LOGGER.info("Profile updated: userId={}", userId);
        return reload(userId);
    }

    @Transactional
    @Override
    public User updateNotificationPreferences(final long userId, final NotificationPreferences preferences) {
        final User user = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        userDao.updateNotificationPreferences(user, preferences);
        LOGGER.info("Notification preferences updated: userId={}", userId);
        return withRoles(user);
    }

    @Transactional
    @Override
    public User updateProfilePhoto(final long userId, final FileContentDTO profilePhoto) {
        final User current = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        final Long oldProfileImageId = current.getProfileImageId();

        final long newProfileImageId = imageService.store(profilePhoto).getImageId();
        userDao.updateProfileImage(userId, newProfileImageId);

        if (oldProfileImageId != null) {
            imageService.delete(oldProfileImageId);
        }

        final User updated = reload(userId);

        LOGGER.info("Profile photo updated: userId={}", userId);
        return updated;
    }

    @Transactional(readOnly = true)
    @Override
    public List<StudentLanguage> getLanguages(final long userId) {
        return userDao.findLanguages(userId);
    }

    /** A language repeated in the list would violate the (student_id, language_code) PK as a raw database error. */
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
    public User changePassword(final long userId, final String currentPassword, final String newPassword) {
        final User user = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IncorrectPasswordException(userId);
        }
        userDao.updatePassword(userId, passwordEncoder.encode(newPassword));
        LOGGER.info("Password changed: userId={}", userId);
        return reload(userId);
    }

    @Transactional
    @Override
    public User changePasswordBytToken(String token, String newPassword) {
        final Token passwordToken = tokenService.findByToken(token)
            .orElseThrow(() -> new InvalidPasswordTokenException(token));

        final long userId = passwordToken.getUserId();

        final User user = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));

        userDao.updatePassword(userId, passwordEncoder.encode(newPassword));
        LOGGER.info("Password changed: userId={}", userId);

        // Token is one time use only
        tokenService.delete(passwordToken.getTokenId());

        return user;
    }


	@Override
    public boolean isPasswordEmpty(User usr) {
        return usr != null && passwordEncoder.matches("", usr.getPassword());
    }

    @Transactional
    @Override
    public User assignRole(final long userId, final Role role) {
        // Existence first: for an unknown id the INSERT would fail on the
        // user_roles foreign key, a raw constraint error instead of the domain one.
        final User user = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        roleService.assign(userId, role);
        LOGGER.info("Role assigned: userId={}, role={}", userId, role);
        return withRoles(user);
    }

    @Transactional
    @Override
    public User makeAdmin(final String email) {
        final User user = userDao.findByEmail(User.normalizeEmail(email))
            .orElseThrow(() -> new UserNotFoundException(email));

        final Set<Role> roles = roleService.findByUser(user.getUserId());
        if (roles.contains(Role.ADMIN)) {
            return user.withRoles(roles);
        }

        roleService.assign(user.getUserId(), Role.ADMIN);
        emailService.sendAdminAssignedEmail(user);
        notificationService.notifyMadeAdmin(user);
        LOGGER.info("Admin granted: userId={}", user.getUserId());
        return withRoles(user);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<User> findAdmins(final int page, final int pageSize) {
        final PageDTO<Long> ids = roleService.findUserIdsByRole(Role.ADMIN, page, pageSize);
        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), ids.getPage(), ids.getPageSize(), ids.getTotalItems());
        }
        // The ids are already in SQL order; the bulk read has none, so the
        // page order is restored from them.
        final Map<Long, User> byId = userDao.findByIds(ids.getItems()).stream()
            .collect(Collectors.toMap(User::getUserId, Function.identity()));
        final List<User> users = ids.getItems().stream().map(byId::get).toList();
        return new PageDTO<>(users, ids.getPage(), ids.getPageSize(), ids.getTotalItems());
    }

    @Transactional
    @Override
    public User verify(final String token) {
        final Token verificationToken = tokenService.findByToken(token)
            .orElseThrow(() -> new InvalidVerificationTokenException(token));

        final long userId = verificationToken.getUserId();

        userDao.enable(userId);

        // Remove token once we are done
        tokenService.delete(verificationToken.getTokenId());

        LOGGER.info("Account verified: userId={}", userId);
        return reload(userId);
    }

    @Transactional
    @Override
    public void resendVerificationEmail(final long userId) {
        final User user = userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));

        if (user.isEnabled()) {
            throw new UserAlreadyVerifiedException(userId);
        }

        tokenService.createTokenForUser(user, TokenType.VERIFICATION);
        LOGGER.info("Verification email resent: userId={}", userId);
    }
}

