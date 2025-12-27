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
import org.springframework.transaction.annotation.Transactional;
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
@Transactional(readOnly = true)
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
        
        // Use eager-loading to avoid LazyInitializationException
        List<Enrollment> enrollments = enrollmentService.findByStudentIdWithCourse(student.getId()).stream()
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
        
        // Verify enrollment (use eager-loading to avoid LazyInitializationException)
        boolean isEnrolled = enrollmentService.findByStudentIdWithCourse(student.getId()).stream()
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
        
        // Validate question count (1-50)
        if (questionCount < 1) questionCount = 1;
        if (questionCount > 50) questionCount = 50;
        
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
    @Transactional
    public ResponseEntity<Map<String, Object>> generateQuizAsync(
            @PathVariable Long courseId,
            @RequestParam(defaultValue = "MEDIUM") Difficulty difficulty,
            @RequestParam(defaultValue = "5") int questionCount,
            @RequestParam(required = false) String topic,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        Map<String, Object> response = new HashMap<>();
        
        // Validate question count (1-50)
        if (questionCount < 1) questionCount = 1;
        if (questionCount > 50) questionCount = 50;
        final int finalQuestionCount = questionCount;
        
        try {
            User student = userService.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new IllegalStateException("User not found"));
            
            Course course = courseService.findById(courseId)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));
            
            String trackingId = "gen-" + System.currentTimeMillis() + "-" + student.getId();
            
            // Initialize status
            generationStatus.put(trackingId, new QuizGenerationStatus(
                    QuizGenerationState.PROCESSING, "Starting quiz generation...", null));
            
            final String finalTopic = topic != null && !topic.isBlank() ? topic : course.getTitle();
            final Long finalCourseId = courseId;
            
            // Start async generation
            CompletableFuture.runAsync(() -> {
                try {
                    generationStatus.put(trackingId, new QuizGenerationStatus(
                            QuizGenerationState.PROCESSING, "Retrieving relevant content...", null));
                    
                    Quiz quiz = aiQuizGeneratorService.generateQuiz(
                            finalCourseId,
                            difficulty,
                            finalQuestionCount,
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
            
            response.put("trackingId", trackingId);
            response.put("status", "PROCESSING");
            response.put("message", "Quiz generation started");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Failed to start async quiz generation", e);
            response.put("status", "FAILED");
            response.put("message", "Failed to start quiz generation: " + e.getMessage());
            response.put("trackingId", null);
            return ResponseEntity.badRequest().body(response);
        }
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
        
        // Use eager loading to fetch quiz with questions and course
        Quiz quiz = quizService.findByIdWithQuestions(quizId)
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
     * Implements the Agent Assessment & Progression logic from the master plan:
     * If Difficulty == HARD AND Score > 75% -> Mark enrollment as VALIDATED
     */
    @PostMapping("/submit/{attemptId}")
    @Transactional
    public String submitQuiz(@PathVariable Long attemptId,
                             @RequestParam Map<String, String> allParams,
                             @AuthenticationPrincipal UserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        logger.info("=== QUIZ SUBMISSION START === attemptId={}", attemptId);
        logger.debug("Form parameters received: {}", allParams);
        
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        // Use eager loading to get quiz with questions
        QuizAttempt attempt = quizAttemptService.findByIdWithQuizAndQuestions(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        
        // Verify ownership
        if (!attempt.getStudent().getId().equals(student.getId())) {
            logger.warn("Unauthorized quiz submission attempt by {} for attemptId={}", 
                    userDetails.getUsername(), attemptId);
            redirectAttributes.addFlashAttribute("error", "You don't have permission to submit this quiz.");
            return "redirect:/student/quizzes";
        }
        
        // Calculate score
        Quiz quiz = attempt.getQuiz();
        int score = 0;
        int maxScore = 0;
        
        logger.info("Quiz has {} questions", quiz.getQuestions().size());
        
        for (Question question : quiz.getQuestions()) {
            maxScore += question.getPoints();
            String answerKey = "answer_" + question.getId();
            String answerValue = allParams.get(answerKey);
            
            logger.debug("Question ID={}, correctIndex={}, userAnswer={}", 
                    question.getId(), question.getCorrectOptionIndex(), answerValue);
            
            if (answerValue != null) {
                try {
                    int selectedOption = Integer.parseInt(answerValue);
                    boolean isCorrect = selectedOption == question.getCorrectOptionIndex();
                    logger.debug("  -> selectedOption={}, isCorrect={}", selectedOption, isCorrect);
                    if (isCorrect) {
                        score += question.getPoints();
                    }
                } catch (NumberFormatException e) {
                    logger.warn("Invalid answer format for question {}: {}", question.getId(), answerValue);
                }
            } else {
                logger.debug("  -> No answer provided");
            }
        }
        
        logger.info("Score calculated: {}/{} (passing={})", score, maxScore, quiz.getPassingScore());
        
        // Complete the attempt with full scoring details
        quizAttemptService.completeAttempt(attemptId, score, maxScore, quiz.getPassingScore());
        
        logger.info("=== QUIZ SUBMISSION COMPLETE === attemptId={}, score={}/{}", attemptId, score, maxScore);
        
        // Agent Decision Logic (as specified in master plan):
        // If Difficulty == HARD AND Score > 75% -> Update Enrollment.status = VALIDATED
        double percentage = maxScore > 0 ? (score * 100.0) / maxScore : 0;
        if (attempt.getDifficulty() == Difficulty.HARD && percentage > 75) {
            // Course completed! Update enrollment status to VALIDATED
            Long courseId = quiz.getCourse().getId();
            enrollmentService.findByStudentAndCourse(student.getId(), courseId)
                    .ifPresent(enrollment -> {
                        if (enrollment.getStatus() == EnrollmentStatus.ACTIVE) {
                            enrollmentService.updateStatus(enrollment.getId(), EnrollmentStatus.COMPLETED);
                            logger.info("Student {} completed course {} with HARD quiz score {}%", 
                                    student.getEmail(), courseId, (int) percentage);
                        }
                    });
        }
        
        return "redirect:/student/quizzes/result/" + attemptId;
    }
    
    /**
     * Show quiz result.
     * Displays the Agent's assessment and course completion status.
     */
    @GetMapping("/result/{attemptId}")
    public String showResult(@PathVariable Long attemptId,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        // Use eager loading to fetch attempt with quiz, questions, and course
        QuizAttempt attempt = quizAttemptService.findByIdWithQuizAndQuestions(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        
        // Verify ownership
        if (!attempt.getStudent().getId().equals(student.getId())) {
            redirectAttributes.addFlashAttribute("error", "You don't have permission to view this result.");
            return "redirect:/student/quizzes";
        }
        
        Quiz quiz = attempt.getQuiz();
        int percentage = attempt.getMaxScore() > 0 
                ? (int) ((attempt.getScore() * 100.0) / attempt.getMaxScore()) 
                : 0;
        boolean passed = attempt.getScore() >= quiz.getPassingScore();
        
        // Check if course was completed (HARD + >75% as per master plan)
        boolean courseCompleted = attempt.getDifficulty() == Difficulty.HARD && percentage > 75;
        
        model.addAttribute("attempt", attempt);
        model.addAttribute("quiz", quiz);
        model.addAttribute("percentage", percentage);
        model.addAttribute("passed", passed);
        model.addAttribute("courseCompleted", courseCompleted);
        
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
    
    /**
     * Delete a quiz attempt.
     */
    @PostMapping("/delete/{attemptId}")
    @Transactional
    public String deleteAttempt(@PathVariable Long attemptId,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        QuizAttempt attempt = quizAttemptService.findByIdWithQuizAndQuestions(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        
        // Verify ownership
        if (!attempt.getStudent().getId().equals(student.getId())) {
            redirectAttributes.addFlashAttribute("error", "You don't have permission to delete this attempt.");
            return "redirect:/student/quizzes";
        }
        
        Quiz quiz = attempt.getQuiz();
        Long quizId = quiz.getId();
        boolean isAiGenerated = quiz.isAiGenerated();
        
        // Delete the attempt first
        quizAttemptService.delete(attemptId);
        logger.info("Student {} deleted quiz attempt {}", student.getEmail(), attemptId);
        
        // If it's an AI-generated quiz, also delete the quiz itself (since it's personal)
        if (isAiGenerated) {
            // Check if there are any other attempts for this quiz
            long remainingAttempts = quizAttemptService.countByQuizId(quizId);
            if (remainingAttempts == 0) {
                quizService.delete(quizId);
                logger.info("Student {} deleted AI-generated quiz {}", student.getEmail(), quizId);
            }
        }
        
        redirectAttributes.addFlashAttribute("success", "Quiz deleted successfully.");
        
        return "redirect:/student/quizzes";
    }
    
    /**
     * Retake a quiz - creates a new attempt for the same quiz.
     */
    @PostMapping("/retake/{attemptId}")
    @Transactional
    public String retakeQuiz(@PathVariable Long attemptId,
                             @AuthenticationPrincipal UserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        QuizAttempt oldAttempt = quizAttemptService.findByIdWithQuizAndQuestions(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        
        // Verify ownership
        if (!oldAttempt.getStudent().getId().equals(student.getId())) {
            redirectAttributes.addFlashAttribute("error", "You don't have permission to retake this quiz.");
            return "redirect:/student/quizzes";
        }
        
        Quiz quiz = oldAttempt.getQuiz();
        Difficulty difficulty = oldAttempt.getDifficulty() != null ? oldAttempt.getDifficulty() : Difficulty.MEDIUM;
        
        // Create a new attempt for the same quiz
        QuizAttempt newAttempt = quizAttemptService.startAttempt(quiz, student, difficulty);
        logger.info("Student {} retaking quiz {} (old attempt: {}, new attempt: {})", 
                student.getEmail(), quiz.getId(), attemptId, newAttempt.getId());
        
        return "redirect:/student/quizzes/take/" + quiz.getId();
    }
    
    /**
     * Abandon an in-progress quiz attempt (delete it).
     */
    @PostMapping("/abandon/{attemptId}")
    @Transactional
    public String abandonAttempt(@PathVariable Long attemptId,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        User student = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found"));
        
        QuizAttempt attempt = quizAttemptService.findById(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        
        // Verify ownership
        if (!attempt.getStudent().getId().equals(student.getId())) {
            redirectAttributes.addFlashAttribute("error", "You don't have permission to abandon this attempt.");
            return "redirect:/student/quizzes";
        }
        
        // Only allow abandoning in-progress attempts
        if (attempt.getCompletedAt() != null) {
            redirectAttributes.addFlashAttribute("error", "This quiz has already been completed.");
            return "redirect:/student/quizzes";
        }
        
        quizAttemptService.delete(attemptId);
        logger.info("Student {} abandoned quiz attempt {}", student.getEmail(), attemptId);
        redirectAttributes.addFlashAttribute("success", "Quiz attempt abandoned.");
        
        return "redirect:/student/quizzes";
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
