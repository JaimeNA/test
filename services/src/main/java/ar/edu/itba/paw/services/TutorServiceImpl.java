package ar.edu.itba.paw.services;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.springframework.stereotype.Service;

import ar.edu.itba.paw.model.Tutor;

@Service
public class TutorServiceImpl implements TutorService {

    @Override
    public List<Tutor> findAll() {
        return Arrays.asList(
            Tutor.builder(1, "Camila Rossi")
                .index("001")
                .subtitle("C2 · Business English · 6 años")
                .description("Preparación de entrevistas y presentaciones. Clases 100% en inglés desde la primera sesión.")
                .hourlyRate(8500)
                .nextLecture(turnoEn(3, 18, 0))
                .theme("teal")
                .rating(4.9)
                .reviews(212)
                .givenLectures(486)
                .linkedinUrl("https://www.linkedin.com/in/camilarossi")
                .availableLectures(Arrays.asList("vie 21 · 18:00", "lun 24 · 09:00", "mar 25 · 16:00"))
                .build(),
            Tutor.builder(2, "Diego Ferrán")
                .index("002")
                .subtitle("B2–C1 · Conversación · 4 años")
                .description("Clases distendidas orientadas a fluidez. Material propio sobre actualidad y cultura.")
                .hourlyRate(6900)
                .nextLecture(turnoEn(5, 10, 30))
                .theme("gold")
                .rating(4.7)
                .reviews(96)
                .givenLectures(254)
                .linkedinUrl("https://www.linkedin.com/in/diegoferran")
                .availableLectures(Arrays.asList("sáb 22 · 10:30", "lun 24 · 19:00", "jue 27 · 11:00"))
                .build(),
            Tutor.builder(3, "Sofía Klein")
                .index("003")
                .subtitle("IELTS · Academic writing · 9 años")
                .description("Plan de estudio por objetivos con simulacros corregidos y devolución escrita.")
                .hourlyRate(11200)
                .nextLecture(turnoEn(7, 9, 0))
                .theme("orange")
                .rating(5.0)
                .reviews(341)
                .givenLectures(1128)
                .linkedinUrl("https://www.linkedin.com/in/sofiaklein")
                .availableLectures(Arrays.asList("lun 24 · 09:00", "mié 26 · 12:00", "vie 28 · 17:00"))
                .build(),
            Tutor.builder(4, "Martín Aguirre")
                .index("004")
                .subtitle("A1–B1 · Inglés desde cero · 3 años")
                .description("Paciencia y estructura para quienes empiezan. Seguimiento semanal por escrito.")
                .hourlyRate(5400)
                .nextLecture(turnoEn(8, 20, 0))
                .theme("indigo")
                .rating(4.6)
                .reviews(54)
                .givenLectures(138)
                .linkedinUrl("https://www.linkedin.com/in/martinaguirre")
                .availableLectures(Arrays.asList("mar 25 · 20:00", "mié 26 · 20:00", "sáb 29 · 09:30"))
                .build()
        );
    }

    private Date turnoEn(int diasDesdeHoy, int hora, int minuto) {
        final Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, diasDesdeHoy);
        cal.set(Calendar.HOUR_OF_DAY, hora);
        cal.set(Calendar.MINUTE, minuto);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }
}
