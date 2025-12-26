package com.smartedu.quiz;

import jakarta.persistence.*;

/**
 * Question answer entity representing a student's answer to a question.
 */
@Entity
@Table(name = "question_answers")
public class QuestionAnswer {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id", nullable = false)
    private QuizAttempt attempt;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;
    
    @Column(name = "order_index")
    private Integer orderIndex;
    
    @Column(name = "selected_option")
    private Integer selectedOption;
    
    @Column(name = "text_answer", columnDefinition = "TEXT")
    private String textAnswer;
    
    @Column(name = "is_correct")
    private boolean correct;
    
    @Column(name = "time_spent_seconds")
    private Integer timeSpentSeconds;
    
    // Constructors
    public QuestionAnswer() {
    }
    
    public QuestionAnswer(QuizAttempt attempt, Question question, int orderIndex) {
        this.attempt = attempt;
        this.question = question;
        this.orderIndex = orderIndex;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public QuizAttempt getAttempt() {
        return attempt;
    }
    
    public void setAttempt(QuizAttempt attempt) {
        this.attempt = attempt;
    }
    
    public Question getQuestion() {
        return question;
    }
    
    public void setQuestion(Question question) {
        this.question = question;
    }
    
    public Integer getOrderIndex() {
        return orderIndex;
    }
    
    public void setOrderIndex(Integer orderIndex) {
        this.orderIndex = orderIndex;
    }
    
    public Integer getSelectedOption() {
        return selectedOption;
    }
    
    public void setSelectedOption(Integer selectedOption) {
        this.selectedOption = selectedOption;
        if (question != null && selectedOption != null) {
            this.correct = selectedOption.equals(question.getCorrectOption());
        }
    }
    
    public String getTextAnswer() {
        return textAnswer;
    }
    
    public void setTextAnswer(String textAnswer) {
        this.textAnswer = textAnswer;
    }
    
    public boolean isCorrect() {
        return correct;
    }
    
    public void setCorrect(boolean correct) {
        this.correct = correct;
    }
    
    public Integer getTimeSpentSeconds() {
        return timeSpentSeconds;
    }
    
    public void setTimeSpentSeconds(Integer timeSpentSeconds) {
        this.timeSpentSeconds = timeSpentSeconds;
    }
    
    @Override
    public String toString() {
        return "QuestionAnswer{" +
                "id=" + id +
                ", questionId=" + (question != null ? question.getId() : null) +
                ", selectedOption=" + selectedOption +
                ", correct=" + correct +
                '}';
    }
}
