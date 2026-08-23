package ar.edu.itba.paw.model;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Tutor {

    private final long id;
    private final String name;
    private final String headline;
    private final String description;
    private final String presentation;
    private final boolean published;
    private final short minutesPerClass;
    private final Long profileImageId;
    private final LocalDateTime createdAt;
    private final List<TutorLanguage> languages;

    private Tutor(Builder b) {
        this.id = b.id;
        this.name = b.name;
        this.headline = b.headline;
        this.description = b.description;
        this.presentation = b.presentation;
        this.published = b.published;
        this.minutesPerClass = b.minutesPerClass;
        this.profileImageId = b.profileImageId;
        this.createdAt = b.createdAt;
        this.languages = Collections.unmodifiableList(b.languages);
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getHeadline() { return headline; }
    public String getDescription() { return description; }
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
        return "Tutor{id=" + id + ", name='" + name + "', headline='" + headline + "'}";
    }

    public static Builder builder(long id, String name) {
        return new Builder(id, name);
    }

    public static class Builder {
        private final long id;
        private final String name;
        private String headline = "";
        private String description = "";
        private String presentation = "";
        private boolean published;
        private short minutesPerClass;
        private Long profileImageId;
        private LocalDateTime createdAt;
        private List<TutorLanguage> languages = Collections.emptyList();

        private Builder(long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Builder headline(String headline) { this.headline = headline; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder presentation(String presentation) { this.presentation = presentation; return this; }
        public Builder published(boolean published) { this.published = published; return this; }
        public Builder minutesPerClass(short minutesPerClass) { this.minutesPerClass = minutesPerClass; return this; }
        public Builder profileImageId(Long profileImageId) { this.profileImageId = profileImageId; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder languages(List<TutorLanguage> languages) { this.languages = languages; return this; }

        public Tutor build() { return new Tutor(this); }
    }
}
