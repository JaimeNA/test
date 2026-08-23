package ar.edu.itba.paw.services;

import java.util.List;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;

public interface TutorService {
    List<Tutor> findAll();
    void createTutor(
        String headline, 
        String presentation, 
        boolean published, 
        short minutesPerClass,
        List<TutorLanguage> languages
    );
}
