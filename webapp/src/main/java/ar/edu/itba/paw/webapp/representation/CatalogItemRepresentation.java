package ar.edu.itba.paw.webapp.representation;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * An entry of a fixed catalog (languages, levels, categories, modalities):
 * only its stable identifier. Naming it in each language is the SPA's job.
 */
public class CatalogItemRepresentation {

    private String code;

    public CatalogItemRepresentation() {
        // For MOXy.
    }

    private CatalogItemRepresentation(final String code) {
        this.code = code;
    }

    /**
     * One item per value, coded by its name. Pass the enum the API publishes:
     * for modalities that is {@link ApiModality}, never the model's {@code Modality},
     * whose names are not the API's identifiers.
     */
    public static List<CatalogItemRepresentation> fromValues(final Enum<?>[] values) {
        return Arrays.stream(values)
                .map(value -> new CatalogItemRepresentation(value.name()))
                .collect(Collectors.toList());
    }

    public String getCode() { return code; }
    public void setCode(final String code) { this.code = code; }
}
