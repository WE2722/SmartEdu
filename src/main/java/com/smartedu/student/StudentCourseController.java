package com.smartedu.student;

import com.smartedu.auth.User;
import com.smartedu.auth.UserService;
import com.smartedu.course.Course;
import com.smartedu.course.CourseService;
import com.smartedu.enrollment.Enrollment;
import com.smartedu.enrollment.EnrollmentService;
import com.smartedu.enrollment.EnrollmentStatus;
import com.smartedu.quiz.QuizService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

/**
 * Controller for student course operations.
 */
@Controller
@RequestMapping("/student/courses")
@Transactional(readOnly = true)
public class StudentCourseController {
    
    private final UserService userService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    private final QuizService quizService;
    
    public StudentCourseController(UserService userService, 
                                   CourseService courseService,
                                   EnrollmentService enrollmentService,
                                   QuizService quizService) {
        this.userService = userService;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
        this.quizService = quizService;
    }
    
    /**
     * Show list of enrolled courses.
     */
    @GetMapping
    public String listEnrolledCourses(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        List<Enrollment> enrollments = enrollmentService.findByStudentIdWithCourse(student.getId()).stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .toList();
        
        model.addAttribute("enrollments", enrollments);
        
        return "student/courses/list";
    }
    
    /**
     * Browse available courses (catalog).
     */
    @GetMapping("/browse")
    public String browseCourses(@RequestParam(required = false) String search,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "12") int size,
                                @AuthenticationPrincipal UserDetails userDetails,
                                Model model) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        // Get paginated courses
        Pageable pageable = PageRequest.of(page, size);
        Page<Course> coursePage;
        
        if (search != null && !search.isBlank()) {
            coursePage = courseService.searchActive(search, pageable);
        } else {
            coursePage = courseService.findAllActive(pageable);
        }
        
        // Get enrolled course IDs for this student (with course eagerly loaded)
        List<Long> enrolledCourseIds = enrollmentService.findByStudentIdWithCourse(student.getId()).stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE || e.getStatus() == EnrollmentStatus.PENDING)
                .map(e -> e.getCourse().getId())
                .toList();
        
        model.addAttribute("courses", coursePage.getContent());
        model.addAttribute("page", coursePage);
        model.addAttribute("search", search);
        model.addAttribute("enrolledCourseIds", enrolledCourseIds);
        
        return "student/courses/browse";
    }
    
    /**
     * View course details.
     */
    @GetMapping("/{id}")
    public String viewCourse(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        Course course = courseService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        
        Optional<Enrollment> enrollment = enrollmentService.findByStudentIdWithCourse(student.getId()).stream()
                .filter(e -> e.getCourse().getId().equals(id))
                .findFirst();
        
        long quizCount = quizService.countByCourseId(id);
        
        // Add isEnrolled flag for template
        boolean isEnrolled = enrollment.isPresent() && 
                             enrollment.get().getStatus() == EnrollmentStatus.ACTIVE;
        
        // Add available quizzes for enrolled students (with questions eagerly loaded)
        var availableQuizzes = isEnrolled ? quizService.findByCourseIdWithQuestions(id) : List.of();
        
        model.addAttribute("course", course);
        model.addAttribute("enrollment", enrollment.orElse(null));
        model.addAttribute("quizCount", quizCount);
        model.addAttribute("isEnrolled", isEnrolled);
        model.addAttribute("availableQuizzes", availableQuizzes);
        
        return "student/courses/view";
    }
    
    /**
     * Enroll in a course.
     */
    @PostMapping("/{id}/enroll")
    public String enrollInCourse(@PathVariable Long id,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        Course course = courseService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        
        // Check if already enrolled (use eager-loading to avoid LazyInitializationException)
        boolean alreadyEnrolled = enrollmentService.findByStudentIdWithCourse(student.getId()).stream()
                .anyMatch(e -> e.getCourse().getId().equals(id) && 
                         (e.getStatus() == EnrollmentStatus.ACTIVE || e.getStatus() == EnrollmentStatus.PENDING));
        
        if (alreadyEnrolled) {
            redirectAttributes.addFlashAttribute("error", "You are already enrolled in this course.");
            return "redirect:/student/courses/" + id;
        }
        
        try {
            enrollmentService.enroll(student, course);
            redirectAttributes.addFlashAttribute("success", "Successfully enrolled in " + course.getTitle());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to enroll: " + e.getMessage());
        }
        
        return "redirect:/student/courses/" + id;
    }
    
    /**
     * Unenroll from a course.
     */
    @PostMapping("/{id}/unenroll")
    @Transactional
    public String unenrollFromCourse(@PathVariable Long id,
                                     @AuthenticationPrincipal UserDetails userDetails,
                                     RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        Optional<Enrollment> enrollment = enrollmentService.findByStudentIdWithCourse(student.getId()).stream()
                .filter(e -> e.getCourse().getId().equals(id) && e.getStatus() == EnrollmentStatus.ACTIVE)
                .findFirst();
        
        if (enrollment.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "You are not enrolled in this course.");
            return "redirect:/student/courses/" + id;
        }
        
        try {
            enrollmentService.updateStatus(enrollment.get().getId(), EnrollmentStatus.CANCELLED);
            redirectAttributes.addFlashAttribute("success", "Successfully unenrolled from the course.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to unenroll: " + e.getMessage());
        }
        
        return "redirect:/student/courses/browse";
    }
}
