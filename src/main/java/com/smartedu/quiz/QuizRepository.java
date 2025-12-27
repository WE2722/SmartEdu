package com.smartedu.quiz;

import com.smartedu.course.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Quiz entity operations.
 */
@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long> {
    
    /**
     * Find quiz by ID with questions eagerly loaded.
     */
    @Query("SELECT q FROM Quiz q LEFT JOIN FETCH q.questions LEFT JOIN FETCH q.course WHERE q.id = :id")
    Optional<Quiz> findByIdWithQuestions(@Param("id") Long id);
    
    /**
     * Find quizzes by course with questions eagerly loaded.
     */
    @Query("SELECT DISTINCT q FROM Quiz q LEFT JOIN FETCH q.questions WHERE q.course.id = :courseId ORDER BY q.createdAt DESC")
    List<Quiz> findByCourseIdWithQuestions(@Param("courseId") Long courseId);
    
    /**
     * Find quizzes by course.
     */
    List<Quiz> findByCourseOrderByCreatedAtDesc(Course course);
    
    /**
     * Find quizzes by course ID.
     */
    List<Quiz> findByCourseId(Long courseId);
    
    /**
     * Find active quizzes by course.
     */
    List<Quiz> findByCourseIdAndActiveTrue(Long courseId);
    
    /**
     * Count quizzes by course.
     */
    long countByCourseId(Long courseId);
    
    /**
     * Count active quizzes by course.
     */
    long countByCourseIdAndActiveTrue(Long courseId);
    
    /**
     * Find quizzes by difficulty.
     */
    List<Quiz> findByDifficulty(Difficulty difficulty);
    
    /**
     * Find quizzes by course and difficulty.
     */
    List<Quiz> findByCourseIdAndDifficulty(Long courseId, Difficulty difficulty);
    
    /**
     * Delete all quizzes for a course.
     */
    void deleteByCourseId(Long courseId);
    
    /**
     * Delete all questions for quizzes in a course.
     */
    @Modifying
    @Query("DELETE FROM Question q WHERE q.quiz.course.id = :courseId")
    void deleteQuestionsByCourseId(@Param("courseId") Long courseId);
}
