package com.smartedu.admin;

import com.smartedu.auth.UserService;
import com.smartedu.course.CourseService;
import com.smartedu.enrollment.EnrollmentService;
import com.smartedu.quiz.QuizAttemptService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controller for the admin dashboard.
 */
@Controller
@RequestMapping("/admin")
public class AdminDashboardController {
    
    private final UserService userService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    private final QuizAttemptService quizAttemptService;
    
    public AdminDashboardController(UserService userService, 
                                    CourseService courseService,
                                    EnrollmentService enrollmentService,
                                    QuizAttemptService quizAttemptService) {
        this.userService = userService;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
        this.quizAttemptService = quizAttemptService;
    }
    
    @GetMapping({"/", "/dashboard"})
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        // Statistics
        long totalUsers = userService.findAll().size();
        long totalStudents = userService.findAllStudents().size();
        long totalAdmins = totalUsers - totalStudents;
        long totalCourses = courseService.findAll().size();
        long activeCourses = courseService.findAllActive().size();
        long totalEnrollments = enrollmentService.count();
        long totalQuizAttempts = quizAttemptService.count();
        long indexedCourses = courseService.findAllIndexed().size();
        
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalStudents", totalStudents);
        model.addAttribute("totalAdmins", totalAdmins);
        model.addAttribute("totalCourses", totalCourses);
        model.addAttribute("activeCourses", activeCourses);
        model.addAttribute("indexedCourses", indexedCourses);
        model.addAttribute("totalEnrollments", totalEnrollments);
        model.addAttribute("totalQuizAttempts", totalQuizAttempts);
        
        // Recent data
        model.addAttribute("courses", courseService.findAll().stream().limit(5).toList());
        model.addAttribute("recentUsers", userService.findAll().stream().limit(5).toList());
        model.addAttribute("coursesNeedingIndexing", courseService.findAllNotIndexed().stream().limit(5).toList());
        model.addAttribute("recentStudents", userService.findAllStudents().stream().limit(5).toList());
        
        return "admin/dashboard";
    }
}
