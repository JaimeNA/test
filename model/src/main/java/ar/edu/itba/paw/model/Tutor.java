package ar.edu.itba.paw.model;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Tutor {

    /** La agenda se marca en bloques de 30', pero una clase dura una hora. */
    public static final short DEFAULT_MINUTES_PER_CLASS = 60;

    private final long id;
    private final String headline;
    private final String presentation;
    private final boolean published;
    private final short minutesPerClass;
    private final Modality modality;
    private final String address;
    private final Long profileImageId;
    private final LocalDateTime createdAt;
    private final List<TutorLanguage> languages;

    private Tutor(final Builder builder) {
        this.id = builder.id;
        this.headline = builder.headline;
        this.presentation = builder.presentation;
        this.published = builder.published;
        this.minutesPerClass = builder.minutesPerClass;
        this.modality = builder.modality;
        this.address = builder.address;
        this.profileImageId = builder.profileImageId;
        this.createdAt = builder.createdAt;
        this.languages = Collections.unmodifiableList(builder.languages);
    }

    public long getId() { return id; }
    public String getHeadline() { return headline; }
    public String getPresentation() { return presentation; }
    public boolean isPublished() { return published; }
    public short getMinutesPerClass() { return minutesPerClass; }
    public Modality getModality() { return modality; }
    public String getAddress() { return address; }
    public Long getProfileImageId() { return profileImageId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<TutorLanguage> getLanguages() { return languages; }

    public static Builder builder(final long id) {
        return new Builder(id);
    }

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
        return "Tutor{id=" + id + ", headline=" + headline + "}";
    }

    public static class Builder {

        private final long id;
        private String headline;
        private String presentation;
        private boolean published;
        private short minutesPerClass = DEFAULT_MINUTES_PER_CLASS;
        private Modality modality = Modality.VIRTUAL;
        private String address;
        private Long profileImageId;
        private LocalDateTime createdAt;
        private List<TutorLanguage> languages = Collections.emptyList();

        private Builder(final long id) {
            this.id = id;
        }

        public Builder headline(final String headline) { this.headline = headline; return this; }
        public Builder presentation(final String presentation) { this.presentation = presentation; return this; }
        public Builder published(final boolean published) { this.published = published; return this; }
        public Builder minutesPerClass(final short minutesPerClass) { this.minutesPerClass = minutesPerClass; return this; }
        public Builder modality(final Modality modality) { this.modality = modality; return this; }
        public Builder address(final String address) { this.address = address; return this; }
        public Builder profileImageId(final Long profileImageId) { this.profileImageId = profileImageId; return this; }
        public Builder createdAt(final LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder languages(final List<TutorLanguage> languages) { this.languages = languages; return this; }

        public Tutor build() { return new Tutor(this); }
    }
}
