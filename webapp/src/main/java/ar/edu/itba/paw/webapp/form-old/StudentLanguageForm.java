package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;

// No message="..." here: errors show via the Spring-generated code
// (NotNull.language, NotNull.level) resolved against messages.properties
// — see T5.3. As a @Valid element of a List, Spring doesn't qualify the
// code by an object name, only by field; "language" is already the code
// TutorLanguageForm's own field resolves to, and it's the same text either
// way ("Pick a language."), so it's shared on purpose.
/** A language the student is learning, with a single level (not a range). */
public class StudentLanguageForm {

    @NotNull
    private Language language;

    @NotNull
    private ProficiencyLevel level;

    @Size(max = 500)
    private String goal;

    public Language getLanguage() { return language; }
    public void setLanguage(final Language language) { this.language = language; }

    public ProficiencyLevel getLevel() { return level; }
    public void setLevel(final ProficiencyLevel level) { this.level = level; }

    public String getGoal() { return FormValues.trimmed(goal); }
    public void setGoal(final String goal) { this.goal = goal; }

    public StudentLanguage toStudentLanguage(final long studentId) {
        return new StudentLanguage(studentId, language, level, getGoal());
    }
}
