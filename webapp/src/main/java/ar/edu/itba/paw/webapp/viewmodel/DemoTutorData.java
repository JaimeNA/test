package ar.edu.itba.paw.webapp.viewmodel;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Datos hardcodeados de la maqueta "Reserva de Clases": los mismos 5
 * tutores, idiomas, disponibilidad y turnos ocupados del diseño de
 * referencia (dc-design), traducidos a {@link TutorCardView}.
 *
 * A propósito NO pasa por {@code TutorService} ni por la base: esto es
 * solo el front del MVP (branch "Non_Functional_Front_Design"). El
 * cableado real a persistencia queda para la primera iteración de TP1.
 */
public final class DemoTutorData {

    private DemoTutorData() { }

    public static List<TutorCardView> seed() {
        LocalDate today = LocalDate.now();
        List<TutorCardView> tutors = new ArrayList<>();

        tutors.add(tutor(
                1, "Camila Rossi", "camila.rossi@mail.com",
                Arrays.asList(
                        lang("Inglés", "B2", "C1", "C2"),
                        lang("Alemán", "A1", "A2")),
                "Virtual", "", "8500", 8, 22,
                "Business English y preparación de entrevistas. Clases 100% en el idioma desde la primera sesión.",
                "camila-rossi.svg",
                avail(new int[][]{{0, 36, 43}, {2, 20, 26}, {3, 36, 41}, {4, 32, 40}}),
                booked("2-22"),
                today));

        tutors.add(tutor(
                2, "Diego Ferrán", "diego.ferran@mail.com",
                Arrays.asList(
                        lang("Portugués", "A2", "B1", "B2", "C1"),
                        lang("Inglés", "A1", "A2", "B1")),
                "Presencial", "Thames 1580, CABA", "6900", 9, 20,
                "Clases distendidas orientadas a fluidez, con material propio sobre actualidad y cultura.",
                "diego-ferran.svg",
                avail(new int[][]{{1, 18, 25}, {3, 18, 24}, {5, 19, 28}}),
                booked("1-20", "1-21"),
                today));

        tutors.add(tutor(
                3, "Sofía Klein", "sofia.klein@mail.com",
                Arrays.asList(lang("Inglés", "B2", "C1", "C2")),
                "Virtual", "", "11200", 7, 21,
                "IELTS y academic writing. Plan por objetivos con simulacros corregidos y devolución escrita.",
                "sofia-klein.svg",
                avail(new int[][]{{0, 18, 24}, {2, 34, 41}, {4, 18, 23}, {4, 34, 39}}),
                booked("0-19"),
                today));

        tutors.add(tutor(
                4, "Martín Aguirre", "martin.aguirre@mail.com",
                Arrays.asList(
                        lang("Italiano", "A1", "A2", "B1"),
                        lang("Francés", "A1")),
                "Presencial", "Av. Rivadavia 4820, CABA", "5400", 10, 23,
                "Paciencia y estructura para quienes empiezan de cero. Seguimiento semanal por escrito.",
                "martin-aguirre.svg",
                avail(new int[][]{{1, 38, 43}, {2, 38, 43}, {5, 20, 27}}),
                booked(),
                today));

        tutors.add(tutor(
                5, "Lucía Benítez", "lucia.benitez@mail.com",
                Arrays.asList(
                        lang("Francés", "A2", "B1", "B2", "C1"),
                        lang("Italiano", "A1", "A2"),
                        lang("Portugués", "B1")),
                "Virtual", "", "7300", 8, 19,
                "Conversación y gramática aplicada, con foco en pronunciación y uso cotidiano.",
                "lucia-benitez.svg",
                avail(new int[][]{{0, 26, 32}, {3, 26, 32}, {6, 20, 28}}),
                booked("3-28"),
                today));

        return tutors;
    }

    /**
     * Card "en blanco" que existe solo para que el {@code <template>} de tutores.jsp
     * tenga una {@code ui:tutorCard} real para clonar del lado del cliente cuando se
     * publica un perfil nuevo (sin recargar la página, ver reserva.js). reserva.js
     * pisa todos estos campos con lo que cargó el usuario en el modal de alta.
     */
    public static TutorCardView blank() {
        // startHour/endHour fijo en 0-24: así la grilla clonada tiene las mismas 48
        // celdas que la grilla editable del modal de alta (también 0-24), y reserva.js
        // puede copiar el estado celda a celda sin tener que volver a invocar el tag.
        return new TutorCardView(
                0, "", "", Collections.emptyList(), "Virtual", "", BigDecimal.ZERO,
                0, 24, "", "/assets/images/tutors/placeholder.svg",
                Collections.emptySet(), Collections.emptySet(), null);
    }

    /** JSON de {@link #seed()} para que el JS del lado del cliente maneje filtros, drag-select y reservas. */
    public static String seedJson() {
        return seedJson(seed());
    }

    /** Igual que {@link #seedJson()} pero reusando una lista ya construida (evita armar el seed dos veces). */
    public static String seedJson(List<TutorCardView> tutors) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < tutors.size(); i++) {
            if (i > 0) json.append(",");
            appendTutor(json, tutors.get(i));
        }
        return json.append("]").toString();
    }

    private static void appendTutor(StringBuilder json, TutorCardView t) {
        json.append("{")
                .append("\"id\":").append(t.getId()).append(",")
                .append("\"name\":").append(jsonString(t.getName())).append(",")
                .append("\"email\":").append(jsonString(t.getEmail())).append(",")
                .append("\"languages\":[");
        List<TutorLanguageView> langs = t.getLanguages();
        for (int i = 0; i < langs.size(); i++) {
            if (i > 0) json.append(",");
            TutorLanguageView l = langs.get(i);
            json.append("{\"name\":").append(jsonString(l.getName()))
                    .append(",\"levels\":").append(jsonStringArray(l.getLevels())).append("}");
        }
        json.append("],")
                .append("\"modality\":").append(jsonString(t.getModality())).append(",")
                .append("\"address\":").append(jsonString(t.getAddress())).append(",")
                .append("\"price\":").append(t.getPrice().toPlainString()).append(",")
                .append("\"startH\":").append(t.getStartHour()).append(",")
                .append("\"endH\":").append(t.getEndHour()).append(",")
                .append("\"description\":").append(jsonString(t.getDescription())).append(",")
                .append("\"availability\":").append(jsonStringArray(t.getAvailability())).append(",")
                .append("\"booked\":").append(jsonStringArray(t.getBooked()))
                .append("}");
    }

    private static String jsonStringArray(Iterable<String> values) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (String v : values) {
            if (!first) sb.append(",");
            first = false;
            sb.append(jsonString(v));
        }
        return sb.append("]").toString();
    }

    private static String jsonString(String value) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '<': sb.append("\\u003C"); break;
                default: sb.append(c);
            }
        }
        return sb.append("\"").toString();
    }

    private static TutorLanguageView lang(String name, String... levels) {
        return new TutorLanguageView(name, Arrays.asList(levels));
    }

    private static Set<String> avail(int[][] ranges) {
        Set<String> out = new LinkedHashSet<>();
        for (int[] range : ranges) {
            int day = range[0];
            int from = Math.min(range[1], range[2]);
            int to = Math.max(range[1], range[2]);
            for (int i = from; i <= to; i++) {
                out.add(day + "-" + i);
            }
        }
        return out;
    }

    private static Set<String> booked(String... keys) {
        return new LinkedHashSet<>(Arrays.asList(keys));
    }

    private static TutorCardView tutor(
            long id, String name, String email, List<TutorLanguageView> languages,
            String modality, String address, String price, int startH, int endH,
            String description, String photoFile, Set<String> availability, Set<String> booked,
            LocalDate today
    ) {
        String photoPath = "/assets/images/tutors/" + photoFile;
        Date nextFree = nextFreeSlot(availability, booked, today);
        return new TutorCardView(
                id, name, email, languages, modality, address, new BigDecimal(price),
                startH, endH, description, photoPath, availability, booked, nextFree);
    }

    /**
     * Primer bloque libre (no ocupado) recorriendo desde HOY hacia adelante (no desde
     * lunes fijo: si hoy es jueves, un hueco el mismo jueves gana a uno el lunes
     * siguiente aunque lunes sea el día 0).
     */
    private static Date nextFreeSlot(Set<String> availability, Set<String> booked, LocalDate today) {
        int todayWeekday = today.getDayOfWeek().getValue() - 1; // lunes=0..domingo=6
        for (int offset = 0; offset < 7; offset++) {
            int day = (todayWeekday + offset) % 7;
            for (int slot = 0; slot < 48; slot++) {
                String key = day + "-" + slot;
                if (availability.contains(key) && !booked.contains(key)) {
                    LocalDate date = nextDateForWeekday(today, day);
                    LocalTime time = LocalTime.of(slot / 2, (slot % 2) * 30);
                    return Date.from(date.atTime(time).atZone(ZoneId.systemDefault()).toInstant());
                }
            }
        }
        return null;
    }

    /** Próxima fecha (hoy o después) cuyo día de semana coincide; weekday 0=lunes..6=domingo. */
    private static LocalDate nextDateForWeekday(LocalDate today, int weekday) {
        DayOfWeek target = DayOfWeek.of(weekday + 1);
        LocalDate date = today;
        while (date.getDayOfWeek() != target) {
            date = date.plusDays(1);
        }
        return date;
    }
}
