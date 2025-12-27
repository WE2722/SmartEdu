package com.smartedu.student;

import com.smartedu.auth.User;
import com.smartedu.auth.UserService;
import com.smartedu.quiz.QuizAttemptService;
import com.smartedu.student.StudentProgressService.CourseProgressDetails;
import com.smartedu.student.StudentProgressService.StudentOverallProgress;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controller for student progress tracking.
 */
@Controller
@RequestMapping("/student/progress")
@Transactional(readOnly = true)
public class StudentProgressController {
    
    private final UserService userService;
    private final StudentProgressService progressService;
    private final QuizAttemptService quizAttemptService;
    
    public StudentProgressController(UserService userService, 
                                    StudentProgressService progressService,
                                    QuizAttemptService quizAttemptService) {
        this.userService = userService;
        this.progressService = progressService;
        this.quizAttemptService = quizAttemptService;
    }
    
    /**
     * Show overall progress overview.
     */
    @GetMapping
    public String showProgressOverview(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        StudentOverallProgress overall = progressService.getOverallProgress(student.getId());
        
        model.addAttribute("enrolledCoursesCount", overall.enrolledCoursesCount());
        model.addAttribute("completedQuizzesCount", overall.completedQuizzesCount());
        model.addAttribute("averageScore", overall.averageScore());
        model.addAttribute("passRate", overall.passRate());
        model.addAttribute("courseProgress", progressService.getCourseProgressList(student.getId()));
        model.addAttribute("recentAttempts", quizAttemptService.findRecentCompleted(student.getId(), 10));
        
        return "student/progress/overview";
    }
    
    /**
     * Show progress for a specific course.
     */
    @GetMapping("/course/{id}")
    public String showCourseProgress(@PathVariable Long id,
                                     @AuthenticationPrincipal UserDetails userDetails,
                                     Model model) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        CourseProgressDetails details = progressService.getCourseProgress(student.getId(), id);
        
        model.addAttribute("course", details.course());
        model.addAttribute("totalAttempts", details.totalAttempts());
        model.addAttribute("averageScore", details.averageScore());
        model.addAttribute("passRate", details.passRate());
        model.addAttribute("currentLevel", details.currentLevel());
        model.addAttribute("recommendedLevel", details.recommendedLevel());
        model.addAttribute("easyStats", details.easyStats());
        model.addAttribute("mediumStats", details.mediumStats());
        model.addAttribute("hardStats", details.hardStats());
        model.addAttribute("attempts", details.attempts());
        
        return "student/progress/course";
    }
}
