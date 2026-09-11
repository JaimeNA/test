package ar.edu.itba.paw.services;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.UserDao;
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

    @Autowired
    public UserServiceImpl(
        final UserDao userDao,
        final PasswordEncoder passwordEncoder,
        final EmailService emailService,
        final RoleService roleService) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.roleService = roleService;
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
        userDao.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        userDao.update(userId, name, description, locale, timezone);
        LOGGER.info("Perfil actualizado: userId={}", userId);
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

