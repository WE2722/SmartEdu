package com.smartedu.admin;

import com.smartedu.ai.rag.RAGService;
import com.smartedu.ai.rag.RAGService.IndexingResult;
import com.smartedu.ai.rag.RAGService.IndexingStats;
import com.smartedu.course.Course;
import com.smartedu.course.CourseService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controller for admin RAG (indexing) management.
 */
@Controller
@RequestMapping("/admin/rag")
public class AdminRAGController {
    
    private final RAGService ragService;
    private final CourseService courseService;
    
    public AdminRAGController(RAGService ragService, CourseService courseService) {
        this.ragService = ragService;
        this.courseService = courseService;
    }
    
    /**
     * Show RAG management dashboard.
     */
    @GetMapping
    public String showRAGDashboard(Model model) {
        List<Course> courses = courseService.findAll();
        
        // Get indexing stats for each course
        List<CourseIndexInfo> courseInfos = courses.stream()
                .map(course -> {
                    boolean indexed = ragService.isCourseIndexed(course.getId());
                    IndexingStats stats = indexed ? ragService.getIndexingStats(course.getId()) : null;
                    return new CourseIndexInfo(course, indexed, stats);
                })
                .toList();
        
        long totalIndexed = courseInfos.stream().filter(CourseIndexInfo::indexed).count();
        int totalChunks = courseInfos.stream()
                .filter(CourseIndexInfo::indexed)
                .mapToInt(ci -> ci.stats != null ? ci.stats.totalChunks() : 0)
                .sum();
        
        model.addAttribute("courseInfos", courseInfos);
        model.addAttribute("totalCourses", courses.size());
        model.addAttribute("totalIndexed", totalIndexed);
        model.addAttribute("totalChunks", totalChunks);
        
        return "admin/rag/dashboard";
    }
    
    /**
     * Index a specific course.
     */
    @PostMapping("/index/{courseId}")
    public String indexCourse(@PathVariable Long courseId, RedirectAttributes redirectAttributes) {
        try {
            IndexingResult result = ragService.indexCourse(courseId);
            redirectAttributes.addFlashAttribute("success", 
                String.format("Course indexed successfully: %d chunks, ~%d tokens", 
                    result.chunksCreated(), result.totalTokens()));
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to index course: " + e.getMessage());
        }
        return "redirect:/admin/rag";
    }
    
    /**
     * Re-index a course (delete and re-create index).
     */
    @PostMapping("/reindex/{courseId}")
    public String reindexCourse(@PathVariable Long courseId, RedirectAttributes redirectAttributes) {
        try {
            ragService.deleteIndex(courseId);
            IndexingResult result = ragService.indexCourse(courseId);
            redirectAttributes.addFlashAttribute("success", 
                String.format("Course re-indexed: %d chunks, ~%d tokens", 
                    result.chunksCreated(), result.totalTokens()));
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to re-index course: " + e.getMessage());
        }
        return "redirect:/admin/rag";
    }
    
    /**
     * Delete index for a course.
     */
    @PostMapping("/delete/{courseId}")
    public String deleteIndex(@PathVariable Long courseId, RedirectAttributes redirectAttributes) {
        try {
            ragService.deleteIndex(courseId);
            
            // Also mark course as not indexed
            Course course = courseService.findById(courseId).orElse(null);
            if (course != null) {
                course.setIndexed(false);
                courseService.save(course);
            }
            
            redirectAttributes.addFlashAttribute("success", "Index deleted successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete index: " + e.getMessage());
        }
        return "redirect:/admin/rag";
    }
    
    /**
     * Index all courses.
     */
    @PostMapping("/index-all")
    public String indexAllCourses(RedirectAttributes redirectAttributes) {
        List<Course> courses = courseService.findAll();
        int success = 0;
        int failed = 0;
        
        for (Course course : courses) {
            if (course.getContent() != null && !course.getContent().isBlank()) {
                try {
                    ragService.indexCourse(course.getId());
                    success++;
                } catch (Exception e) {
                    failed++;
                }
            }
        }
        
        redirectAttributes.addFlashAttribute("success", 
            String.format("Indexed %d courses successfully, %d failed", success, failed));
        return "redirect:/admin/rag";
    }
    
    /**
     * View detailed stats for a course index.
     */
    @GetMapping("/stats/{courseId}")
    public String viewStats(@PathVariable Long courseId, Model model) {
        Course course = courseService.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        
        IndexingStats stats = ragService.getIndexingStats(courseId);
        
        model.addAttribute("course", course);
        model.addAttribute("stats", stats);
        
        return "admin/rag/stats";
    }
    
    /**
     * Record for course index information.
     */
    public record CourseIndexInfo(Course course, boolean indexed, IndexingStats stats) {}
}
