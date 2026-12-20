package ar.edu.itba.paw.model.dto;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.validation.Valid;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

import java.net.URI;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;

public class UserDTO {

    private long userId;

    @Email
    @NotBlank
    @Size(max = 254)
    private String email;

    @NotBlank
    @Size(max = 25, message = "Size.editProfileForm.name")
    private String name;
    private String description;
    private AppLocale locale;
    private String timezone;
    private OffsetDateTime createdAt;
    private Long profileImageId;
    private Language nativeLanguage;
    private Set<Role> roles = EnumSet.noneOf(Role.class);
    private boolean enabled;
    private NotificationPreferences notificationPreferences;

    @Valid
    private List<StudentLanguage> languages = new ArrayList<>();

    private URI self;

    private URI image;

    public UserDTO() {
    }

    public static UserDTO fromUser(final User user) {
        final UserDTO dto = new UserDTO();

        dto.userId = user.getUserId();
        dto.email = user.getEmail();
        dto.name = user.getName();
        dto.description = user.getDescription();
        dto.locale = user.getLocale();
        dto.timezone = user.getTimezone().getId();
        dto.createdAt = user.getCreatedAt();
        dto.profileImageId = user.getProfileImageId();
        dto.nativeLanguage = user.getNativeLanguage();
        dto.roles = user.getRoles() == null
                ? EnumSet.noneOf(Role.class)
                : EnumSet.copyOf(user.getRoles());
        dto.enabled = user.isEnabled();
        dto.notificationPreferences = user.getNotificationPreferences();
        // TODO: Finish
        // dto.self = uriInfo.getBaseUriBuilder()
        //         .path("users").path(String.valueOf(user.getUserId())).build();
        // if (user.getProfileImageId() != null) {
        //     dto.image = uriInfo.getBaseUriBuilder()
        //             .path("images").path(String.valueOf(user.getProfileImageId())).build();
        // }
        return dto;
    }

    public long getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public AppLocale getLocale() { return locale; }
    public String getTimezone() { return timezone; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public Long getProfileImageId() { return profileImageId; }
    public Language getNativeLanguage() { return nativeLanguage; }
    public Set<Role> getRoles() { return roles; }
    public boolean isEnabled() { return enabled; }
    public NotificationPreferences getNotificationPreferences() {
        return notificationPreferences;
    }
    public List<StudentLanguage> getLanguages() { return languages; }
    public URI getSelf() { return self; }
    public URI getImage() { return image; }

    public void setUserId(final long userId) { this.userId = userId; }
    public void setEmail(final String email) { this.email = email; }
    public void setName(final String name) { this.name = name; }
    public void setDescription(final String description) { this.description = description; }
    public void setLocale(final AppLocale locale) { this.locale = locale; }
    public void setTimezone(final String timezone) { this.timezone = timezone; }
    public void setCreatedAt(final OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public void setProfileImageId(final Long profileImageId) { this.profileImageId = profileImageId; }
    public void setNativeLanguage(final Language nativeLanguage) { this.nativeLanguage = nativeLanguage; }

    public void setRoles(final Set<Role> roles) {
        this.roles = roles == null
                ? EnumSet.noneOf(Role.class)
                : roles.isEmpty()
                    ? EnumSet.noneOf(Role.class)
                    : EnumSet.copyOf(roles);
    }

    public void setEnabled(final boolean enabled) { this.enabled = enabled; }

    public void setNotificationPreferences(final NotificationPreferences notificationPreferences) {
        this.notificationPreferences = notificationPreferences;
    }

    public void setLanguages(final List<StudentLanguage> languages) {
        this.languages = languages == null
                ? new ArrayList<>()
                : new ArrayList<>(languages);
    }

    public void setSelf(URI self) { this.self = self; }
    public void setImage(URI image) { this.image = image; }
}
