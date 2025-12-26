package com.smartedu.quiz;

import com.smartedu.course.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for Quiz entity operations.
 */
@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long> {
    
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
}
