package ar.edu.itba.paw.webapp.viewmodel;

import java.util.Collections;
import java.util.List;

/**
 * Un idioma que un tutor enseña, con los niveles que da de ese idioma.
 * Vive solo en el módulo webapp: es la forma que necesita la maqueta del
 * MVP (nombre de idioma "de vidriera" + lista de niveles), no el modelo de
 * dominio real ({@code TutorLanguage} trabaja con un único {@code maxLevel}
 * por idioma). No confundir uno con otro.
 */
public class TutorLanguageView {

    private final String name;
    private final List<String> levels;

    public TutorLanguageView(String name, List<String> levels) {
        this.name = name;
        this.levels = Collections.unmodifiableList(levels);
    }

    public String getName() { return name; }
    public List<String> getLevels() { return levels; }
    public String getLevelsLabel() { return String.join(" · ", levels); }
}
