package ar.edu.itba.paw.webapp.form;

import org.junit.jupiter.api.Test;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class StudentLanguageFormTest {

    @Test
    void toStudentLanguageCarriesTheGivenStudentIdAndTrimsTheGoal() {
        final StudentLanguageForm form = new StudentLanguageForm();
        form.setLanguage(Language.EN);
        form.setLevel(ProficiencyLevel.B2);
        form.setGoal("  Trabajo remoto  ");

        final StudentLanguage studentLanguage = form.toStudentLanguage(42L);

        assertEquals(42L, studentLanguage.getStudentId());
        assertEquals(Language.EN, studentLanguage.getLanguage());
        assertEquals(ProficiencyLevel.B2, studentLanguage.getLevel());
        assertEquals("Trabajo remoto", studentLanguage.getGoal());
    }

    @Test
    void toStudentLanguageKeepsANullGoalAsNull() {
        final StudentLanguageForm form = new StudentLanguageForm();
        form.setLanguage(Language.FR);
        form.setLevel(ProficiencyLevel.A1);

        assertNull(form.toStudentLanguage(1L).getGoal());
    }
}
