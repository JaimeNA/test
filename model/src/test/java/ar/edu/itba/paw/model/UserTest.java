package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    private static User user(final long id, final ZoneId timezone) {
        return new User(id, "u@mail.com", "hash", "Name", null, "es", timezone, OffsetDateTime.now());
    }

    @Test
    void getTimezoneReturnsWhatWasGiven() {
        assertEquals(MADRID, user(1L, MADRID).getTimezone());
    }

    @Test
    void equalsIgnoresTimezoneAndComparesOnlyById() {
        final User buenosAires = user(1L, User.DEFAULT_TIMEZONE);
        final User madrid = user(1L, MADRID);

        assertTrue(buenosAires.equals(madrid));
        assertEquals(buenosAires.hashCode(), madrid.hashCode());
    }

    @Test
    void profileImageIdAndNativeLanguageDefaultToNullOnTheShortConstructor() {
        final User created = user(1L, User.DEFAULT_TIMEZONE);

        assertEquals(null, created.getProfileImageId());
        assertEquals(null, created.getNativeLanguage());
    }

    @Test
    void profileImageIdAndNativeLanguageReturnWhatWasGiven() {
        final User user = new User(1L, "u@mail.com", "hash", "Name", null, "es",
                User.DEFAULT_TIMEZONE, OffsetDateTime.now(), 42L, Language.FR);

        assertEquals(42L, user.getProfileImageId());
        assertEquals(Language.FR, user.getNativeLanguage());
    }

    @Test
    void toStringNeverIncludesThePassword() {
        final User user = new User(1L, "u@mail.com", "super-secret-hash", "Name", null, "es",
                User.DEFAULT_TIMEZONE, OffsetDateTime.now());

        assertFalse(user.toString().contains("super-secret-hash"));
    }
}
