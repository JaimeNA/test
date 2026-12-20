package ar.edu.itba.paw.model;

import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.IdClass;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

/**
 * A language a student is learning: their level and, optionally, why they
 * want it. Not the language they already speak natively (that lives on
 * {@code User.nativeLanguage}, H7.5). No surrogate id: the row's identity is
 * the pair (student, language), same as its primary key in
 * {@code student_languages}.
 */
@Entity
@Table(name = "student_languages")
@IdClass(StudentLanguageId.class)
public class StudentLanguage {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Id
    @Column(name = "language_code", length = 8)
    private String languageCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "level", length = 2, nullable = false)
    private ProficiencyLevel level;

    @Column(name = "goal", columnDefinition = "TEXT")
    private String goal;

    protected StudentLanguage() {
        // For Hibernate.
    }

    public StudentLanguage(final User student, final Language language, final ProficiencyLevel level,
                           final String goal) {
        this.student = student;
        this.languageCode = language == null ? null : language.getCode();
        this.level = level;
        this.goal = goal;
    }

    public StudentLanguage(final Language language, final ProficiencyLevel level, final String goal) {
        this(null, language, level, goal);
    }

    public User getStudent() {
        return student;
    }

    public long getStudentId() {
        return student == null ? 0L : student.getUserId();
    }

    public Language getLanguage() {
        return languageCode == null ? null : Language.fromCode(languageCode);
    }

    public ProficiencyLevel getLevel() {
        return level;
    }

    public String getGoal() {
        return goal;
    }

    // Through getters: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof StudentLanguage)) return false;
        final StudentLanguage other = (StudentLanguage) o;
        return getStudentId() == other.getStudentId() && Objects.equals(getLanguage(), other.getLanguage());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getStudentId(), getLanguage());
    }

    @Override
    public String toString() {
        return "StudentLanguage{studentId=" + getStudentId() + ", language=" + getLanguage() + ", level=" + level + "}";
    }
}
