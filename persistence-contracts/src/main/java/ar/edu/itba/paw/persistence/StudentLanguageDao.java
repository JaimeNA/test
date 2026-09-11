package ar.edu.itba.paw.persistence;

import java.util.List;

import ar.edu.itba.paw.model.StudentLanguage;

/** Dueno unico de {@code student_languages}: lee y escribe, nadie mas la toca. */
public interface StudentLanguageDao {

    /** Los idiomas que el alumno esta aprendiendo, en cualquier orden. */
    List<StudentLanguage> findByStudentId(long studentId);

    /**
     * Reemplazo atomico: borra todos los idiomas actuales del alumno y
     * carga los dados, en una sola operacion (DELETE + INSERT batch). Mismo
     * patron que {@code TutorDao.updateLanguages} (H6.3): nunca UPDATE fila
     * por fila, porque la cantidad de idiomas puede cambiar de una edicion a
     * la siguiente.
     */
    void replaceAll(long studentId, List<StudentLanguage> languages);
}
