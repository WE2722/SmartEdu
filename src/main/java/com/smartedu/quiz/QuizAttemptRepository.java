package com.smartedu.quiz;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for QuizAttempt entity operations.
 */
@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    
    /**
     * Find all attempts by a student.
     */
    List<QuizAttempt> findByStudentId(Long studentId);
    
    /**
     * Find all attempts by a student ordered by start time descending.
     */
    List<QuizAttempt> findByStudentIdOrderByStartedAtDesc(Long studentId);
    
    /**
     * Find all attempts by a student for a specific quiz.
     */
    List<QuizAttempt> findByStudentIdAndQuizId(Long studentId, Long quizId);
    
    /**
     * Find attempts by student and course.
     */
    @Query("SELECT a FROM QuizAttempt a WHERE a.student.id = :studentId AND a.quiz.course.id = :courseId ORDER BY a.startedAt DESC")
    List<QuizAttempt> findByStudentIdAndCourseId(@Param("studentId") Long studentId, @Param("courseId") Long courseId);
    
    /**
     * Find in-progress attempts by student (not completed).
     */
    List<QuizAttempt> findByStudentIdAndCompletedAtIsNull(Long studentId);
    
    /**
     * Find completed attempts by student.
     */
    List<QuizAttempt> findByStudentIdAndCompletedAtIsNotNullOrderByCompletedAtDesc(Long studentId);
    
    /**
     * Count attempts by student.
     */
    long countByStudentId(Long studentId);
    
    /**
     * Count completed attempts by student.
     */
    long countByStudentIdAndCompletedAtIsNotNull(Long studentId);
    
    /**
     * Count attempts by course.
     */
    @Query("SELECT COUNT(a) FROM QuizAttempt a WHERE a.quiz.course.id = :courseId")
    long countByCourseId(@Param("courseId") Long courseId);
    
    /**
     * Find recent completed attempts with limit.
     */
    @Query("SELECT a FROM QuizAttempt a WHERE a.student.id = :studentId AND a.completedAt IS NOT NULL ORDER BY a.completedAt DESC")
    List<QuizAttempt> findRecentCompletedByStudentId(@Param("studentId") Long studentId);
}
