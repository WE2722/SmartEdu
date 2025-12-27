package com.smartedu.enrollment;

import com.smartedu.auth.User;
import com.smartedu.course.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Enrollment entity operations.
 */
@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    
    /**
     * Find all enrollments by student.
     */
    List<Enrollment> findByStudentId(Long studentId);
    
    /**
     * Find all enrollments by student with course eagerly loaded.
     */
    @Query("SELECT e FROM Enrollment e JOIN FETCH e.course WHERE e.student.id = :studentId")
    List<Enrollment> findByStudentIdWithCourse(@Param("studentId") Long studentId);
    
    /**
     * Find all enrollments by student with status and course eagerly loaded.
     */
    @Query("SELECT e FROM Enrollment e JOIN FETCH e.course WHERE e.student.id = :studentId AND e.status = :status")
    List<Enrollment> findByStudentIdAndStatusWithCourse(@Param("studentId") Long studentId, @Param("status") EnrollmentStatus status);
    
    /**
     * Find all enrollments by student with status.
     */
    List<Enrollment> findByStudentIdAndStatus(Long studentId, EnrollmentStatus status);
    
    /**
     * Find all enrollments by course.
     */
    List<Enrollment> findByCourseId(Long courseId);
    
    /**
     * Find enrollments by course with pagination.
     */
    Page<Enrollment> findByCourseId(Long courseId, Pageable pageable);
    
    /**
     * Find enrollment by student and course.
     */
    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);
    
    /**
     * Check if student is enrolled in course (active).
     */
    boolean existsByStudentIdAndCourseIdAndStatus(Long studentId, Long courseId, EnrollmentStatus status);
    
    /**
     * Count enrollments by course.
     */
    long countByCourseId(Long courseId);
    
    /**
     * Count enrollments by course and status.
     */
    long countByCourseIdAndStatus(Long courseId, EnrollmentStatus status);
    
    /**
     * Count enrollments by student.
     */
    long countByStudentId(Long studentId);
    
    /**
     * Count enrollments by status.
     */
    long countByStatus(EnrollmentStatus status);
    
    /**
     * Find all enrollments with student and course eagerly loaded.
     */
    @Query("SELECT e FROM Enrollment e JOIN FETCH e.student JOIN FETCH e.course ORDER BY e.enrolledAt DESC")
    List<Enrollment> findAllWithStudentAndCourse();
    
    /**
     * Find all enrollments with pagination.
     */
    Page<Enrollment> findAll(Pageable pageable);
    
    /**
     * Search enrollments.
     */
    @Query("SELECT e FROM Enrollment e WHERE " +
           "LOWER(e.student.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(e.student.lastName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(e.student.email) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(e.course.code) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(e.course.title) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Enrollment> search(@Param("query") String query, Pageable pageable);
    
    /**
     * Delete all enrollments for a course.
     */
    void deleteByCourseId(Long courseId);
}
