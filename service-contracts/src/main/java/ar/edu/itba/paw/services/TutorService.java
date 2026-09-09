package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorPublication;
import ar.edu.itba.paw.model.TutorSearchCriteria;

public interface TutorService {

    /**
     * Publica un perfil de tutor: crea el usuario, guarda la foto si vino una,
     * y da de alta el perfil con sus idiomas y su disponibilidad semanal. Todo
     * en una unica transaccion: o queda el perfil completo, o no queda nada.
     *
     * @throws ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException
     *         si ya hay una cuenta con ese email.
     * @throws ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException
     *         si el tutor es presencial y el barrio elegido no esta en el catalogo.
     */
    Tutor publish(TutorPublication publication);

    /**
     * Pagina de tutores publicados que cumplen los criterios. Filtrado,
     * ordenado y paginado se resuelven en SQL.
     */
    Page<Tutor> search(TutorSearchCriteria criteria);

    /**
     * El perfil publicado con ese id, con sus idiomas y su disponibilidad.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException
     *         si no hay un tutor publicado con ese id.
     */
    Tutor getPublishedById(long tutorId);
}
