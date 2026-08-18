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
                .indice("001")
                .subtitulo("C2 · Business English · 6 años")
                .bio("Preparación de entrevistas y presentaciones. Clases 100% en inglés desde la primera sesión.")
                .precioHora(8500)
                .proximoTurno(turnoEn(3, 18, 0))
                .theme("teal")
                .rating(4.9)
                .reviews(212)
                .clasesDadas(486)
                .linkedinUrl("https://www.linkedin.com/in/camilarossi")
                .turnosDisponibles(Arrays.asList("vie 21 · 18:00", "lun 24 · 09:00", "mar 25 · 16:00"))
                .fotoUrl("/assets/images/tutors/camila-rossi.svg")
                .fotoAlt("Foto de Camila Rossi")
                .build(),
            Tutor.builder(2, "Diego Ferrán")
                .indice("002")
                .subtitulo("B2–C1 · Conversación · 4 años")
                .bio("Clases distendidas orientadas a fluidez. Material propio sobre actualidad y cultura.")
                .precioHora(6900)
                .proximoTurno(turnoEn(5, 10, 30))
                .theme("gold")
                .rating(4.7)
                .reviews(96)
                .clasesDadas(254)
                .linkedinUrl("https://www.linkedin.com/in/diegoferran")
                .turnosDisponibles(Arrays.asList("sáb 22 · 10:30", "lun 24 · 19:00", "jue 27 · 11:00"))
                .fotoUrl("/assets/images/tutors/diego-ferran.svg")
                .fotoAlt("Foto de Diego Ferrán")
                .build(),
            Tutor.builder(3, "Sofía Klein")
                .indice("003")
                .subtitulo("IELTS · Academic writing · 9 años")
                .bio("Plan de estudio por objetivos con simulacros corregidos y devolución escrita.")
                .precioHora(11200)
                .proximoTurno(turnoEn(7, 9, 0))
                .theme("orange")
                .rating(5.0)
                .reviews(341)
                .clasesDadas(1128)
                .linkedinUrl("https://www.linkedin.com/in/sofiaklein")
                .turnosDisponibles(Arrays.asList("lun 24 · 09:00", "mié 26 · 12:00", "vie 28 · 17:00"))
                .fotoUrl("/assets/images/tutors/sofia-klein.svg")
                .fotoAlt("Foto de Sofía Klein")
                .build(),
            Tutor.builder(4, "Martín Aguirre")
                .indice("004")
                .subtitulo("A1–B1 · Inglés desde cero · 3 años")
                .bio("Paciencia y estructura para quienes empiezan. Seguimiento semanal por escrito.")
                .precioHora(5400)
                .proximoTurno(turnoEn(8, 20, 0))
                .theme("indigo")
                .rating(4.6)
                .reviews(54)
                .clasesDadas(138)
                .linkedinUrl("https://www.linkedin.com/in/martinaguirre")
                .turnosDisponibles(Arrays.asList("mar 25 · 20:00", "mié 26 · 20:00", "sáb 29 · 09:30"))
                .fotoUrl("/assets/images/tutors/martin-aguirre.svg")
                .fotoAlt("Foto de Martín Aguirre")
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
