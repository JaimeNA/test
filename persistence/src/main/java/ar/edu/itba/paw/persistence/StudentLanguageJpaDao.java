package ar.edu.itba.paw.persistence;

import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.StudentLanguage;

/**
 * Sole owner of {@code student_languages}: it reads and writes it, nothing else touches it.
 */
@Repository
public class StudentLanguageJpaDao implements StudentLanguageDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<StudentLanguage> findByStudentId(final long studentId) {
        return em.createQuery("FROM StudentLanguage sl WHERE sl.studentId = :studentId", StudentLanguage.class)
                .setParameter("studentId", studentId)
                .getResultList();
    }

    @Override
    public void replaceAll(final long studentId, final List<StudentLanguage> languages) {
        em.createQuery("DELETE FROM StudentLanguage sl WHERE sl.studentId = :studentId")
                .setParameter("studentId", studentId)
                .executeUpdate();

        for (final StudentLanguage language : languages) {
            em.persist(language);
        }
        em.flush();
    }
}
