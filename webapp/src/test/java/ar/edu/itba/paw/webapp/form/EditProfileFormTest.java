package ar.edu.itba.paw.webapp.form;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EditProfileFormTest {

    @Test
    void ofPrefillsEveryFieldFromTheGivenUser() {
        final User user = new User(1L, "ana@mail.com", "hash", "Ana Pérez", "Me gusta enseñar", "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now(), null, Language.FR);

        final EditProfileForm form = EditProfileForm.of(user);

        assertEquals("Ana Pérez", form.getName());
        assertEquals("Me gusta enseñar", form.getDescription());
        assertEquals("es", form.getLocale());
        assertEquals("America/Argentina/Buenos_Aires", form.getTimezone());
        assertEquals(Language.FR, form.getNativeLanguage());
    }

    @Test
    void ofLeavesNativeLanguageNullWhenTheUserNeverSetOne() {
        final User user = new User(1L, "ana@mail.com", "hash", "Ana", null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now());

        assertNull(EditProfileForm.of(user).getNativeLanguage());
    }
}
