package ar.edu.itba.paw.model;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Tutor {

    private final long id;
    private final String headline;
    private final String presentation;
    private final boolean published;
    private final short minutesPerClass;
    private final Long profileImageId;
    private final LocalDateTime createdAt;
    private final List<TutorLanguage> languages;

    private Tutor(
        Long id,
        String headline, 
        String presentation, 
        boolean published, 
        short minutesPerClass,
        Long profileImageId, 
        LocalDateTime createdAt,
        List<TutorLanguage> languages
    ) {
        this.id = id;
        this.headline = headline;
        this.presentation = presentation;
        this.published = published;
        this.minutesPerClass = minutesPerClass;
        this.profileImageId = profileImageId;
        this.createdAt = createdAt;
        this.languages = Collections.unmodifiableList(languages);
    }

    public long getId() { return id; }
    public String getHeadline() { return headline; }
    public String getPresentation() { return presentation; }
    public boolean isPublished() { return published; }
    public short getMinutesPerClass() { return minutesPerClass; }
    public Long getProfileImageId() { return profileImageId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<TutorLanguage> getLanguages() { return languages; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tutor)) return false;
        return id == ((Tutor) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Tutor{id=" + id + "', headline='" + headline + "'}";
    }
}
