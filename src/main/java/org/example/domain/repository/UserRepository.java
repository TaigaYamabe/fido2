package org.example.domain.repository;

import org.example.domain.model.User;

import java.util.Optional;

/**
 * Repository interface for {@link User} persistence.
 */
public interface UserRepository {

    /**
     * Inserts a new user and returns the auto-generated ID.
     */
    Long insert(User user);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findById(Long id);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
