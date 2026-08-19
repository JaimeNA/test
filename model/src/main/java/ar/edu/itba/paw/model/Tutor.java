package ar.edu.itba.paw.model;

import java.util.Collections;
import java.util.Date;
import java.util.List;

public class Tutor {

    private final long id;
    private final String index;
    private final String name;
    private final String subtitle;
    private final String description;
    private final double hourlyRate;
    private final Date nextLecture;
    private final String theme;
    private final double rating;
    private final int reviews;
    private final int givenLectures;
    private final String linkedinUrl;
    private final List<String> availableLectures;

    private Tutor(Builder b) {
        this.id = b.id;
        this.index = b.index;
        this.name = b.name;
        this.subtitle = b.subtitle;
        this.description = b.description;
        this.hourlyRate = b.hourlyRate;
        this.nextLecture = b.nextLecture;
        this.theme = b.theme;
        this.rating = b.rating;
        this.reviews = b.reviews;
        this.givenLectures = b.givenLectures;
        this.linkedinUrl = b.linkedinUrl;
        this.availableLectures = Collections.unmodifiableList(b.availableLectures);
    }

    public long getId() { return id; }
    public String getIndex() { return index; }
    public String getName() { return name; }
    public String getSubtitle() { return subtitle; }
    public String getDescription() { return description; }
    public double getHourlyRate() { return hourlyRate; }
    public Date getProximoTurno() { return nextLecture; }
    public String getTheme() { return theme; }
    public double getRating() { return rating; }
    public int getReviews() { return reviews; }
    public int getGivenLectures() { return givenLectures; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public List<String> getAvailableLectures() { return availableLectures; }

    public static Builder builder(long id, String name) {
        return new Builder(id, name);
    }

    public static class Builder {
        private final long id;
        private final String name;
        private String index = "";
        private String subtitle = "";
        private String description = "";
        private double hourlyRate;
        private Date nextLecture;
        private String theme = "teal";
        private double rating;
        private int reviews;
        private int givenLectures;
        private String linkedinUrl = "";
        private List<String> availableLectures = Collections.emptyList();

        private Builder(long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Builder index(String index) { this.index = index; return this; }
        public Builder subtitle(String subtitle) { this.subtitle = subtitle; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder hourlyRate(double hourlyRate) { this.hourlyRate = hourlyRate; return this; }
        public Builder nextLecture(Date nextLecture) { this.nextLecture = nextLecture; return this; }
        public Builder theme(String theme) { this.theme = theme; return this; }
        public Builder rating(double rating) { this.rating = rating; return this; }
        public Builder reviews(int reviews) { this.reviews = reviews; return this; }
        public Builder givenLectures(int givenLectures) { this.givenLectures = givenLectures; return this; }
        public Builder linkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; return this; }
        public Builder availableLectures(List<String> availableLectures) { this.availableLectures = availableLectures; return this; }

        public Tutor build() { return new Tutor(this); }
    }
}
