package com.smartedu.student;

import com.smartedu.auth.User;
import com.smartedu.auth.UserService;
import com.smartedu.course.Course;
import com.smartedu.course.CourseService;
import com.smartedu.enrollment.Enrollment;
import com.smartedu.enrollment.EnrollmentService;
import com.smartedu.enrollment.EnrollmentStatus;
import com.smartedu.quiz.*;
import com.smartedu.quiz.dto.CourseProgressDto;
import com.smartedu.quiz.dto.DifficultyStatsDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for handling student progress tracking and statistics.
 */
@Service
@Transactional(readOnly = true)
public class StudentProgressService {
    
    private final UserService userService;
    private final EnrollmentService enrollmentService;
    private final QuizAttemptService quizAttemptService;
    private final CourseService courseService;
    
    public StudentProgressService(UserService userService, 
                                  EnrollmentService enrollmentService,
                                  QuizAttemptService quizAttemptService,
                                  CourseService courseService) {
        this.userService = userService;
        this.enrollmentService = enrollmentService;
        this.quizAttemptService = quizAttemptService;
        this.courseService = courseService;
    }
    
    /**
     * Get overall progress statistics for a student.
     */
    public StudentOverallProgress getOverallProgress(Long studentId) {
        List<Enrollment> enrollments = enrollmentService.findByStudentIdWithCourse(studentId);
        List<QuizAttempt> attempts = quizAttemptService.findByStudentIdWithQuizAndCourse(studentId);
        
        int enrolledCoursesCount = (int) enrollments.stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .count();
        
        List<QuizAttempt> completedAttempts = attempts.stream()
                .filter(a -> a.getCompletedAt() != null)
                .toList();
        
        int completedQuizzesCount = completedAttempts.size();
        
        Double averageScore = null;
        Double passRate = null;
        
        if (!completedAttempts.isEmpty()) {
            averageScore = completedAttempts.stream()
                    .mapToDouble(a -> (a.getScore() * 100.0) / a.getMaxScore())
                    .average()
                    .orElse(0.0);
            
            long passed = completedAttempts.stream()
                    .filter(a -> a.getScore() >= a.getQuiz().getPassingScore())
                    .count();
            passRate = (passed * 100.0) / completedAttempts.size();
        }
        
        return new StudentOverallProgress(
                enrolledCoursesCount, 
                completedQuizzesCount, 
                averageScore, 
                passRate
        );
    }
    
    /**
     * Get progress for all enrolled courses.
     */
    public List<CourseProgressDto> getCourseProgressList(Long studentId) {
        List<Enrollment> enrollments = enrollmentService.findByStudentIdWithCourse(studentId).stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .toList();
        
        List<QuizAttempt> allAttempts = quizAttemptService.findByStudentIdWithQuizAndCourse(studentId).stream()
                .filter(a -> a.getCompletedAt() != null)
                .toList();
        
        // Group attempts by course
        Map<Long, List<QuizAttempt>> attemptsByCourse = allAttempts.stream()
                .collect(Collectors.groupingBy(a -> a.getQuiz().getCourse().getId()));
        
        return enrollments.stream()
                .map(e -> {
                    Course course = e.getCourse();
                    List<QuizAttempt> courseAttempts = attemptsByCourse.getOrDefault(course.getId(), List.of());
                    return createCourseProgress(course, courseAttempts);
                })
                .toList();
    }
    
    /**
     * Get detailed progress for a specific course.
     */
    public CourseProgressDetails getCourseProgress(Long studentId, Long courseId) {
        Course course = courseService.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));
        
        List<QuizAttempt> attempts = quizAttemptService.findByStudentIdAndCourseId(studentId, courseId)
                .stream()
                .filter(a -> a.getCompletedAt() != null)
                .toList();
        
        int totalAttempts = attempts.size();
        
        Double averageScore = null;
        Double passRate = null;
        Difficulty currentLevel = Difficulty.MEDIUM;
        Difficulty recommendedLevel = Difficulty.MEDIUM;
        
        if (!attempts.isEmpty()) {
            averageScore = attempts.stream()
                    .mapToDouble(a -> (a.getScore() * 100.0) / a.getMaxScore())
                    .average()
                    .orElse(0.0);
            
            long passed = attempts.stream()
                    .filter(a -> a.getScore() >= a.getQuiz().getPassingScore())
                    .count();
            passRate = (passed * 100.0) / attempts.size();
            
            // Calculate current and recommended levels based on performance
            currentLevel = calculateCurrentLevel(attempts);
            recommendedLevel = calculateRecommendedLevel(attempts, currentLevel);
        }
        
        // Stats by difficulty
        DifficultyStatsDto easyStats = calculateDifficultyStats(attempts, Difficulty.EASY);
        DifficultyStatsDto mediumStats = calculateDifficultyStats(attempts, Difficulty.MEDIUM);
        DifficultyStatsDto hardStats = calculateDifficultyStats(attempts, Difficulty.HARD);
        
        return new CourseProgressDetails(
                course,
                totalAttempts,
                averageScore,
                passRate,
                currentLevel,
                recommendedLevel,
                easyStats,
                mediumStats,
                hardStats,
                attempts
        );
    }
    
    private CourseProgressDto createCourseProgress(Course course, List<QuizAttempt> attempts) {
        if (attempts.isEmpty()) {
            return CourseProgressDto.empty(course);
        }
        
        double avgScore = attempts.stream()
                .mapToDouble(a -> (a.getScore() * 100.0) / a.getMaxScore())
                .average()
                .orElse(0.0);
        
        long passed = attempts.stream()
                .filter(a -> a.getScore() >= a.getQuiz().getPassingScore())
                .count();
        double passRate = (passed * 100.0) / attempts.size();
        
        Difficulty level = calculateCurrentLevel(attempts);
        
        return new CourseProgressDto(course, attempts.size(), avgScore, passRate, level);
    }
    
    private DifficultyStatsDto calculateDifficultyStats(List<QuizAttempt> attempts, Difficulty difficulty) {
        List<QuizAttempt> filtered = attempts.stream()
                .filter(a -> a.getDifficulty() == difficulty)
                .toList();
        
        if (filtered.isEmpty()) {
            return DifficultyStatsDto.empty();
        }
        
        double avgScore = filtered.stream()
                .mapToDouble(a -> (a.getScore() * 100.0) / a.getMaxScore())
                .average()
                .orElse(0.0);
        
        long passed = filtered.stream()
                .filter(a -> a.getScore() >= a.getQuiz().getPassingScore())
                .count();
        double passRate = (passed * 100.0) / filtered.size();
        
        return new DifficultyStatsDto(filtered.size(), avgScore, passRate);
    }
    
    private Difficulty calculateCurrentLevel(List<QuizAttempt> attempts) {
        if (attempts.isEmpty()) {
            return Difficulty.MEDIUM;
        }
        // Get the most recent 5 attempts and calculate average difficulty
        return attempts.stream()
                .sorted((a, b) -> b.getCompletedAt().compareTo(a.getCompletedAt()))
                .limit(5)
                .map(QuizAttempt::getDifficulty)
                .reduce(Difficulty.MEDIUM, (a, b) -> {
                    // Simple mode calculation
                    return a.ordinal() >= b.ordinal() ? a : b;
                });
    }
    
    private Difficulty calculateRecommendedLevel(List<QuizAttempt> attempts, Difficulty currentLevel) {
        if (attempts.isEmpty()) {
            return Difficulty.MEDIUM;
        }
        
        // Get recent attempts at current level
        List<QuizAttempt> recentAtCurrentLevel = attempts.stream()
                .filter(a -> a.getDifficulty() == currentLevel)
                .sorted((a, b) -> b.getCompletedAt().compareTo(a.getCompletedAt()))
                .limit(3)
                .toList();
        
        if (recentAtCurrentLevel.isEmpty()) {
            return currentLevel;
        }
        
        double avgScore = recentAtCurrentLevel.stream()
                .mapToDouble(a -> (a.getScore() * 100.0) / a.getMaxScore())
                .average()
                .orElse(0.0);
        
        // Adaptive difficulty adjustment
        if (avgScore >= 80 && currentLevel != Difficulty.HARD) {
            return Difficulty.values()[currentLevel.ordinal() + 1];
        } else if (avgScore < 50 && currentLevel != Difficulty.EASY) {
            return Difficulty.values()[currentLevel.ordinal() - 1];
        }
        
        return currentLevel;
    }
    
    /**
     * Record for overall progress stats.
     */
    public record StudentOverallProgress(
            int enrolledCoursesCount,
            int completedQuizzesCount,
            Double averageScore,
            Double passRate
    ) {}
    
    /**
     * Record for detailed course progress.
     */
    public record CourseProgressDetails(
            Course course,
            int totalAttempts,
            Double averageScore,
            Double passRate,
            Difficulty currentLevel,
            Difficulty recommendedLevel,
            DifficultyStatsDto easyStats,
            DifficultyStatsDto mediumStats,
            DifficultyStatsDto hardStats,
            List<QuizAttempt> attempts
    ) {}
}
