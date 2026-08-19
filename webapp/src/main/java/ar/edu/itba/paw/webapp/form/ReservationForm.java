package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Email;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class ReservationForm {

    @NotBlank(message = "Ingresá tu nombre y apellido")
    @Size(min = 2, max = 60, message = "Tiene que tener entre 2 y 60 caracteres")
    private String name;

    @NotBlank(message = "Ingresá tu email")
    @Email(message = "Ingresá un email válido")
    private String email;

    @NotBlank(message = "Elegí tu nivel")
    private String level;

    @Min(value = 1, message = "Mínimo 1 clase por semana")
    @Max(value = 7, message = "Máximo 7 clases por semana")
    private int weeklyLectures = 1;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public int getWeeklyLectures() { return weeklyLectures; }
    public void setWeeklyLectures(int weeklyLectures) { this.weeklyLectures = weeklyLectures; }
}
