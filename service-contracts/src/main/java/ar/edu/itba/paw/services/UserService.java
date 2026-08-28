package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.User;

public interface UserService {

    /**
     * Da de alta un usuario.
     *
     * @throws ar.edu.itba.paw.services.exceptions.EmailAlreadyRegisteredException
     *         si ya hay una cuenta con ese email.
     */
    User create(String email, String name, String locale);
}
