package com.smartedu.ai.quiz;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for LLM quiz generation responses.
 * Handles JSON extraction and validation.
 */
@Component
public class QuizResponseParser {
    
    private static final Logger logger = LoggerFactory.getLogger(QuizResponseParser.class);
    private static final Pattern JSON_PATTERN = Pattern.compile("\\{[\\s\\S]*\\}");
    
    private final ObjectMapper objectMapper;
    
    public QuizResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }
    
    /**
     * Parse the LLM response into quiz questions.
     * 
     * @param response The raw LLM response
     * @return Parsed quiz response
     * @throws QuizParseException if parsing fails
     */
    public QuizResponse parse(String response) throws QuizParseException {
        if (response == null || response.isBlank()) {
            throw new QuizParseException("Empty response from LLM");
        }
        
        // Extract JSON from response (in case there's extra text)
        String json = extractJson(response);
        
        try {
            QuizResponse quizResponse = objectMapper.readValue(json, QuizResponse.class);
            validateResponse(quizResponse);
            return quizResponse;
        } catch (JsonProcessingException e) {
            logger.error("Failed to parse quiz JSON: {}", e.getMessage());
            throw new QuizParseException("Failed to parse quiz response: " + e.getMessage(), e);
        }
    }
    
    /**
     * Try to parse, returning empty response on failure.
     */
    public QuizResponse parseSafe(String response) {
        try {
            return parse(response);
        } catch (QuizParseException e) {
            logger.warn("Failed to parse quiz response, returning empty: {}", e.getMessage());
            return new QuizResponse(List.of());
        }
    }
    
    /**
     * Extract JSON from potentially mixed content.
     */
    private String extractJson(String response) throws QuizParseException {
        // Remove markdown code blocks if present
        String cleaned = response
                .replaceAll("```json\\s*", "")
                .replaceAll("```\\s*", "")
                .trim();
        
        // Try to find JSON object
        Matcher matcher = JSON_PATTERN.matcher(cleaned);
        if (matcher.find()) {
            return matcher.group();
        }
        
        // If no JSON found, assume the whole response is JSON
        if (cleaned.startsWith("{")) {
            return cleaned;
        }
        
        throw new QuizParseException("No valid JSON found in response");
    }
    
    /**
     * Validate the parsed response.
     */
    private void validateResponse(QuizResponse response) throws QuizParseException {
        if (response.questions() == null || response.questions().isEmpty()) {
            throw new QuizParseException("No questions found in response");
        }
        
        List<String> errors = new ArrayList<>();
        
        for (int i = 0; i < response.questions().size(); i++) {
            ParsedQuestion q = response.questions().get(i);
            String prefix = "Question " + (i + 1) + ": ";
            
            if (q.question() == null || q.question().isBlank()) {
                errors.add(prefix + "Missing question text");
            }
            
            if (q.options() == null || q.options().size() < 2) {
                errors.add(prefix + "Must have at least 2 options");
            } else if (q.options().size() != 4) {
                // Warning, not error - we can work with different option counts
                logger.warn("{}Expected 4 options, got {}", prefix, q.options().size());
            }
            
            if (q.options() != null && (q.correctIndex() < 0 || q.correctIndex() >= q.options().size())) {
                errors.add(prefix + "Invalid correctIndex: " + q.correctIndex());
            }
        }
        
        if (!errors.isEmpty()) {
            throw new QuizParseException("Validation errors: " + String.join("; ", errors));
        }
    }
    
    /**
     * Quiz response structure.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record QuizResponse(
            @JsonProperty("questions") List<ParsedQuestion> questions
    ) {}
    
    /**
     * Parsed question structure.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParsedQuestion(
            @JsonProperty("question") String question,
            @JsonProperty("options") List<String> options,
            @JsonProperty("correctIndex") int correctIndex,
            @JsonProperty("explanation") String explanation
    ) {}
    
    /**
     * Exception for quiz parsing errors.
     */
    public static class QuizParseException extends Exception {
        public QuizParseException(String message) {
            super(message);
        }
        
        public QuizParseException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
