package com.smartedu.course;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Course entity operations.
 */
@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {
    
    /**
     * Find course by code.
     */
    Optional<Course> findByCode(String code);
    
    /**
     * Check if code exists.
     */
    boolean existsByCode(String code);
    
    /**
     * Find all active courses.
     */
    List<Course> findByActiveTrue();
    
    /**
     * Find all active courses with pagination.
     */
    Page<Course> findByActiveTrue(Pageable pageable);
    
    /**
     * Search courses by title or code (active only).
     */
    @Query("SELECT c FROM Course c WHERE c.active = true AND " +
           "(LOWER(c.title) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.code) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.description) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Course> searchActive(@Param("query") String query, Pageable pageable);
    
    /**
     * Search all courses by title or code.
     */
    @Query("SELECT c FROM Course c WHERE " +
           "LOWER(c.title) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.code) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.description) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Course> search(@Param("query") String query, Pageable pageable);
    
    /**
     * Find indexed courses (ready for RAG).
     */
    List<Course> findByIndexedTrue();
    
    /**
     * Find non-indexed courses (needing RAG indexing).
     */
    List<Course> findByIndexedFalse();
    
    /**
     * Count active courses.
     */
    long countByActiveTrue();
    
    /**
     * Count indexed courses.
     */
    long countByIndexedTrue();
}
