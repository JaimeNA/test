package ar.edu.itba.paw.model;

import java.util.Objects;

/**
 * A language a student is learning: their level and, optionally, why they
 * want it. Not the language they already speak natively (that lives on
 * {@code User.nativeLanguage}, H7.5). No surrogate id: the row's identity is
 * the pair (student, language), same as its primary key in
 * {@code student_languages}.
 */
public class StudentLanguage {

    private final long studentId;
    private final Language language;
    private final ProficiencyLevel level;
    private final String goal;

    public StudentLanguage(final long studentId, final Language language, final ProficiencyLevel level,
                           final String goal) {
        this.studentId = studentId;
        this.language = language;
        this.level = level;
        this.goal = goal;
    }

    public long getStudentId() { return studentId; }
    public Language getLanguage() { return language; }
    public ProficiencyLevel getLevel() { return level; }
    public String getGoal() { return goal; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StudentLanguage)) return false;
        final StudentLanguage other = (StudentLanguage) o;
        return studentId == other.studentId && language == other.language;
    }

    @Override
    public int hashCode() {
        return Objects.hash(studentId, language);
    }

    @Override
    public String toString() {
        return "StudentLanguage{studentId=" + studentId + ", language=" + language + ", level=" + level + "}";
    }
}
