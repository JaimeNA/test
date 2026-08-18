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
            new Tutor(1, "Camila Rossi", "C2",
                "Preparación de entrevistas y presentaciones. Clases 100% en inglés desde la primera sesión.",
                8500, turnoEn(3, 18, 0), "teal"),
            new Tutor(2, "Diego Ferrán", "B2-C1",
                "Clases distendidas orientadas a fluidez. Material propio sobre actualidad y cultura.",
                6900, turnoEn(5, 10, 30), "gold"),
            new Tutor(3, "Sofía Klein", "IELTS",
                "Plan de estudio por objetivos con simulacros corregidos y devolución escrita.",
                11200, turnoEn(7, 9, 0), "orange"),
            new Tutor(4, "Martín Aguirre", "A1-B1",
                "Paciencia y estructura para quienes empiezan. Seguimiento semanal por escrito.",
                5400, turnoEn(8, 20, 0), "indigo")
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
