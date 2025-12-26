package com.smartedu.quiz;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for Question entity operations.
 */
@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {
    
    /**
     * Find questions by quiz.
     */
    List<Question> findByQuizIdOrderByOrderIndex(Long quizId);
    
    /**
     * Count questions by quiz.
     */
    long countByQuizId(Long quizId);
    
    /**
     * Delete questions by quiz.
     */
    void deleteByQuizId(Long quizId);
}
