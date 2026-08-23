package ar.edu.itba.paw.services;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Collections;


import org.springframework.stereotype.Service;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;

@Service
public class TutorServiceImpl implements TutorService {

    @Override
    public List<Tutor> findAll() {
        return Collections.emptyList();     
    }

    @Override 
    public void createTutor(
        String headline, 
        String presentation, 
        boolean published, 
        short minutesPerClass,
        List<TutorLanguage> languages
    ) {
        // TODO: Implement
        // Hint: Make a DAO and pass the values unless there is some business logic check
    }
}
