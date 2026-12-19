package ar.edu.itba.paw.model.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;

public class TutorDTO {

    private long id;
    private String headline;
    private String presentation;
    private boolean published;
    private short minutesPerClass;
    private int minAdvanceDays;
    private int maxAdvanceDays;
    private Set<Modality> modalities;
    private Set<TutorCategory> categories;
    private OffsetDateTime createdAt;
    private Long profileImageId;
    private String timezone;
    private BigDecimal hourlyRate;

    public TutorDTO() {
    }

    public static TutorDTO fromTutor(final Tutor tutor) {
        final TutorDTO dto = new TutorDTO();
        dto.setId(tutor.getId());
        dto.setHeadline(tutor.getHeadline());
        dto.setPresentation(tutor.getPresentation());
        dto.setPublished(tutor.isPublished());
        dto.setMinutesPerClass(tutor.getMinutesPerClass());
        dto.setMinAdvanceDays(tutor.getMinAdvanceDays());
        dto.setMaxAdvanceDays(tutor.getMaxAdvanceDays());
        dto.setModalities(new HashSet<>(tutor.getModalities()));
        dto.setCategories(new HashSet<>(tutor.getCategories()));
        dto.setCreatedAt(tutor.getCreatedAt());
        dto.setProfileImageId(tutor.getProfileImageId());
        dto.setTimezone(tutor.getTimezone() == null ? null : tutor.getTimezone().getId());
        dto.setHourlyRate(tutor.getHourlyRate());
        return dto;
    }

    public long getId() {
        return id;
    }

    public void setId(final long id) {
        this.id = id;
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(final String headline) {
        this.headline = headline;
    }

    public String getPresentation() {
        return presentation;
    }

    public void setPresentation(final String presentation) {
        this.presentation = presentation;
    }

    public boolean isPublished() {
        return published;
    }

    public void setPublished(final boolean published) {
        this.published = published;
    }

    public short getMinutesPerClass() {
        return minutesPerClass;
    }

    public void setMinutesPerClass(final short minutesPerClass) {
        this.minutesPerClass = minutesPerClass;
    }

    public int getMinAdvanceDays() {
        return minAdvanceDays;
    }

    public void setMinAdvanceDays(final int minAdvanceDays) {
        this.minAdvanceDays = minAdvanceDays;
    }

    public int getMaxAdvanceDays() {
        return maxAdvanceDays;
    }

    public void setMaxAdvanceDays(final int maxAdvanceDays) {
        this.maxAdvanceDays = maxAdvanceDays;
    }

    public Set<Modality> getModalities() {
        return modalities;
    }

    public void setModalities(final Set<Modality> modalities) {
        this.modalities = modalities;
    }

    public Set<TutorCategory> getCategories() {
        return categories;
    }

    public void setCategories(final Set<TutorCategory> categories) {
        this.categories = categories;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(final OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Long getProfileImageId() {
        return profileImageId;
    }

    public void setProfileImageId(final Long profileImageId) {
        this.profileImageId = profileImageId;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(final String timezone) {
        this.timezone = timezone;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(final BigDecimal hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

}