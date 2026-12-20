package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Image;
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
                       final ZoneId timezone, final Image profileImage) {
        final User user = new User(email, password, name, locale, timezone, profileImage);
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
    public void update(final User user, final String name, final AppLocale locale, final ZoneId timezone,
                       final Image profileImage, final Language nativeLanguage) {
        user.updateProfile(name, locale, timezone, profileImage, nativeLanguage);
    }

    @Override
    public void updateNotificationPreferences(final User user, final NotificationPreferences preferences) {
        user.changeNotificationPreferences(preferences);
    }

    @Override
    public void updateProfileImage(final User user, final Image profileImage) {
        user.changeProfileImage(profileImage);
    }

    @Override
    public void updatePassword(final User user, final String passwordHash) {
        user.changePassword(passwordHash);
    }

    @Override
    public void enable(final User user) {
        user.enable();
    }

    @Override
    public List<StudentLanguage> findLanguages(final long userId) {
        return em.createQuery("FROM StudentLanguage sl WHERE sl.student.userId = :studentId", StudentLanguage.class)
                .setParameter("studentId", userId)
                .getResultList();
    }

    @Override
    public void replaceLanguages(final User user, final List<StudentLanguage> languages) {
        user.clearLanguages();
        em.flush();
        user.addLanguages(languages);
        em.flush();
    }
}
