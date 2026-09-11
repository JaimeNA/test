package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {

    private static User user(final long id, final String timezone) {
        return new User(id, "u@mail.com", "hash", "Name", null, "es", timezone, OffsetDateTime.now());
    }

    @Test
    void getTimezoneReturnsWhatWasGiven() {
        assertEquals("Europe/Madrid", user(1L, "Europe/Madrid").getTimezone());
    }

    @Test
    void equalsIgnoresTimezoneAndComparesOnlyById() {
        final User buenosAires = user(1L, "America/Argentina/Buenos_Aires");
        final User madrid = user(1L, "Europe/Madrid");

        assertTrue(buenosAires.equals(madrid));
        assertEquals(buenosAires.hashCode(), madrid.hashCode());
    }

    @Test
    void toStringNeverIncludesThePassword() {
        final User user = new User(1L, "u@mail.com", "super-secret-hash", "Name", null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now());

        assertFalse(user.toString().contains("super-secret-hash"));
    }
}
