package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Email;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class ReservaForm {

    @NotBlank(message = "Ingresá tu nombre y apellido")
    @Size(min = 2, max = 60, message = "Tiene que tener entre 2 y 60 caracteres")
    private String nombre;

    @NotBlank(message = "Ingresá tu email")
    @Email(message = "Ingresá un email válido")
    private String email;

    @NotBlank(message = "Elegí tu nivel")
    private String nivel;

    @Min(value = 1, message = "Mínimo 1 clase por semana")
    @Max(value = 7, message = "Máximo 7 clases por semana")
    private int clasesPorSemana = 1;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getNivel() { return nivel; }
    public void setNivel(String nivel) { this.nivel = nivel; }

    public int getClasesPorSemana() { return clasesPorSemana; }
    public void setClasesPorSemana(int clasesPorSemana) { this.clasesPorSemana = clasesPorSemana; }
}
