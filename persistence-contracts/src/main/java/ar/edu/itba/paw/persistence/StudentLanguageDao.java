package ar.edu.itba.paw.persistence;

import java.util.List;

import ar.edu.itba.paw.model.StudentLanguage;

/** Sole owner of {@code student_languages}: it reads and writes it, nothing else touches it. */
public interface StudentLanguageDao {

    /** The languages the student is learning, in any order. */
    List<StudentLanguage> findByStudentId(long studentId);

    /**
     * Atomic replacement: deletes all of the student's current languages and
     * inserts the given ones, in a single operation (DELETE + batch INSERT).
     * Same pattern as {@code TutorDao.updateLanguages} (H6.3): never an UPDATE
     * row by row, because the number of languages can change from one edit
     * to the next.
     */
    void replaceAll(long studentId, List<StudentLanguage> languages);
}
