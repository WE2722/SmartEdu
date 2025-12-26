package com.smartedu.ai.llm;

import com.smartedu.quiz.Difficulty;
import com.smartedu.quiz.Question;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Interface for LLM (Large Language Model) services.
 * Abstracts the LLM provider (OpenAI, Azure OpenAI, etc.)
 */
public interface LLMService {
    
    /**
     * Generate a completion for the given prompt.
     * 
     * @param prompt The prompt to complete
     * @return The generated text
     */
    String generate(String prompt);
    
    /**
     * Generate a completion asynchronously.
     * 
     * @param prompt The prompt to complete
     * @return Future containing the generated text
     */
    CompletableFuture<String> generateAsync(String prompt);
    
    /**
     * Generate with specific parameters.
     * 
     * @param prompt The prompt
     * @param temperature Randomness (0.0 - 1.0)
     * @param maxTokens Maximum tokens to generate
     * @return The generated text
     */
    String generate(String prompt, double temperature, int maxTokens);
    
    /**
     * Generate a chat completion with message history.
     * 
     * @param messages List of chat messages
     * @return The assistant's response
     */
    String chat(List<ChatMessage> messages);
    
    /**
     * Generate quiz questions from context.
     *
     * @param context The course context from RAG
     * @param topic Optional topic focus
     * @param difficulty Difficulty level
     * @param questionCount Number of questions to generate
     * @return List of generated questions
     */
    List<Question> generateQuizQuestions(String context, String topic, Difficulty difficulty, int questionCount);
    
    /**
     * Generate a single question from context.
     *
     * @param context The course context from RAG
     * @param difficulty Difficulty level
     * @return Generated question
     */
    Question generateQuestion(String context, Difficulty difficulty);
    
    /**
     * Check if the service is available.
     * 
     * @return true if the service can be used
     */
    boolean isAvailable();
    
    /**
     * Get the model name being used.
     * 
     * @return Model identifier
     */
    String getModelName();
    
    /**
     * Chat message record for conversation history.
     */
    record ChatMessage(String role, String content) {
        public static ChatMessage system(String content) {
            return new ChatMessage("system", content);
        }
        
        public static ChatMessage user(String content) {
            return new ChatMessage("user", content);
        }
        
        public static ChatMessage assistant(String content) {
            return new ChatMessage("assistant", content);
        }
    }
}
