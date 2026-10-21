package ar.edu.itba.paw.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Composite primary key for {@link StudentLanguage}.
 */
public class StudentLanguageId implements Serializable {

    private static final long serialVersionUID = 1L;

    private long studentId;
    private String languageCode;

    public StudentLanguageId() {
        // For Hibernate.
    }

    public StudentLanguageId(final long studentId, final String languageCode) {
        this.studentId = studentId;
        this.languageCode = languageCode;
    }

    public long getStudentId() {
        return studentId;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof StudentLanguageId)) return false;
        final StudentLanguageId that = (StudentLanguageId) o;
        return studentId == that.studentId && Objects.equals(languageCode, that.languageCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(studentId, languageCode);
    }
}
