package com.smartedu.ai;

import com.smartedu.ai.config.AIProperties;
import com.smartedu.ai.llm.LLMService;
import com.smartedu.ai.quiz.AIQuizGeneratorService;
import com.smartedu.quiz.Difficulty;
import com.smartedu.quiz.Quiz;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST API controller for AI/LLM operations.
 * Provides endpoints for quiz generation, LLM testing, and AI status.
 */
@RestController
@RequestMapping("/api/ai")
public class AIApiController {
    
    private static final Logger logger = LoggerFactory.getLogger(AIApiController.class);
    
    private final AIQuizGeneratorService quizGeneratorService;
    private final LLMService llmService;
    private final AIProperties aiProperties;
    
    public AIApiController(AIQuizGeneratorService quizGeneratorService,
                           LLMService llmService,
                           AIProperties aiProperties) {
        this.quizGeneratorService = quizGeneratorService;
        this.llmService = llmService;
        this.aiProperties = aiProperties;
    }
    
    /**
     * Get AI configuration status.
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        
        status.put("llmEnabled", aiProperties.isEnabled());
        status.put("llmModel", aiProperties.getOpenai().getModel());
        status.put("embeddingModel", aiProperties.getEmbedding().getModel());
        status.put("ragTopK", aiProperties.getRag().getTopK());
        status.put("ragSimilarityThreshold", aiProperties.getRag().getSimilarityThreshold());
        
        // Check if API key is configured (don't expose the actual key)
        String apiKey = aiProperties.getOpenai().getApiKey();
        status.put("apiKeyConfigured", apiKey != null && !apiKey.isBlank() && !apiKey.equals("your-openai-api-key"));
        
        return ResponseEntity.ok(status);
    }
    
    /**
     * Test LLM connection with a simple prompt.
     */
    @PostMapping("/test")
    public ResponseEntity<Map<String, Object>> testLLM(@RequestBody(required = false) Map<String, String> request) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String prompt = request != null && request.containsKey("prompt") 
                    ? request.get("prompt") 
                    : "Say 'Hello from SmartEdu AI!' in a creative way.";
            
            logger.info("Testing LLM with prompt: {}", prompt);
            
            long startTime = System.currentTimeMillis();
            String response = llmService.generate(prompt);
            long duration = System.currentTimeMillis() - startTime;
            
            result.put("success", true);
            result.put("response", response);
            result.put("durationMs", duration);
            result.put("model", aiProperties.getOpenai().getModel());
            
        } catch (Exception e) {
            logger.error("LLM test failed", e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        
        return ResponseEntity.ok(result);
    }
    
    /**
     * Generate a quiz via API.
     */
    @PostMapping("/generate-quiz")
    public ResponseEntity<Map<String, Object>> generateQuiz(@RequestBody QuizGenerationApiRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            logger.info("API quiz generation request - Course: {}, Topic: {}, Questions: {}, Difficulty: {}",
                    request.getCourseId(), request.getTopic(), request.getNumberOfQuestions(), request.getDifficulty());
            
            long startTime = System.currentTimeMillis();
            
            Quiz quiz = quizGeneratorService.generateQuiz(
                    request.getCourseId(),
                    Difficulty.valueOf(request.getDifficulty().toUpperCase()),
                    request.getNumberOfQuestions(),
                    request.getTopic()
            );
            
            long duration = System.currentTimeMillis() - startTime;
            
            result.put("success", true);
            result.put("quizId", quiz.getId());
            result.put("title", quiz.getTitle());
            result.put("questionCount", quiz.getQuestionCount());
            result.put("difficulty", quiz.getDifficulty().name());
            result.put("aiGenerated", quiz.isAiGenerated());
            result.put("durationMs", duration);
            
        } catch (Exception e) {
            logger.error("API quiz generation failed", e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        
        return ResponseEntity.ok(result);
    }
    
    /**
     * Request DTO for API quiz generation.
     */
    public static class QuizGenerationApiRequest {
        private Long courseId;
        private String topic;
        private int numberOfQuestions = 5;
        private String difficulty = "MEDIUM";
        
        public Long getCourseId() {
            return courseId;
        }
        
        public void setCourseId(Long courseId) {
            this.courseId = courseId;
        }
        
        public String getTopic() {
            return topic;
        }
        
        public void setTopic(String topic) {
            this.topic = topic;
        }
        
        public int getNumberOfQuestions() {
            return numberOfQuestions;
        }
        
        public void setNumberOfQuestions(int numberOfQuestions) {
            this.numberOfQuestions = numberOfQuestions;
        }
        
        public String getDifficulty() {
            return difficulty;
        }
        
        public void setDifficulty(String difficulty) {
            this.difficulty = difficulty;
        }
    }
}
