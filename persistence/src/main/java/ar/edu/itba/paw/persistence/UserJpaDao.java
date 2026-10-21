package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Language;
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
    public User create(final String email, final String name, final String password, final String locale,
                       final ZoneId timezone, final Long profileImageId) {
        final User user = new User(email, password, name, locale, timezone, profileImageId);
        em.persist(user);
        return user;
    }

    @Override
    public Optional<User> findByEmail(final String email) {
        return em.createQuery("FROM User u WHERE u.email = :email", User.class)
                .setParameter("email", email)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public Optional<User> findById(final long id) {
        return Optional.ofNullable(em.find(User.class, id));
    }

    @Override
    public void update(final long userId, final String name, final String locale, final ZoneId timezone,
                       final Long profileImageId, final String nativeLanguageCode) {
        final Language nativeLanguage = nativeLanguageCode == null ? null : Language.fromCode(nativeLanguageCode);
        findById(userId).ifPresent(user ->
                user.updateProfile(name, locale, timezone, profileImageId, nativeLanguage));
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
        return em.createQuery("FROM StudentLanguage sl WHERE sl.studentId = :studentId", StudentLanguage.class)
                .setParameter("studentId", userId)
                .getResultList();
    }

    @Override
    public void replaceLanguages(final long userId, final List<StudentLanguage> languages) {
        em.createQuery("DELETE FROM StudentLanguage sl WHERE sl.studentId = :studentId")
                .setParameter("studentId", userId)
                .executeUpdate();

        for (final StudentLanguage language : languages) {
            em.persist(language);
        }
        em.flush();
    }
}
