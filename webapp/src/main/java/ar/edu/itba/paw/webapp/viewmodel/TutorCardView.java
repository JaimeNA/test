package ar.edu.itba.paw.webapp.viewmodel;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * Todo lo que la card de un tutor y su calendario de reserva necesitan
 * mostrar en la maqueta del MVP ("Reserva de Clases"). Es un modelo de
 * vista propio de webapp, no el {@code Tutor} de dominio: ese todavía no
 * tiene idiomas con niveles múltiples, modalidad, dirección ni
 * disponibilidad cargados (ver TutorServiceImpl, todavía sin implementar).
 * Esta lista se arma a mano en el controller para la demo — no pasa por
 * TutorService ni por la base.
 *
 * La disponibilidad y los turnos ocupados se guardan como claves
 * "{@code diaSemana-bloque}" (día 0=lunes..6=domingo, bloque 0..47 cada
 * 30 minutos desde las 00:00), igual que en el diseño de referencia, para
 * que la grilla semanal y el drag-select del lado del cliente puedan
 * consumirlas directo.
 */
public class TutorCardView {

    private final long id;
    private final String name;
    private final String email;
    private final List<TutorLanguageView> languages;
    private final String modality;
    private final String address;
    private final BigDecimal price;
    private final int startHour;
    private final int endHour;
    private final String description;
    private final String photoPath;
    private final Set<String> availability;
    private final Set<String> booked;
    private final Date nextFreeSlot;

    public TutorCardView(
            long id, String name, String email, List<TutorLanguageView> languages,
            String modality, String address, BigDecimal price, int startHour, int endHour,
            String description, String photoPath, Set<String> availability, Set<String> booked,
            Date nextFreeSlot
    ) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.languages = Collections.unmodifiableList(languages);
        this.modality = modality;
        this.address = address;
        this.price = price;
        this.startHour = startHour;
        this.endHour = endHour;
        this.description = description;
        this.photoPath = photoPath;
        this.availability = Collections.unmodifiableSet(availability);
        this.booked = Collections.unmodifiableSet(booked);
        this.nextFreeSlot = nextFreeSlot;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public List<TutorLanguageView> getLanguages() { return languages; }
    public String getModality() { return modality; }
    public String getAddress() { return address; }
    public BigDecimal getPrice() { return price; }
    public int getStartHour() { return startHour; }
    public int getEndHour() { return endHour; }
    public String getDescription() { return description; }
    public String getPhotoPath() { return photoPath; }
    public Set<String> getAvailability() { return availability; }
    public Set<String> getBooked() { return booked; }
    public Date getNextFreeSlot() { return nextFreeSlot; }

    public boolean isPresencial() { return "Presencial".equals(modality); }

    public String getModalityLabel() {
        return isPresencial() ? "Presencial · " + address : "Virtual";
    }

    public String getHoursLabel() {
        return String.format("%02d:00–%02d:00", startHour, endHour);
    }
}
