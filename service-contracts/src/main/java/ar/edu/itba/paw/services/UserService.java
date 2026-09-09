package ar.edu.itba.paw.services;

import java.util.Optional;

import ar.edu.itba.paw.model.User;

public interface UserService {

    /**
     * Da de alta un usuario.
     *
     * @throws ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException
     *         si ya hay una cuenta con ese email.
     */
    User create(String email, String name, String password, String locale);

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    User getOrCreate(final String email, final String name, final String password, final String locale);
}

