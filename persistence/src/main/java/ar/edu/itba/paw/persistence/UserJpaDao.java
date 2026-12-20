package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;

/**
 * The updates change the managed instance and Hibernate writes them at flush:
 * a bulk UPDATE would leave an instance this transaction already loaded with
 * the old values, and the service reads the user back right after updating.
 * Like the UPDATE statements they replace, they do nothing for an unknown id.
 */
@Repository
public class UserJpaDao implements UserDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public User create(final String email, final String name, final String password, final AppLocale locale,
                       final ZoneId timezone, final Long profileImageId) {
        final User user = new User(email, password, name, locale, timezone, profileImageId);
        em.persist(user);
        return user;
    }

    @Override
    public Optional<User> findByEmail(final String email) {
        return em.createQuery(
                        "SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roleEntities WHERE u.email = :email",
                        User.class)
                .setParameter("email", email)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public Optional<User> findById(final long id) {
        return em.createQuery(
                        "SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roleEntities WHERE u.userId = :id",
                        User.class)
                .setParameter("id", id)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public List<User> findByIds(final Collection<Long> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        return em.createQuery(
                        "SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roleEntities WHERE u.userId IN :ids",
                        User.class)
                .setParameter("ids", userIds)
                .getResultList();
    }

    @Override
    public void update(final long userId, final String name, final AppLocale locale, final ZoneId timezone,
                       final Long profileImageId, final Language nativeLanguage) {
        findById(userId).ifPresent(user ->
                user.updateProfile(name, locale, timezone, profileImageId, nativeLanguage));
    }

    @Override
    public void updateNotificationPreferences(final User user, final NotificationPreferences preferences) {
        // The managed instance: Hibernate writes the change at flush. Within the service's transaction
        // it is the very same object the service loaded, so what the service returns is up to date.
        em.find(User.class, user.getUserId()).changeNotificationPreferences(preferences);
    }

    @Override
    public void updateProfileImage(final long userId, final long profileImageId) {
        findById(userId).ifPresent(user -> user.changeProfileImage(profileImageId));
    }

    @Override
    public void updatePassword(final long userId, final String passwordHash) {
        findById(userId).ifPresent(user -> user.changePassword(passwordHash));
    }

    @Override
    public void enable(final long userId) {
        findById(userId).ifPresent(User::enable);
    }

    @Override
    public List<StudentLanguage> findLanguages(final long userId) {
        return em.createQuery("FROM StudentLanguage sl WHERE sl.student.userId = :studentId", StudentLanguage.class)
                .setParameter("studentId", userId)
                .getResultList();
    }

    @Override
    public void replaceLanguages(final long userId, final List<StudentLanguage> languages) {
        findById(userId).ifPresent(user -> {
            user.clearLanguages();
            em.flush();
            user.addLanguages(languages);
            em.flush();
        });
    }
}
