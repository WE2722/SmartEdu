package com.smartedu.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for User entity operations.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    /**
     * Find user by email.
     */
    Optional<User> findByEmail(String email);
    
    /**
     * Check if email exists.
     */
    boolean existsByEmail(String email);
    
    /**
     * Find all users with specific role.
     */
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r = :role")
    List<User> findByRole(Role role);
    
    /**
     * Find all enabled users.
     */
    List<User> findByEnabledTrue();
    
    /**
     * Find all students (users with ROLE_STUDENT).
     */
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r = 'ROLE_STUDENT'")
    List<User> findAllStudents();
    
    /**
     * Find all admins (users with ROLE_ADMIN).
     */
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r = 'ROLE_ADMIN'")
    List<User> findAllAdmins();
}
