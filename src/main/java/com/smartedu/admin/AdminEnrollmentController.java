package com.smartedu.admin;

import com.smartedu.auth.User;
import com.smartedu.auth.UserService;
import com.smartedu.course.Course;
import com.smartedu.course.CourseService;
import com.smartedu.enrollment.Enrollment;
import com.smartedu.enrollment.EnrollmentService;
import com.smartedu.enrollment.EnrollmentStatus;
import com.smartedu.quiz.QuizAttemptService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/enrollments")
public class AdminEnrollmentController {
    
    private final EnrollmentService enrollmentService;
    private final UserService userService;
    private final CourseService courseService;
    private final QuizAttemptService quizAttemptService;
    
    public AdminEnrollmentController(EnrollmentService enrollmentService, 
                                     UserService userService,
                                     CourseService courseService,
                                     QuizAttemptService quizAttemptService) {
        this.enrollmentService = enrollmentService;
        this.userService = userService;
        this.courseService = courseService;
        this.quizAttemptService = quizAttemptService;
    }
    
    @GetMapping
    public String listEnrollments(Model model) {
        List<Enrollment> enrollments = enrollmentService.findAll();
        model.addAttribute("enrollments", enrollments);
        model.addAttribute("totalEnrollments", enrollments.size());
        model.addAttribute("activeEnrollments", enrollments.stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE).count());
        return "admin/enrollments/list";
    }
    
    @GetMapping("/{id}")
    public String viewEnrollment(@PathVariable Long id, Model model) {
        Enrollment enrollment = enrollmentService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + id));
        model.addAttribute("enrollment", enrollment);
        model.addAttribute("statuses", EnrollmentStatus.values());
        model.addAttribute("quizAttempts", quizAttemptService.findByStudentIdAndCourseId(
                enrollment.getStudent().getId(), enrollment.getCourse().getId()));
        return "admin/enrollments/view";
    }
    
    @GetMapping("/manage")
    public String manageEnrollments(Model model) {
        model.addAttribute("students", userService.findAllStudents());
        model.addAttribute("courses", courseService.findAllActive());
        model.addAttribute("statuses", EnrollmentStatus.values());
        return "admin/enrollments/manage";
    }
    
    @PostMapping("/enroll")
    public String enrollStudent(@RequestParam Long studentId, 
                               @RequestParam Long courseId,
                               RedirectAttributes redirectAttributes) {
        User student = userService.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        Course course = courseService.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        
        try {
            enrollmentService.enroll(student, course);
            redirectAttributes.addFlashAttribute("successMessage", 
                "Student enrolled in " + course.getTitle() + " successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/enrollments";
    }
    
    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id, 
                              @RequestParam EnrollmentStatus status,
                              RedirectAttributes redirectAttributes) {
        Enrollment enrollment = enrollmentService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + id));
        enrollment.setStatus(status);
        enrollmentService.save(enrollment);
        redirectAttributes.addFlashAttribute("successMessage", "Enrollment status updated");
        return "redirect:/admin/enrollments";
    }
    
    @PostMapping("/{id}/progress")
    public String updateProgress(@PathVariable Long id, 
                                @RequestParam Integer progress,
                                RedirectAttributes redirectAttributes) {
        Enrollment enrollment = enrollmentService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found: " + id));
        enrollment.setProgress(progress);
        enrollmentService.save(enrollment);
        redirectAttributes.addFlashAttribute("successMessage", "Progress updated to " + progress + "%");
        return "redirect:/admin/enrollments/" + id;
    }
    
    @PostMapping("/{id}/delete")
    public String deleteEnrollment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        enrollmentService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Enrollment deleted");
        return "redirect:/admin/enrollments";
    }
}
