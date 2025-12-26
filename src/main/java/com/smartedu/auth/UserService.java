package com.smartedu.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Service for user management operations.
 */
@Service
@Transactional
public class UserService {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }
    
    /**
     * Find user by ID.
     */
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }
    
    /**
     * Find user by email.
     */
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }
    
    /**
     * Find all users.
     */
    public List<User> findAll() {
        return userRepository.findAll();
    }
    
    /**
     * Find all students.
     */
    public List<User> findAllStudents() {
        return userRepository.findByRole(Role.ROLE_STUDENT);
    }
    
    /**
     * Find all admins.
     */
    public List<User> findAllAdmins() {
        return userRepository.findByRole(Role.ROLE_ADMIN);
    }
    
    /**
     * Create a new user.
     */
    public User createUser(String firstName, String lastName, String email, 
                          String rawPassword, Set<Role> roles) {
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists: " + email);
        }
        
        User user = new User(firstName, lastName, email, passwordEncoder.encode(rawPassword));
        user.setRoles(roles);
        return userRepository.save(user);
    }
    
    /**
     * Create a new student.
     */
    public User createStudent(String firstName, String lastName, String email, String rawPassword) {
        return createUser(firstName, lastName, email, rawPassword, Set.of(Role.ROLE_STUDENT));
    }
    
    /**
     * Create a new admin.
     */
    public User createAdmin(String firstName, String lastName, String email, String rawPassword) {
        return createUser(firstName, lastName, email, rawPassword, Set.of(Role.ROLE_ADMIN));
    }
    
    /**
     * Update user details.
     */
    public User updateUser(Long id, String firstName, String lastName, String email) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        
        if (!user.getEmail().equals(email) && userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists: " + email);
        }
        
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setUpdatedAt(LocalDateTime.now());
        
        return userRepository.save(user);
    }
    
    /**
     * Update user password.
     */
    public void updatePassword(Long id, String rawPassword) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }
    
    /**
     * Enable or disable user.
     */
    public void setEnabled(Long id, boolean enabled) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        
        user.setEnabled(enabled);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }
    
    /**
     * Record user login.
     */
    public void recordLogin(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            user.setLastLogin(LocalDateTime.now());
            userRepository.save(user);
        });
    }
    
    /**
     * Save a user.
     */
    public User save(User user) {
        user.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }
    
    /**
     * Delete user.
     */
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }
    
    /**
     * Check if email exists.
     */
    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }
}
