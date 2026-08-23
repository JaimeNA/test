package ar.edu.itba.paw.services;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Collections;


import org.springframework.stereotype.Service;

import ar.edu.itba.paw.model.Tutor;

@Service
public class TutorServiceImpl implements TutorService {

    @Override
    public List<Tutor> findAll() {
        return Collections.emptyList();     
    }
}
