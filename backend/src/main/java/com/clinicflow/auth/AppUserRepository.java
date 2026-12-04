package com.clinicflow.auth;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    /** Expects a normalized email, see {@link EmailNormalizer}. */
    boolean existsByEmail(String email);

    /** Expects a normalized email, see {@link EmailNormalizer}. */
    Optional<AppUser> findByEmail(String email);
}
