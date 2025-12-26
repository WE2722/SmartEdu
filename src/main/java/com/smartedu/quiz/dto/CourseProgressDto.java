package com.smartedu.quiz.dto;

import com.smartedu.course.Course;
import com.smartedu.quiz.Difficulty;

/**
 * DTO for displaying student progress in a specific course.
 */
public record CourseProgressDto(
    Course course,
    int quizzesTaken,
    Double averageScore,
    Double passRate,
    Difficulty currentLevel
) {
    /**
     * Create an empty progress record for a course.
     */
    public static CourseProgressDto empty(Course course) {
        return new CourseProgressDto(course, 0, null, null, Difficulty.MEDIUM);
    }
}
