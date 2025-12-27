package com.smartedu.course;

import com.smartedu.ai.rag.DocumentChunkRepository;
import com.smartedu.enrollment.EnrollmentRepository;
import com.smartedu.quiz.QuizAttemptRepository;
import com.smartedu.quiz.QuizRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service for managing courses.
 */
@Service
@Transactional(readOnly = true)
public class CourseService {
    
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final DocumentChunkRepository documentChunkRepository;
    
    public CourseService(CourseRepository courseRepository,
                         EnrollmentRepository enrollmentRepository,
                         QuizRepository quizRepository,
                         QuizAttemptRepository quizAttemptRepository,
                         DocumentChunkRepository documentChunkRepository) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.quizRepository = quizRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.documentChunkRepository = documentChunkRepository;
    }
    
    /**
     * Find course by ID.
     */
    public Optional<Course> findById(Long id) {
        return courseRepository.findById(id);
    }
    
    /**
     * Find course by code.
     */
    public Optional<Course> findByCode(String code) {
        return courseRepository.findByCode(code);
    }
    
    /**
     * Check if code exists.
     */
    public boolean existsByCode(String code) {
        return courseRepository.existsByCode(code);
    }
    
    /**
     * Find all courses.
     */
    public List<Course> findAll() {
        return courseRepository.findAll();
    }
    
    /**
     * Find all courses with pagination.
     */
    public Page<Course> findAll(Pageable pageable) {
        return courseRepository.findAll(pageable);
    }
    
    /**
     * Find all active courses.
     */
    public List<Course> findAllActive() {
        return courseRepository.findByActiveTrue();
    }
    
    /**
     * Find all active courses with pagination.
     */
    public Page<Course> findAllActive(Pageable pageable) {
        return courseRepository.findByActiveTrue(pageable);
    }
    
    /**
     * Search active courses.
     */
    public Page<Course> searchActive(String query, Pageable pageable) {
        return courseRepository.searchActive(query, pageable);
    }
    
    /**
     * Search all courses.
     */
    public Page<Course> search(String query, Pageable pageable) {
        return courseRepository.search(query, pageable);
    }
    
    /**
     * Find indexed courses (ready for RAG).
     */
    public List<Course> findIndexed() {
        return courseRepository.findByIndexedTrue();
    }
    
    /**
     * Find all indexed courses (alias for findIndexed).
     */
    public List<Course> findAllIndexed() {
        return courseRepository.findByIndexedTrue();
    }
    
    /**
     * Find all not indexed courses.
     */
    public List<Course> findAllNotIndexed() {
        return courseRepository.findByIndexedFalse();
    }
    
    /**
     * Save a course.
     */
    @Transactional
    public Course save(Course course) {
        if (course.getCreatedAt() == null) {
            course.setCreatedAt(LocalDateTime.now());
        }
        course.setUpdatedAt(LocalDateTime.now());
        return courseRepository.save(course);
    }
    
    /**
     * Create a new course.
     */
    @Transactional
    public Course create(String code, String title, String description) {
        if (existsByCode(code)) {
            throw new IllegalArgumentException("Course code already exists: " + code);
        }
        
        Course course = new Course();
        course.setCode(code);
        course.setTitle(title);
        course.setDescription(description);
        course.setActive(true);
        course.setIndexed(false);
        course.setCreatedAt(LocalDateTime.now());
        course.setUpdatedAt(LocalDateTime.now());
        
        return courseRepository.save(course);
    }
    
    /**
     * Update course content.
     */
    @Transactional
    public Course updateContent(Long id, String content) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + id));
        
        course.setContent(content);
        course.setUpdatedAt(LocalDateTime.now());
        course.setIndexed(false); // Content changed, needs re-indexing
        
        return courseRepository.save(course);
    }
    
    /**
     * Mark course as indexed.
     */
    @Transactional
    public Course markAsIndexed(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + id));
        
        course.setIndexed(true);
        course.setUpdatedAt(LocalDateTime.now());
        
        return courseRepository.save(course);
    }
    
    /**
     * Toggle course active status.
     */
    @Transactional
    public Course toggleActive(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + id));
        
        course.setActive(!course.isActive());
        course.setUpdatedAt(LocalDateTime.now());
        
        return courseRepository.save(course);
    }
    
    /**
     * Delete a course and all related data (enrollments, quizzes, document chunks).
     */
    @Transactional
    public void delete(Long id) {
        // Delete document chunks (RAG data)
        documentChunkRepository.deleteByCourseId(id);
        
        // Delete question answers for all quiz attempts in this course
        // Need to do this first because of foreign key constraints
        quizAttemptRepository.deleteAnswersByCourseId(id);
        
        // Delete quiz attempts for all quizzes in this course
        quizAttemptRepository.deleteByCourseId(id);
        
        // Delete questions for all quizzes in this course
        quizRepository.deleteQuestionsByCourseId(id);
        
        // Delete quizzes
        quizRepository.deleteByCourseId(id);
        
        // Delete enrollments
        enrollmentRepository.deleteByCourseId(id);
        
        // Finally delete the course
        courseRepository.deleteById(id);
    }
    
    /**
     * Count all courses.
     */
    public long count() {
        return courseRepository.count();
    }
    
    /**
     * Count active courses.
     */
    public long countActive() {
        return courseRepository.countByActiveTrue();
    }
    
    /**
     * Count indexed courses.
     */
    public long countIndexed() {
        return courseRepository.countByIndexedTrue();
    }
}
