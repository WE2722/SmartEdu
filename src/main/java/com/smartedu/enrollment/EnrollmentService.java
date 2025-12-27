package com.smartedu.enrollment;

import com.smartedu.auth.User;
import com.smartedu.course.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service for managing enrollments.
 */
@Service
@Transactional(readOnly = true)
public class EnrollmentService {
    
    private final EnrollmentRepository enrollmentRepository;
    
    public EnrollmentService(EnrollmentRepository enrollmentRepository) {
        this.enrollmentRepository = enrollmentRepository;
    }
    
    /**
     * Find enrollment by ID.
     */
    public Optional<Enrollment> findById(Long id) {
        return enrollmentRepository.findById(id);
    }
    
    /**
     * Find all enrollments by student.
     */
    public List<Enrollment> findByStudentId(Long studentId) {
        return enrollmentRepository.findByStudentId(studentId);
    }
    
    /**
     * Find all enrollments by student with course eagerly loaded.
     */
    public List<Enrollment> findByStudentIdWithCourse(Long studentId) {
        return enrollmentRepository.findByStudentIdWithCourse(studentId);
    }
    
    /**
     * Find all active enrollments by student.
     */
    public List<Enrollment> findActiveByStudentId(Long studentId) {
        return enrollmentRepository.findByStudentIdAndStatus(studentId, EnrollmentStatus.ACTIVE);
    }
    
    /**
     * Find all active enrollments by student with course eagerly loaded.
     */
    public List<Enrollment> findActiveByStudentIdWithCourse(Long studentId) {
        return enrollmentRepository.findByStudentIdAndStatusWithCourse(studentId, EnrollmentStatus.ACTIVE);
    }
    
    /**
     * Find all enrollments by course.
     */
    public List<Enrollment> findByCourseId(Long courseId) {
        return enrollmentRepository.findByCourseId(courseId);
    }
    
    /**
     * Find enrollments by course with pagination.
     */
    public Page<Enrollment> findByCourseId(Long courseId, Pageable pageable) {
        return enrollmentRepository.findByCourseId(courseId, pageable);
    }
    
    /**
     * Find enrollment by student and course.
     */
    public Optional<Enrollment> findByStudentAndCourse(Long studentId, Long courseId) {
        return enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId);
    }
    
    /**
     * Check if student is actively enrolled in course.
     */
    public boolean isEnrolled(Long studentId, Long courseId) {
        return enrollmentRepository.existsByStudentIdAndCourseIdAndStatus(studentId, courseId, EnrollmentStatus.ACTIVE);
    }
    
    /**
     * Find all enrollments.
     */
    public List<Enrollment> findAll() {
        return enrollmentRepository.findAllWithStudentAndCourse();
    }
    
    /**
     * Find all enrollments with pagination.
     */
    public Page<Enrollment> findAll(Pageable pageable) {
        return enrollmentRepository.findAll(pageable);
    }
    
    /**
     * Search enrollments.
     */
    public Page<Enrollment> search(String query, Pageable pageable) {
        return enrollmentRepository.search(query, pageable);
    }
    
    /**
     * Enroll a student in a course.
     */
    @Transactional
    public Enrollment enroll(User student, Course course) {
        // Check if already enrolled
        Optional<Enrollment> existing = enrollmentRepository.findByStudentIdAndCourseId(
                student.getId(), course.getId());
        
        if (existing.isPresent()) {
            Enrollment e = existing.get();
            if (e.getStatus() == EnrollmentStatus.ACTIVE || e.getStatus() == EnrollmentStatus.PENDING) {
                throw new IllegalStateException("Student is already enrolled in this course");
            }
            // Reactivate cancelled enrollment
            e.setStatus(EnrollmentStatus.ACTIVE);
            e.setEnrolledAt(LocalDateTime.now());
            return enrollmentRepository.save(e);
        }
        
        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setProgress(0);
        
        return enrollmentRepository.save(enrollment);
    }
    
    /**
     * Update enrollment status.
     */
    @Transactional
    public Enrollment updateStatus(Long id, EnrollmentStatus status) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + id));
        
        enrollment.setStatus(status);
        
        if (status == EnrollmentStatus.COMPLETED) {
            enrollment.setCompletedAt(LocalDateTime.now());
            enrollment.setProgress(100);
        }
        
        return enrollmentRepository.save(enrollment);
    }
    
    /**
     * Update enrollment progress.
     */
    @Transactional
    public Enrollment updateProgress(Long id, int progress) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + id));
        
        enrollment.setProgress(Math.min(100, Math.max(0, progress)));
        
        if (enrollment.getProgress() == 100 && enrollment.getStatus() == EnrollmentStatus.ACTIVE) {
            enrollment.setStatus(EnrollmentStatus.COMPLETED);
            enrollment.setCompletedAt(LocalDateTime.now());
        }
        
        return enrollmentRepository.save(enrollment);
    }
    
    /**
     * Save enrollment.
     */
    @Transactional
    public Enrollment save(Enrollment enrollment) {
        return enrollmentRepository.save(enrollment);
    }
    
    /**
     * Delete enrollment.
     */
    @Transactional
    public void delete(Long id) {
        enrollmentRepository.deleteById(id);
    }
    
    /**
     * Count all enrollments.
     */
    public long count() {
        return enrollmentRepository.count();
    }
    
    /**
     * Count enrollments by course.
     */
    public long countByCourseId(Long courseId) {
        return enrollmentRepository.countByCourseId(courseId);
    }
    
    /**
     * Count active enrollments by course.
     */
    public long countActiveByCourseId(Long courseId) {
        return enrollmentRepository.countByCourseIdAndStatus(courseId, EnrollmentStatus.ACTIVE);
    }
    
    /**
     * Count enrollments by student.
     */
    public long countByStudentId(Long studentId) {
        return enrollmentRepository.countByStudentId(studentId);
    }
    
    /**
     * Count enrollments by status.
     */
    public long countByStatus(EnrollmentStatus status) {
        return enrollmentRepository.countByStatus(status);
    }
}
