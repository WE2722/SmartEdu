package com.smartedu.ai.llm;

import com.smartedu.ai.quiz.AIQuizGeneratorService;
import com.smartedu.quiz.Quiz;
import com.smartedu.quiz.Difficulty;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API controller for LLM operations.
 */
@RestController
@RequestMapping("/api/llm")
public class LLMApiController {
    
    private final AIQuizGeneratorService quizGeneratorService;
    private final LLMService llmService;
    
    public LLMApiController(AIQuizGeneratorService quizGeneratorService, LLMService llmService) {
        this.quizGeneratorService = quizGeneratorService;
        this.llmService = llmService;
    }
    
    /**
     * Generate a quiz using AI.
     */
    @PostMapping("/generate-quiz")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> generateQuiz(@RequestBody QuizGenerationRequest request) {
        try {
            Quiz quiz = quizGeneratorService.generateQuiz(
                request.courseId(),
                request.difficulty(),
                request.questionCount(),
                request.topic()
            );
            
            return ResponseEntity.ok(Map.of(
                "quizId", quiz.getId(),
                "title", quiz.getTitle(),
                "questionCount", quiz.getQuestions().size(),
                "difficulty", quiz.getDifficulty(),
                "timeLimit", quiz.getTimeLimit(),
                "message", "Quiz generated successfully"
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", e.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                "error", "Failed to generate quiz: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Check if AI quiz generation is available.
     */
    @GetMapping("/status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getStatus() {
        return ResponseEntity.ok(Map.of(
            "llmAvailable", llmService.isAvailable(),
            "provider", "openai"
        ));
    }
    
    /**
     * Check if a course is ready for AI quiz generation.
     */
    @GetMapping("/course-ready/{courseId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> isCourseReady(@PathVariable Long courseId) {
        boolean ready = quizGeneratorService.isCourseReady(courseId);
        return ResponseEntity.ok(Map.of(
            "courseId", courseId,
            "ready", ready,
            "message", ready ? "Course is indexed and ready for quiz generation" : "Course needs to be indexed first"
        ));
    }
    
    /**
     * Regenerate a single question.
     */
    @PostMapping("/regenerate-question/{quizId}/{questionIndex}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> regenerateQuestion(
            @PathVariable Long quizId,
            @PathVariable int questionIndex) {
        try {
            var question = quizGeneratorService.regenerateQuestion(quizId, questionIndex);
            if (question != null) {
                return ResponseEntity.ok(Map.of(
                    "questionId", question.getId(),
                    "questionText", question.getQuestionText(),
                    "options", question.getOptions(),
                    "message", "Question regenerated successfully"
                ));
            } else {
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Failed to regenerate question"
                ));
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                "error", e.getMessage()
            ));
        }
    }
}
