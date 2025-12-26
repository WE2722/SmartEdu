package com.smartedu.quiz.dto;

/**
 * DTO for displaying statistics by difficulty level.
 */
public record DifficultyStatsDto(
    int attempts,
    Double averageScore,
    Double passRate
) {
    /**
     * Create empty stats.
     */
    public static DifficultyStatsDto empty() {
        return new DifficultyStatsDto(0, null, null);
    }
}
