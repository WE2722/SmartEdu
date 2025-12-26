package com.smartedu.quiz;

import com.smartedu.auth.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service for managing quiz attempts.
 */
@Service
@Transactional(readOnly = true)
public class QuizAttemptService {
    
    private final QuizAttemptRepository quizAttemptRepository;
    
    public QuizAttemptService(QuizAttemptRepository quizAttemptRepository) {
        this.quizAttemptRepository = quizAttemptRepository;
    }
    
    /**
     * Find attempt by ID.
     */
    public Optional<QuizAttempt> findById(Long id) {
        return quizAttemptRepository.findById(id);
    }
    
    /**
     * Find all attempts by student.
     */
    public List<QuizAttempt> findByStudentId(Long studentId) {
        return quizAttemptRepository.findByStudentIdOrderByStartedAtDesc(studentId);
    }
    
    /**
     * Find all attempts by student for a specific quiz.
     */
    public List<QuizAttempt> findByStudentIdAndQuizId(Long studentId, Long quizId) {
        return quizAttemptRepository.findByStudentIdAndQuizId(studentId, quizId);
    }
    
    /**
     * Find attempts by student and course.
     */
    public List<QuizAttempt> findByStudentIdAndCourseId(Long studentId, Long courseId) {
        return quizAttemptRepository.findByStudentIdAndCourseId(studentId, courseId);
    }
    
    /**
     * Find in-progress attempts by student.
     */
    public List<QuizAttempt> findInProgressByStudentId(Long studentId) {
        return quizAttemptRepository.findByStudentIdAndCompletedAtIsNull(studentId);
    }
    
    /**
     * Find completed attempts by student.
     */
    public List<QuizAttempt> findCompletedByStudentId(Long studentId) {
        return quizAttemptRepository.findByStudentIdAndCompletedAtIsNotNullOrderByCompletedAtDesc(studentId);
    }
    
    /**
     * Find recent completed attempts.
     */
    public List<QuizAttempt> findRecentCompleted(Long studentId, int limit) {
        return quizAttemptRepository.findRecentCompletedByStudentId(studentId).stream()
                .limit(limit)
                .toList();
    }
    
    /**
     * Count attempts by student.
     */
    public long countByStudentId(Long studentId) {
        return quizAttemptRepository.countByStudentId(studentId);
    }
    
    /**
     * Count completed attempts by student.
     */
    public long countCompletedByStudentId(Long studentId) {
        return quizAttemptRepository.countByStudentIdAndCompletedAtIsNotNull(studentId);
    }
    
    /**
     * Count attempts by course.
     */
    public long countByCourseId(Long courseId) {
        return quizAttemptRepository.countByCourseId(courseId);
    }
    
    /**
     * Start a new quiz attempt.
     */
    @Transactional
    public QuizAttempt startAttempt(Quiz quiz, User student, Difficulty difficulty) {
        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setStudent(student);
        attempt.setDifficulty(difficulty);
        attempt.setStartedAt(LocalDateTime.now());
        attempt.setMaxScore(quiz.getQuestions().size());
        attempt.setScore(0);
        return quizAttemptRepository.save(attempt);
    }
    
    /**
     * Complete a quiz attempt with the given score.
     */
    @Transactional
    public QuizAttempt completeAttempt(Long attemptId, int score) {
        QuizAttempt attempt = quizAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found: " + attemptId));
        
        attempt.setScore(score);
        attempt.setCompletedAt(LocalDateTime.now());
        return quizAttemptRepository.save(attempt);
    }
    
    /**
     * Save attempt.
     */
    @Transactional
    public QuizAttempt save(QuizAttempt attempt) {
        return quizAttemptRepository.save(attempt);
    }
    
    /**
     * Delete attempt.
     */
    @Transactional
    public void delete(Long id) {
        quizAttemptRepository.deleteById(id);
    }
    
    /**
     * Count all attempts.
     */
    public long count() {
        return quizAttemptRepository.count();
    }
}
