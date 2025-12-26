package com.smartedu.admin;

import com.smartedu.course.Course;
import com.smartedu.course.CourseService;
import com.smartedu.enrollment.EnrollmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/courses")
public class AdminCourseController {
    
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    
    public AdminCourseController(CourseService courseService, EnrollmentService enrollmentService) {
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }
    
    @GetMapping
    public String listCourses(Model model) {
        List<Course> courses = courseService.findAll();
        model.addAttribute("courses", courses);
        model.addAttribute("totalCourses", courses.size());
        model.addAttribute("activeCourses", courseService.findAllActive().size());
        model.addAttribute("indexedCourses", courseService.findAllIndexed().size());
        return "admin/courses/list";
    }
    
    @GetMapping("/{id}")
    public String viewCourse(@PathVariable Long id, Model model) {
        Course course = courseService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + id));
        model.addAttribute("course", course);
        model.addAttribute("enrollmentCount", enrollmentService.countByCourseId(id));
        return "admin/courses/view";
    }
    
    @GetMapping("/new")
    public String newCourseForm(Model model) {
        model.addAttribute("course", new Course());
        return "admin/courses/form";
    }
    
    @PostMapping
    public String createCourse(@ModelAttribute Course course, RedirectAttributes redirectAttributes) {
        courseService.save(course);
        redirectAttributes.addFlashAttribute("successMessage", "Course created successfully");
        return "redirect:/admin/courses";
    }
    
    @GetMapping("/{id}/edit")
    public String editCourseForm(@PathVariable Long id, Model model) {
        Course course = courseService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + id));
        model.addAttribute("course", course);
        return "admin/courses/form";
    }
    
    @PostMapping("/{id}")
    public String updateCourse(@PathVariable Long id, 
                              @ModelAttribute Course courseForm,
                              RedirectAttributes redirectAttributes) {
        Course course = courseService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + id));
        
        course.setCode(courseForm.getCode());
        course.setTitle(courseForm.getTitle());
        course.setDescription(courseForm.getDescription());
        course.setContent(courseForm.getContent());
        course.setSyllabus(courseForm.getSyllabus());
        course.setInstructorName(courseForm.getInstructorName());
        course.setCredits(courseForm.getCredits());
        course.setDurationHours(courseForm.getDurationHours());
        course.setActive(courseForm.isActive());
        
        courseService.save(course);
        redirectAttributes.addFlashAttribute("successMessage", "Course updated successfully");
        return "redirect:/admin/courses";
    }
    
    @GetMapping("/{id}/content")
    public String editContent(@PathVariable Long id, Model model) {
        Course course = courseService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + id));
        model.addAttribute("course", course);
        return "admin/courses/content";
    }
    
    @PostMapping("/{id}/content")
    public String updateContent(@PathVariable Long id, 
                               @RequestParam String content,
                               RedirectAttributes redirectAttributes) {
        courseService.updateContent(id, content);
        redirectAttributes.addFlashAttribute("successMessage", "Course content updated successfully");
        return "redirect:/admin/courses/" + id;
    }
    
    @PostMapping("/{id}/toggle")
    public String toggleCourseStatus(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        courseService.toggleActive(id);
        redirectAttributes.addFlashAttribute("successMessage", "Course status updated");
        return "redirect:/admin/courses";
    }
    
    @PostMapping("/{id}/delete")
    public String deleteCourse(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        courseService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Course deleted successfully");
        return "redirect:/admin/courses";
    }
}
