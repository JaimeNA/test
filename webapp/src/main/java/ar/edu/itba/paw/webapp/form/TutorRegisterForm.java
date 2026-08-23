package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Email;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class TutorRegisterForm {

    @NotBlank(message = "Ingresa tu subtitulo")
    @Size(min = 2, max = 60, message = "Tiene que tener entre 2 y 60 caracteres")
    private String headline;

    @NotBlank(message = "Ingresá tu presentacion")
    @Size(min = 2, max = 60, message = "Tiene que tener entre 2 y 60 caracteres")
    private String presentation;

    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }

    public String getPresentation() { return presentation; }
    public void setPresentation(String presentation) { this.presentation = presentation; }
    
}
