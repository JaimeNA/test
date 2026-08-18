package ar.edu.itba.paw.model;

import java.util.Date;

public class Tutor {

    private final long id;
    private final String nombre;
    private final String nivel;
    private final String bio;
    private final double precioHora;
    private final Date proximoTurno;
    private final String theme;

    public Tutor(long id, String nombre, String nivel, String bio, double precioHora, Date proximoTurno, String theme) {
        this.id = id;
        this.nombre = nombre;
        this.nivel = nivel;
        this.bio = bio;
        this.precioHora = precioHora;
        this.proximoTurno = proximoTurno;
        this.theme = theme;
    }

    public long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getNivel() { return nivel; }
    public String getBio() { return bio; }
    public double getPrecioHora() { return precioHora; }
    public Date getProximoTurno() { return proximoTurno; }
    public String getTheme() { return theme; }
}
