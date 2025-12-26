package com.smartedu.student;

import com.smartedu.ai.quiz.AIQuizGeneratorService;
import com.smartedu.auth.User;
import com.smartedu.auth.UserService;
import com.smartedu.course.Course;
import com.smartedu.course.CourseService;
import com.smartedu.enrollment.Enrollment;
import com.smartedu.enrollment.EnrollmentService;
import com.smartedu.enrollment.EnrollmentStatus;
import com.smartedu.quiz.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controller for student quiz-related operations with AI-powered quiz generation.
 */
@Controller
@RequestMapping("/student/quizzes")
public class StudentQuizController {
    
    private static final Logger logger = LoggerFactory.getLogger(StudentQuizController.class);
    
    private final UserService userService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    private final QuizService quizService;
    private final QuizAttemptService quizAttemptService;
    private final AIQuizGeneratorService aiQuizGeneratorService;
    
    // Track async quiz generation status
    private final Map<String, QuizGenerationStatus> generationStatus = new ConcurrentHashMap<>();
    
    public StudentQuizController(UserService userService, 
                                 CourseService courseService,
                                 EnrollmentService enrollmentService,
                                 QuizService quizService,
                                 QuizAttemptService quizAttemptService,
                                 AIQuizGeneratorService aiQuizGeneratorService) {
        this.userService = userService;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
        this.quizService = quizService;
        this.quizAttemptService = quizAttemptService;
        this.aiQuizGeneratorService = aiQuizGeneratorService;
    }
    
    /**
     * Show list of quizzes and attempts.
     */
    @GetMapping
    public String listQuizzes(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        List<Enrollment> enrollments = enrollmentService.findByStudentId(student.getId()).stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .toList();
        
        List<QuizAttempt> inProgressAttempts = quizAttemptService.findInProgressByStudentId(student.getId());
        List<QuizAttempt> completedAttempts = quizAttemptService.findCompletedByStudentId(student.getId());
        
        model.addAttribute("enrollments", enrollments);
        model.addAttribute("inProgressAttempts", inProgressAttempts);
        model.addAttribute("completedAttempts", completedAttempts);
        
        return "student/quizzes/list";
    }
    
    /**
     * Show quiz generation form.
     */
    @GetMapping("/generate/{courseId}")
    public String showGenerateForm(@PathVariable Long courseId,
                                   @AuthenticationPrincipal UserDetails userDetails,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        Course course = courseService.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        
        // Verify enrollment
        boolean isEnrolled = enrollmentService.findByStudentId(student.getId()).stream()
                .anyMatch(e -> e.getCourse().getId().equals(courseId) && e.getStatus() == EnrollmentStatus.ACTIVE);
        
        if (!isEnrolled) {
            redirectAttributes.addFlashAttribute("error", "You must be enrolled in this course to generate quizzes.");
            return "redirect:/student/courses/" + courseId;
        }
        
        // Check if course is indexed for RAG
        if (!course.isIndexed()) {
            redirectAttributes.addFlashAttribute("error", "This course is not yet ready for quiz generation. Please wait for the content to be indexed.");
            return "redirect:/student/courses/" + courseId;
        }
        
        // Calculate recommended difficulty based on past performance
        List<QuizAttempt> courseAttempts = quizAttemptService.findByStudentIdAndCourseId(student.getId(), courseId);
        Difficulty currentDifficulty = calculateRecommendedDifficulty(courseAttempts);
        
        model.addAttribute("course", course);
        model.addAttribute("currentDifficulty", currentDifficulty);
        
        return "student/quizzes/generate";
    }
    
    /**
     * Process quiz generation request using AI.
     */
    @PostMapping("/generate/{courseId}")
    public String generateQuiz(@PathVariable Long courseId,
                               @RequestParam(defaultValue = "MEDIUM") Difficulty difficulty,
                               @RequestParam(defaultValue = "5") int questionCount,
                               @RequestParam(required = false) String topic,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        Course course = courseService.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        
        try {
            logger.info("Generating AI quiz for student {} - Course: {}, Topic: {}, Difficulty: {}, Questions: {}",
                    student.getEmail(), course.getTitle(), topic, difficulty, questionCount);
            
            // Use AI service to generate quiz with RAG context
            Quiz quiz = aiQuizGeneratorService.generateQuiz(
                    courseId,
                    difficulty,
                    questionCount,
                    topic != null && !topic.isBlank() ? topic : course.getTitle()
            );
            
            // Start an attempt for the student
            QuizAttempt attempt = quizAttemptService.startAttempt(quiz, student, difficulty);
            
            redirectAttributes.addFlashAttribute("success", 
                    "Quiz '" + quiz.getTitle() + "' generated successfully with " + 
                    quiz.getQuestionCount() + " questions!");
            
            return "redirect:/student/quizzes/take/" + quiz.getId();
        } catch (Exception e) {
            logger.error("Failed to generate AI quiz", e);
            redirectAttributes.addFlashAttribute("error", "Failed to generate quiz: " + e.getMessage());
            return "redirect:/student/quizzes/generate/" + courseId;
        }
    }
    
    /**
     * Async quiz generation endpoint - starts generation and returns tracking ID.
     */
    @PostMapping("/generate/{courseId}/async")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> generateQuizAsync(
            @PathVariable Long courseId,
            @RequestParam(defaultValue = "MEDIUM") Difficulty difficulty,
            @RequestParam(defaultValue = "5") int questionCount,
            @RequestParam(required = false) String topic,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        Course course = courseService.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        
        String trackingId = "gen-" + System.currentTimeMillis() + "-" + student.getId();
        
        // Initialize status
        generationStatus.put(trackingId, new QuizGenerationStatus(
                QuizGenerationState.PROCESSING, "Starting quiz generation...", null));
        
        final String finalTopic = topic != null && !topic.isBlank() ? topic : course.getTitle();
        
        // Start async generation
        CompletableFuture.runAsync(() -> {
            try {
                generationStatus.put(trackingId, new QuizGenerationStatus(
                        QuizGenerationState.PROCESSING, "Retrieving relevant content...", null));
                
                Quiz quiz = aiQuizGeneratorService.generateQuiz(
                        courseId,
                        difficulty,
                        questionCount,
                        finalTopic
                );
                
                generationStatus.put(trackingId, new QuizGenerationStatus(
                        QuizGenerationState.COMPLETED, "Quiz generated successfully!", quiz.getId()));
                
            } catch (Exception e) {
                logger.error("Async quiz generation failed", e);
                generationStatus.put(trackingId, new QuizGenerationStatus(
                        QuizGenerationState.FAILED, "Generation failed: " + e.getMessage(), null));
            }
        });
        
        Map<String, Object> response = new HashMap<>();
        response.put("trackingId", trackingId);
        response.put("status", "PROCESSING");
        response.put("message", "Quiz generation started");
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Check async quiz generation status.
     */
    @GetMapping("/generate/status/{trackingId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getGenerationStatus(@PathVariable String trackingId) {
        QuizGenerationStatus status = generationStatus.get(trackingId);
        
        Map<String, Object> response = new HashMap<>();
        if (status == null) {
            response.put("status", "NOT_FOUND");
            response.put("message", "Generation request not found");
        } else {
            response.put("status", status.state().name());
            response.put("message", status.message());
            if (status.quizId() != null) {
                response.put("quizId", status.quizId());
            }
            
            // Clean up completed/failed statuses after retrieval
            if (status.state() == QuizGenerationState.COMPLETED || 
                status.state() == QuizGenerationState.FAILED) {
                generationStatus.remove(trackingId);
            }
        }
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Show quiz taking interface.
     */
    @GetMapping("/take/{quizId}")
    public String takeQuiz(@PathVariable Long quizId,
                           @AuthenticationPrincipal UserDetails userDetails,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        Quiz quiz = quizService.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found"));
        
        // Find or create attempt
        QuizAttempt attempt = quizAttemptService.findByStudentIdAndQuizId(student.getId(), quizId)
                .stream()
                .filter(a -> a.getCompletedAt() == null)
                .findFirst()
                .orElseGet(() -> quizAttemptService.startAttempt(quiz, student, quiz.getDifficulty()));
        
        model.addAttribute("quiz", quiz);
        model.addAttribute("attempt", attempt);
        model.addAttribute("questions", quiz.getQuestions());
        
        return "student/quizzes/take";
    }
    
    /**
     * Submit quiz answers.
     */
    @PostMapping("/submit/{attemptId}")
    public String submitQuiz(@PathVariable Long attemptId,
                             @RequestParam Map<String, String> allParams,
                             @AuthenticationPrincipal UserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        QuizAttempt attempt = quizAttemptService.findById(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        
        // Verify ownership
        if (!attempt.getStudent().getId().equals(student.getId())) {
            redirectAttributes.addFlashAttribute("error", "You don't have permission to submit this quiz.");
            return "redirect:/student/quizzes";
        }
        
        // Calculate score
        Quiz quiz = attempt.getQuiz();
        int score = 0;
        
        for (Question question : quiz.getQuestions()) {
            String answerKey = "answer_" + question.getId();
            String answerValue = allParams.get(answerKey);
            
            if (answerValue != null) {
                try {
                    int selectedOption = Integer.parseInt(answerValue);
                    if (selectedOption == question.getCorrectOptionIndex()) {
                        score += question.getPoints();
                    }
                } catch (NumberFormatException e) {
                    // Invalid answer format, skip
                }
            }
        }
        
        // Complete the attempt
        quizAttemptService.completeAttempt(attemptId, score);
        
        return "redirect:/student/quizzes/result/" + attemptId;
    }
    
    /**
     * Show quiz result.
     */
    @GetMapping("/result/{attemptId}")
    public String showResult(@PathVariable Long attemptId,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        QuizAttempt attempt = quizAttemptService.findById(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        
        // Verify ownership
        if (!attempt.getStudent().getId().equals(student.getId())) {
            redirectAttributes.addFlashAttribute("error", "You don't have permission to view this result.");
            return "redirect:/student/quizzes";
        }
        
        Quiz quiz = attempt.getQuiz();
        int percentage = (int) ((attempt.getScore() * 100.0) / attempt.getMaxScore());
        boolean passed = attempt.getScore() >= quiz.getPassingScore();
        
        model.addAttribute("attempt", attempt);
        model.addAttribute("quiz", quiz);
        model.addAttribute("percentage", percentage);
        model.addAttribute("passed", passed);
        
        return "student/quizzes/result";
    }
    
    /**
     * Calculate recommended difficulty based on past performance.
     */
    private Difficulty calculateRecommendedDifficulty(List<QuizAttempt> attempts) {
        if (attempts.isEmpty()) {
            return Difficulty.MEDIUM;
        }
        
        // Get recent completed attempts
        List<QuizAttempt> recent = attempts.stream()
                .filter(a -> a.getCompletedAt() != null)
                .sorted((a, b) -> b.getCompletedAt().compareTo(a.getCompletedAt()))
                .limit(5)
                .toList();
        
        if (recent.isEmpty()) {
            return Difficulty.MEDIUM;
        }
        
        double avgScore = recent.stream()
                .mapToDouble(a -> (a.getScore() * 100.0) / a.getMaxScore())
                .average()
                .orElse(50.0);
        
        Difficulty currentLevel = recent.get(0).getDifficulty();
        
        if (avgScore >= 80 && currentLevel != Difficulty.HARD) {
            return Difficulty.values()[currentLevel.ordinal() + 1];
        } else if (avgScore < 50 && currentLevel != Difficulty.EASY) {
            return Difficulty.values()[currentLevel.ordinal() - 1];
        }
        
        return currentLevel;
    }
    
    // Inner classes for async status tracking
    private enum QuizGenerationState {
        PROCESSING, COMPLETED, FAILED
    }
    
    private record QuizGenerationStatus(
            QuizGenerationState state,
            String message,
            Long quizId
    ) {}
}
