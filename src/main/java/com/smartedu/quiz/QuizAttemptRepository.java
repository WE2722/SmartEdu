package com.smartedu.quiz;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for QuizAttempt entity operations.
 */
@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    
    /**
     * Find attempt by ID with quiz, questions, and course eagerly loaded.
     */
    @Query("SELECT a FROM QuizAttempt a " +
           "JOIN FETCH a.quiz q " +
           "JOIN FETCH q.course " +
           "LEFT JOIN FETCH q.questions " +
           "WHERE a.id = :id")
    Optional<QuizAttempt> findByIdWithQuizAndQuestions(@Param("id") Long id);
    
    /**
     * Find all attempts by a student.
     */
    List<QuizAttempt> findByStudentId(Long studentId);
    
    /**
     * Find all attempts by a student with quiz and course eagerly loaded.
     */
    @Query("SELECT a FROM QuizAttempt a JOIN FETCH a.quiz q JOIN FETCH q.course WHERE a.student.id = :studentId ORDER BY a.startedAt DESC")
    List<QuizAttempt> findByStudentIdWithQuizAndCourse(@Param("studentId") Long studentId);
    
    /**
     * Find all attempts by a student ordered by start time descending.
     */
    List<QuizAttempt> findByStudentIdOrderByStartedAtDesc(Long studentId);
    
    /**
     * Find all attempts by a student for a specific quiz.
     */
    List<QuizAttempt> findByStudentIdAndQuizId(Long studentId, Long quizId);
    
    /**
     * Find attempts by student and course with quiz eagerly loaded.
     */
    @Query("SELECT a FROM QuizAttempt a JOIN FETCH a.quiz WHERE a.student.id = :studentId AND a.quiz.course.id = :courseId ORDER BY a.startedAt DESC")
    List<QuizAttempt> findByStudentIdAndCourseId(@Param("studentId") Long studentId, @Param("courseId") Long courseId);
    
    /**
     * Find in-progress attempts by student (not completed) with quiz and course eagerly loaded.
     */
    @Query("SELECT a FROM QuizAttempt a JOIN FETCH a.quiz q JOIN FETCH q.course WHERE a.student.id = :studentId AND a.completedAt IS NULL")
    List<QuizAttempt> findByStudentIdAndCompletedAtIsNull(@Param("studentId") Long studentId);
    
    /**
     * Find completed attempts by student with quiz and course eagerly loaded.
     */
    @Query("SELECT a FROM QuizAttempt a JOIN FETCH a.quiz q JOIN FETCH q.course WHERE a.student.id = :studentId AND a.completedAt IS NOT NULL ORDER BY a.completedAt DESC")
    List<QuizAttempt> findByStudentIdAndCompletedAtIsNotNullOrderByCompletedAtDesc(@Param("studentId") Long studentId);
    
    /**
     * Count attempts by student.
     */
    long countByStudentId(Long studentId);
    
    /**
     * Count completed attempts by student.
     */
    long countByStudentIdAndCompletedAtIsNotNull(Long studentId);
    
    /**
     * Count attempts by quiz.
     */
    long countByQuizId(Long quizId);
    
    /**
     * Count attempts by course.
     */
    @Query("SELECT COUNT(a) FROM QuizAttempt a WHERE a.quiz.course.id = :courseId")
    long countByCourseId(@Param("courseId") Long courseId);
    
    /**
     * Delete all attempts for quizzes in a course.
     */
    @Modifying
    @Query("DELETE FROM QuizAttempt a WHERE a.quiz.course.id = :courseId")
    void deleteByCourseId(@Param("courseId") Long courseId);
    
    /**
     * Delete all question answers for quizzes in a course.
     */
    @Modifying
    @Query("DELETE FROM QuestionAnswer qa WHERE qa.attempt.quiz.course.id = :courseId")
    void deleteAnswersByCourseId(@Param("courseId") Long courseId);
    
    /**
     * Find recent completed attempts with quiz and course eagerly loaded.
     */
    @Query("SELECT a FROM QuizAttempt a JOIN FETCH a.quiz q JOIN FETCH q.course WHERE a.student.id = :studentId AND a.completedAt IS NOT NULL ORDER BY a.completedAt DESC")
    List<QuizAttempt> findRecentCompletedByStudentId(@Param("studentId") Long studentId);
}
