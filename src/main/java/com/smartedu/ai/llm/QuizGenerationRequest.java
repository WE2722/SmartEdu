package com.smartedu.ai.llm;

import com.smartedu.quiz.Difficulty;

/**
 * DTO for quiz generation request.
 */
public record QuizGenerationRequest(
    Long courseId,
    String topic,
    Difficulty difficulty,
    Integer questionCount
) {
    public QuizGenerationRequest {
        if (difficulty == null) {
            difficulty = Difficulty.MEDIUM;
        }
        if (questionCount == null || questionCount <= 0) {
            questionCount = 5;
        }
        if (questionCount > 20) {
            questionCount = 20;
        }
    }
}
