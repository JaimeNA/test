package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

public class User {

    private final long userId;
    private final String email;
    private final String password;
    private final String name;
    private final String description;
    private final String locale;
    private final OffsetDateTime createdAt;

    public User(
        Long userId,
        String email,
        String password,
        String name,
        String description,
        String locale,
        OffsetDateTime createdAt
    ) {
        this.userId = userId;
        this.email = email;
        this.password = password;
        this.name = name;
        this.description = description;
        this.locale = locale;
        this.createdAt = createdAt;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getLocale() {
        return locale;
    }

    public OffsetDateTime createdAt() {
        return createdAt;
    }
}
