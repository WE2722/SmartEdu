package com.smartedu.quiz.dto;

import com.smartedu.quiz.Difficulty;

/**
 * DTO for quiz generation form submission.
 */
public record QuizGenerationRequest(
    Long courseId,
    Difficulty difficulty,
    int questionCount
) {
    /**
     * Constructor with defaults.
     */
    public QuizGenerationRequest {
        if (difficulty == null) {
            difficulty = Difficulty.MEDIUM;
        }
        if (questionCount <= 0) {
            questionCount = 5;
        }
    }
}
