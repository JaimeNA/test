package ar.edu.itba.paw.model;

import java.util.Collections;
import java.util.Date;
import java.util.List;

public class Tutor {

    private final long id;
    private final String indice;
    private final String nombre;
    private final String subtitulo;
    private final String bio;
    private final double precioHora;
    private final Date proximoTurno;
    private final String theme;
    private final double rating;
    private final int reviews;
    private final int clasesDadas;
    private final String linkedinUrl;
    private final List<String> turnosDisponibles;
    private final String fotoUrl;
    private final String fotoAlt;

    private Tutor(Builder b) {
        this.id = b.id;
        this.indice = b.indice;
        this.nombre = b.nombre;
        this.subtitulo = b.subtitulo;
        this.bio = b.bio;
        this.precioHora = b.precioHora;
        this.proximoTurno = b.proximoTurno;
        this.theme = b.theme;
        this.rating = b.rating;
        this.reviews = b.reviews;
        this.clasesDadas = b.clasesDadas;
        this.linkedinUrl = b.linkedinUrl;
        this.turnosDisponibles = Collections.unmodifiableList(b.turnosDisponibles);
        this.fotoUrl = b.fotoUrl;
        this.fotoAlt = b.fotoAlt;
    }

    public long getId() { return id; }
    public String getIndice() { return indice; }
    public String getNombre() { return nombre; }
    public String getSubtitulo() { return subtitulo; }
    public String getBio() { return bio; }
    public double getPrecioHora() { return precioHora; }
    public Date getProximoTurno() { return proximoTurno; }
    public String getTheme() { return theme; }
    public double getRating() { return rating; }
    public int getReviews() { return reviews; }
    public int getClasesDadas() { return clasesDadas; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public List<String> getTurnosDisponibles() { return turnosDisponibles; }
    public String getFotoUrl() { return fotoUrl; }
    public String getFotoAlt() { return fotoAlt; }

    public static Builder builder(long id, String nombre) {
        return new Builder(id, nombre);
    }

    public static class Builder {
        private final long id;
        private final String nombre;
        private String indice = "";
        private String subtitulo = "";
        private String bio = "";
        private double precioHora;
        private Date proximoTurno;
        private String theme = "teal";
        private double rating;
        private int reviews;
        private int clasesDadas;
        private String linkedinUrl = "";
        private List<String> turnosDisponibles = Collections.emptyList();
        private String fotoUrl = "";
        private String fotoAlt = "";

        private Builder(long id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        public Builder indice(String indice) { this.indice = indice; return this; }
        public Builder subtitulo(String subtitulo) { this.subtitulo = subtitulo; return this; }
        public Builder bio(String bio) { this.bio = bio; return this; }
        public Builder precioHora(double precioHora) { this.precioHora = precioHora; return this; }
        public Builder proximoTurno(Date proximoTurno) { this.proximoTurno = proximoTurno; return this; }
        public Builder theme(String theme) { this.theme = theme; return this; }
        public Builder rating(double rating) { this.rating = rating; return this; }
        public Builder reviews(int reviews) { this.reviews = reviews; return this; }
        public Builder clasesDadas(int clasesDadas) { this.clasesDadas = clasesDadas; return this; }
        public Builder linkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; return this; }
        public Builder turnosDisponibles(List<String> turnosDisponibles) { this.turnosDisponibles = turnosDisponibles; return this; }
        public Builder fotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; return this; }
        public Builder fotoAlt(String fotoAlt) { this.fotoAlt = fotoAlt; return this; }

        public Tutor build() { return new Tutor(this); }
    }
}
