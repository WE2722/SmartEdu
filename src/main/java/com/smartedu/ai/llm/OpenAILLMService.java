package com.smartedu.ai.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartedu.ai.config.AIProperties;
import com.smartedu.quiz.Difficulty;
import com.smartedu.quiz.Question;
import com.smartedu.quiz.QuestionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * OpenAI-compatible LLM service implementation.
 * Supports OpenAI, OpenRouter, and other compatible APIs.
 */
@Service
@ConditionalOnProperty(name = "smartedu.ai.embedding.provider", havingValue = "openai", matchIfMissing = true)
public class OpenAILLMService implements LLMService {
    
    private static final Logger logger = LoggerFactory.getLogger(OpenAILLMService.class);
    private static final String DEFAULT_CHAT_URL = "https://api.openai.com/v1/chat/completions";
    
    private final AIProperties aiProperties;
    private final WebClient webClient;
    
    public OpenAILLMService(AIProperties aiProperties, WebClient.Builder webClientBuilder) {
        this.aiProperties = aiProperties;
        
        // Use custom endpoint if configured (supports OpenRouter, Azure, etc.)
        String baseUrl = aiProperties.getOpenai().getEndpoint();
        if (baseUrl == null || baseUrl.isBlank() || baseUrl.contains("/embeddings")) {
            baseUrl = DEFAULT_CHAT_URL;
        }
        
        logger.info("Initializing LLM service with endpoint: {}", baseUrl);
        
        WebClient.Builder builder = webClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + aiProperties.getOpenai().getApiKey())
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        
        // Add OpenRouter-specific headers if using OpenRouter
        if (baseUrl.contains("openrouter.ai")) {
            builder.defaultHeader("HTTP-Referer", "https://smartedu.app")
                   .defaultHeader("X-Title", "SmartEdu Platform");
        }
        
        this.webClient = builder.build();
    }
    
    @Override
    public String generate(String prompt) {
        return generate(prompt, 
                aiProperties.getOpenai().getTemperature(), 
                aiProperties.getOpenai().getMaxTokens());
    }
    
    @Override
    public CompletableFuture<String> generateAsync(String prompt) {
        return CompletableFuture.supplyAsync(() -> generate(prompt));
    }
    
    @Override
    @SuppressWarnings("unchecked")
    public String generate(String prompt, double temperature, int maxTokens) {
        if (!isAvailable()) {
            logger.warn("OpenAI API not configured, returning mock response");
            return generateMockResponse(prompt);
        }
        
        try {
            List<Map<String, String>> messages = List.of(
                    Map.of("role", "user", "content", prompt)
            );
            
            Map<String, Object> request = Map.of(
                    "model", aiProperties.getOpenai().getModel(),
                    "messages", messages,
                    "temperature", temperature,
                    "max_tokens", maxTokens
            );
            
            Map<String, Object> response = webClient.post()
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
            
            if (response == null || !response.containsKey("choices")) {
                logger.error("Invalid response from OpenAI API");
                return generateMockResponse(prompt);
            }
            
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices.isEmpty()) {
                return generateMockResponse(prompt);
            }
            
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            String content = (String) message.get("content");
            
            logger.debug("Generated response with {} chars", content.length());
            return content;
            
        } catch (Exception e) {
            logger.error("Error calling OpenAI API: {}", e.getMessage());
            return generateMockResponse(prompt);
        }
    }
    
    @Override
    @SuppressWarnings("unchecked")
    public String chat(List<ChatMessage> messages) {
        if (!isAvailable()) {
            return generateMockResponse(messages.get(messages.size() - 1).content());
        }
        
        try {
            List<Map<String, String>> apiMessages = messages.stream()
                    .map(m -> Map.of("role", m.role(), "content", m.content()))
                    .toList();
            
            Map<String, Object> request = Map.of(
                    "model", aiProperties.getOpenai().getModel(),
                    "messages", apiMessages,
                    "temperature", aiProperties.getOpenai().getTemperature(),
                    "max_tokens", aiProperties.getOpenai().getMaxTokens()
            );
            
            Map<String, Object> response = webClient.post()
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
            
            if (response == null || !response.containsKey("choices")) {
                return generateMockResponse("chat");
            }
            
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            return (String) message.get("content");
            
        } catch (Exception e) {
            logger.error("Error in chat completion: {}", e.getMessage());
            return generateMockResponse("chat");
        }
    }
    
    @Override
    public boolean isAvailable() {
        String apiKey = aiProperties.getOpenai().getApiKey();
        return apiKey != null && !apiKey.isBlank() && !apiKey.equals("your-api-key-here");
    }
    
    @Override
    public String getModelName() {
        return aiProperties.getOpenai().getModel();
    }
    
    @Override
    public List<Question> generateQuizQuestions(String context, String topic, Difficulty difficulty, int questionCount) {
        logger.info("Generating {} {} questions for topic: {}", questionCount, difficulty, topic);
        
        String prompt = buildQuizPrompt(context, topic, difficulty, questionCount);
        String response = generate(prompt, 0.7, 2000);
        
        return parseQuestionsFromJson(response, difficulty);
    }
    
    @Override
    public Question generateQuestion(String context, Difficulty difficulty) {
        List<Question> questions = generateQuizQuestions(context, null, difficulty, 1);
        return questions.isEmpty() ? null : questions.get(0);
    }
    
    /**
     * Build a prompt for quiz generation.
     */
    private String buildQuizPrompt(String context, String topic, Difficulty difficulty, int questionCount) {
        String topicInstruction = (topic != null && !topic.isBlank()) 
                ? "Focus specifically on the topic: " + topic + ".\n" 
                : "";
        
        String difficultyGuidance = switch (difficulty) {
            case EASY -> "Questions should test basic understanding and recall of key concepts.";
            case MEDIUM -> "Questions should test comprehension and ability to apply concepts.";
            case HARD -> "Questions should test analysis, synthesis, and critical thinking about the material.";
        };
        
        return """
            Based on the following course content, generate exactly %d multiple-choice questions.
            
            %s
            Difficulty Level: %s
            %s
            
            COURSE CONTENT:
            %s
            
            Generate questions in the following JSON format:
            {
              "questions": [
                {
                  "question": "The question text",
                  "options": ["Option A", "Option B", "Option C", "Option D"],
                  "correctIndex": 0,
                  "explanation": "Why the correct answer is correct"
                }
              ]
            }
            
            Requirements:
            - Each question must have exactly 4 options
            - correctIndex is 0-based (0, 1, 2, or 3)
            - Questions must be based on the provided content
            - Provide clear explanations for the correct answers
            - Return ONLY valid JSON, no additional text
            """.formatted(questionCount, topicInstruction, difficulty, difficultyGuidance, context);
    }
    
    /**
     * Parse questions from LLM JSON response.
     */
    private List<Question> parseQuestionsFromJson(String jsonResponse, Difficulty difficulty) {
        List<Question> questions = new ArrayList<>();
        ObjectMapper mapper = new ObjectMapper();
        
        try {
            // Extract JSON from response (handle markdown code blocks)
            String json = extractJson(jsonResponse);
            JsonNode root = mapper.readTree(json);
            JsonNode questionsNode = root.get("questions");
            
            if (questionsNode != null && questionsNode.isArray()) {
                for (JsonNode qNode : questionsNode) {
                    Question question = new Question();
                    question.setText(qNode.get("question").asText());
                    question.setQuestionType(QuestionType.MULTIPLE_CHOICE);
                    question.setDifficulty(difficulty);
                    question.setPoints(difficulty == Difficulty.HARD ? 3 : (difficulty == Difficulty.MEDIUM ? 2 : 1));
                    
                    // Parse options
                    List<String> options = new ArrayList<>();
                    JsonNode optionsNode = qNode.get("options");
                    if (optionsNode != null && optionsNode.isArray()) {
                        for (JsonNode opt : optionsNode) {
                            options.add(opt.asText());
                        }
                    }
                    question.setOptions(options);
                    
                    // Parse correct answer
                    int correctIndex = qNode.get("correctIndex").asInt(0);
                    question.setCorrectOption(correctIndex);
                    
                    // Parse explanation
                    JsonNode explanationNode = qNode.get("explanation");
                    if (explanationNode != null) {
                        question.setExplanation(explanationNode.asText());
                    }
                    
                    questions.add(question);
                }
            }
        } catch (Exception e) {
            logger.error("Error parsing quiz JSON: {}", e.getMessage());
            // Return mock questions on parse failure
            questions = createMockQuestions(difficulty, 3);
        }
        
        return questions;
    }
    
    /**
     * Extract JSON from potential markdown code block.
     */
    private String extractJson(String response) {
        if (response.contains("```json")) {
            int start = response.indexOf("```json") + 7;
            int end = response.indexOf("```", start);
            if (end > start) {
                return response.substring(start, end).trim();
            }
        } else if (response.contains("```")) {
            int start = response.indexOf("```") + 3;
            int end = response.indexOf("```", start);
            if (end > start) {
                return response.substring(start, end).trim();
            }
        }
        return response.trim();
    }
    
    /**
     * Create mock questions for fallback.
     */
    private List<Question> createMockQuestions(Difficulty difficulty, int count) {
        List<Question> questions = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Question q = new Question();
            q.setText("Sample question " + (i + 1) + " about the course content?");
            q.setQuestionType(QuestionType.MULTIPLE_CHOICE);
            q.setDifficulty(difficulty);
            q.setPoints(1);
            q.setOptions(List.of("Option A", "Option B", "Option C", "Option D"));
            q.setCorrectOption(0);
            q.setExplanation("This is the correct answer based on the course material.");
            questions.add(q);
        }
        return questions;
    }
    
    /**
     * Generate a mock response for development/testing.
     */
    private String generateMockResponse(String prompt) {
        // Return a mock quiz JSON for quiz generation prompts
        if (prompt.toLowerCase().contains("quiz") || prompt.toLowerCase().contains("question")) {
            return getMockQuizJson();
        }
        return "This is a mock response. Configure your OpenAI API key to get real responses.";
    }
    
    private String getMockQuizJson() {
        return """
            {
              "questions": [
                {
                  "question": "What is the primary purpose of this concept?",
                  "options": [
                    "To provide a structured approach",
                    "To increase complexity",
                    "To reduce functionality",
                    "To eliminate all features"
                  ],
                  "correctIndex": 0,
                  "explanation": "The primary purpose is to provide a structured approach that enhances understanding and application."
                },
                {
                  "question": "Which of the following best describes the key benefit?",
                  "options": [
                    "Increased difficulty",
                    "Improved efficiency and clarity",
                    "Higher costs",
                    "More confusion"
                  ],
                  "correctIndex": 1,
                  "explanation": "The key benefit is improved efficiency and clarity in implementation."
                },
                {
                  "question": "When should this technique be applied?",
                  "options": [
                    "Never",
                    "Only in emergencies",
                    "When dealing with relevant scenarios",
                    "Randomly"
                  ],
                  "correctIndex": 2,
                  "explanation": "This technique should be applied when dealing with relevant scenarios that match its intended use cases."
                }
              ]
            }
            """;
    }
}
