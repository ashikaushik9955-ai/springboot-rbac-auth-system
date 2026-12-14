package com.example.demo.repository;

import com.example.demo.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Find user by email (used during login)
    Optional<User> findByEmail(String email);

    // Check if email already exists (used during registration)
    boolean existsByEmail(String email);

    /**
     * Atomically replaces the current refresh token only if the stored value
     * still matches the token presented by the client.
     *
     * Returns 1 when rotation succeeds, or 0 when the token is stale/reused
     * (or another concurrent request has already rotated it).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE User u
            SET u.refreshToken = :newToken
            WHERE u.id = :userId
              AND u.refreshToken = :oldToken
            """)
    int rotateRefreshToken(
            @Param("userId") Long userId,
            @Param("oldToken") String oldToken,
            @Param("newToken") String newToken
    );
}