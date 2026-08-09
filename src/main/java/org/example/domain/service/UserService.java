package org.example.domain.service;

import org.example.domain.model.User;

/**
 * Service interface for user management.
 */
public interface UserService {

    /**
     * Registers a new user. Throws {@link IllegalArgumentException} if username or email already exists.
     *
     * @return the newly created user with its assigned ID
     */
    User register(String username, String email);

    /**
     * Finds a user by username. Returns null if not found.
     */
    User findByUsername(String username);
}
