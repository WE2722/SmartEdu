package com.smartedu.student;

import com.smartedu.auth.User;
import com.smartedu.auth.UserService;
import com.smartedu.enrollment.Enrollment;
import com.smartedu.enrollment.EnrollmentService;
import com.smartedu.enrollment.EnrollmentStatus;
import com.smartedu.quiz.QuizAttempt;
import com.smartedu.quiz.QuizAttemptService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * Controller for the student dashboard.
 */
@Controller
@RequestMapping("/student")
@Transactional(readOnly = true)
public class StudentDashboardController {
    
    private final UserService userService;
    private final EnrollmentService enrollmentService;
    private final QuizAttemptService quizAttemptService;
    
    public StudentDashboardController(UserService userService, 
                                      EnrollmentService enrollmentService,
                                      QuizAttemptService quizAttemptService) {
        this.userService = userService;
        this.enrollmentService = enrollmentService;
        this.quizAttemptService = quizAttemptService;
    }
    
    /**
     * Show student dashboard.
     */
    @GetMapping({"/", "/dashboard"})
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        // Get enrollments with course eagerly loaded to avoid LazyInitializationException
        List<Enrollment> enrollments = enrollmentService.findByStudentIdWithCourse(student.getId());
        List<Enrollment> activeEnrollments = enrollments.stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .toList();
        
        // Get quiz attempts
        List<QuizAttempt> recentAttempts = quizAttemptService.findRecentCompleted(student.getId(), 5);
        long completedQuizzes = quizAttemptService.countCompletedByStudentId(student.getId());
        
        // Calculate average score
        List<QuizAttempt> allCompleted = quizAttemptService.findCompletedByStudentId(student.getId());
        Double averageScore = null;
        if (!allCompleted.isEmpty()) {
            averageScore = allCompleted.stream()
                    .mapToDouble(a -> (a.getScore() * 100.0) / a.getMaxScore())
                    .average()
                    .orElse(0.0);
        }
        
        // Add to model
        model.addAttribute("student", student);
        model.addAttribute("enrolledCoursesCount", activeEnrollments.size());
        model.addAttribute("completedQuizzesCount", completedQuizzes);
        model.addAttribute("averageScore", averageScore);
        model.addAttribute("activeEnrollments", activeEnrollments);
        model.addAttribute("recentAttempts", recentAttempts);
        
        return "student/dashboard";
    }
}
