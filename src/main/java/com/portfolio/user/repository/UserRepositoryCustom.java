package com.portfolio.user.repository;

import com.portfolio.user.entity.User;
import java.util.List;
import java.util.Optional;

/**
 * Custom repository methods for User entity, implemented with Hibernate Criteria API.
 */
public interface UserRepositoryCustom {

    /** Save a user entity. */
    User save(User user);

    /** Find all users with optional filtering by name and email. */
    List<User> findAll(String name, String email);

    /** Find a user by its id. */
    Optional<User> findById(Long id);

    /** Find a user by email (case‑insensitive). */
    Optional<User> findByEmailIgnoreCase(String email);
}

