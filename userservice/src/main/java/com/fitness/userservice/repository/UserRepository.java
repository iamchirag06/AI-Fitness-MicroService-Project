package com.fitness.userservice.repository;

import com.fitness.userservice.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "fitnessProfile")
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = "fitnessProfile")
    Optional<User> findById(UUID id);
}