package ar.edu.itba.paw.persistence;

import java.util.Optional;

import ar.edu.itba.paw.model.User;

/** Dueno de la tabla {@code users}. */
public interface UserDao {

    /**
     * Da de alta un usuario. El email es unico: si ya existe, la insercion
     * falla con {@code DuplicateKeyException} en vez de consultar primero
     * (evita el TOCTOU de "busco y despues inserto").
     */
    User create(String email, String name, String password, String locale);

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);
}

