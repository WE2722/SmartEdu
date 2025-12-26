package com.smartedu.quiz;

import com.smartedu.auth.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Quiz attempt entity representing a student's attempt at a quiz.
 */
@Entity
@Table(name = "quiz_attempts")
public class QuizAttempt {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttemptStatus status = AttemptStatus.IN_PROGRESS;
    
    @Column(name = "score")
    private Integer score;
    
    @Column(name = "max_score")
    private Integer maxScore;
    
    @Column(name = "percentage")
    private Double percentage;
    
    @Column(name = "passed")
    private Boolean passed;
    
    @Column(name = "started_at")
    private LocalDateTime startedAt;
    
    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;
    
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty")
    private Difficulty difficulty;
    
    @Column(name = "time_spent_seconds")
    private Integer timeSpentSeconds;
    
    @Column(name = "current_question_index")
    private Integer currentQuestionIndex = 0;
    
    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex")
    private List<QuestionAnswer> answers = new ArrayList<>();
    
    // Constructors
    public QuizAttempt() {
        this.startedAt = LocalDateTime.now();
    }
    
    public QuizAttempt(Quiz quiz, User student) {
        this();
        this.quiz = quiz;
        this.student = student;
        this.maxScore = quiz.getQuestions() != null ? quiz.getQuestions().size() : 0;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Quiz getQuiz() {
        return quiz;
    }
    
    public void setQuiz(Quiz quiz) {
        this.quiz = quiz;
    }
    
    public User getStudent() {
        return student;
    }
    
    public void setStudent(User student) {
        this.student = student;
    }
    
    public AttemptStatus getStatus() {
        return status;
    }
    
    public void setStatus(AttemptStatus status) {
        this.status = status;
    }
    
    public Integer getScore() {
        return score;
    }
    
    public void setScore(Integer score) {
        this.score = score;
    }
    
    public Integer getMaxScore() {
        return maxScore;
    }
    
    public void setMaxScore(Integer maxScore) {
        this.maxScore = maxScore;
    }
    
    public Double getPercentage() {
        return percentage;
    }
    
    public void setPercentage(Double percentage) {
        this.percentage = percentage;
    }
    
    public Boolean getPassed() {
        return passed;
    }
    
    public void setPassed(Boolean passed) {
        this.passed = passed;
    }
    
    public LocalDateTime getStartedAt() {
        return startedAt;
    }
    
    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }
    
    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }
    
    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }
    
    public Integer getTimeSpentSeconds() {
        return timeSpentSeconds;
    }
    
    public void setTimeSpentSeconds(Integer timeSpentSeconds) {
        this.timeSpentSeconds = timeSpentSeconds;
    }
    
    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
    
    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
    
    public Difficulty getDifficulty() {
        return difficulty;
    }
    
    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }
    
    public Integer getCurrentQuestionIndex() {
        return currentQuestionIndex;
    }
    
    public void setCurrentQuestionIndex(Integer currentQuestionIndex) {
        this.currentQuestionIndex = currentQuestionIndex;
    }
    
    public List<QuestionAnswer> getAnswers() {
        return answers;
    }
    
    public void setAnswers(List<QuestionAnswer> answers) {
        this.answers = answers;
    }
    
    /**
     * Calculate and set the score.
     */
    public void calculateScore() {
        if (answers == null || answers.isEmpty()) {
            this.score = 0;
            this.percentage = 0.0;
            this.passed = false;
            return;
        }
        
        int correct = (int) answers.stream().filter(QuestionAnswer::isCorrect).count();
        this.score = correct;
        this.percentage = maxScore > 0 ? (correct * 100.0 / maxScore) : 0.0;
        this.passed = quiz != null && this.percentage >= quiz.getPassingScore();
    }
    
    /**
     * Complete the attempt.
     */
    public void complete() {
        this.status = AttemptStatus.COMPLETED;
        this.submittedAt = LocalDateTime.now();
        if (this.startedAt != null) {
            this.timeSpentSeconds = (int) java.time.Duration.between(startedAt, submittedAt).getSeconds();
        }
        calculateScore();
    }
    
    @Override
    public String toString() {
        return "QuizAttempt{" +
                "id=" + id +
                ", quizId=" + (quiz != null ? quiz.getId() : null) +
                ", studentId=" + (student != null ? student.getId() : null) +
                ", status=" + status +
                ", score=" + score +
                '}';
    }
}
