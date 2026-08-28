package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorPublication;

public interface TutorService {

    /**
     * Publica un perfil de tutor: crea el usuario, guarda la foto si vino una,
     * y da de alta el perfil con sus idiomas y su disponibilidad semanal. Todo
     * en una unica transaccion: o queda el perfil completo, o no queda nada.
     *
     * @throws ar.edu.itba.paw.services.exceptions.EmailAlreadyRegisteredException
     *         si ya hay una cuenta con ese email.
     */
    Tutor publish(TutorPublication publication);
}
