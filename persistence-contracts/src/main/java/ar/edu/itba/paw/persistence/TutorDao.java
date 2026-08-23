package ar.edu.itba.paw.persistence;

import java.util.Optional;
import java.util.List;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;

public interface TutorDao {

    Tutor createUser(
        String headline, 
        String presentation, 
        boolean published, 
        short minutesPerClass,
        List<TutorLanguage> languages
        );
}
