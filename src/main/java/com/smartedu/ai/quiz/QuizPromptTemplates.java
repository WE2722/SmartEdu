package com.smartedu.ai.quiz;

import com.smartedu.quiz.Difficulty;

/**
 * Prompt templates for quiz generation.
 */
public final class QuizPromptTemplates {
    
    private QuizPromptTemplates() {}
    
    /**
     * System prompt for quiz generation.
     */
    public static final String SYSTEM_PROMPT = """
        You are an expert educational quiz generator. Your role is to create high-quality, 
        pedagogically sound multiple-choice questions based on provided course content.
        
        Guidelines:
        1. Questions should test understanding, not just memorization
        2. All options should be plausible to avoid obvious elimination
        3. Avoid "all of the above" or "none of the above" options
        4. Explanations should be educational and help learners understand why the correct answer is right
        5. Questions should be clear and unambiguous
        6. Difficulty should match the requested level
        
        You MUST respond with valid JSON only, no additional text.
        """;
    
    /**
     * Generate the quiz generation prompt.
     */
    public static String generateQuizPrompt(String courseContent, Difficulty difficulty, 
                                            int questionCount, String topic) {
        String difficultyGuide = getDifficultyGuide(difficulty);
        
        return String.format("""
            Based on the following course content, generate %d multiple-choice questions at %s difficulty level.
            %s
            
            %s
            
            === COURSE CONTENT ===
            %s
            === END CONTENT ===
            
            Generate exactly %d questions in the following JSON format:
            {
              "questions": [
                {
                  "question": "The question text",
                  "options": ["Option A", "Option B", "Option C", "Option D"],
                  "correctIndex": 0,
                  "explanation": "Why this answer is correct"
                }
              ]
            }
            
            Remember:
            - correctIndex is 0-based (0 for first option, 1 for second, etc.)
            - Each question must have exactly 4 options
            - Provide clear, educational explanations
            - Respond with JSON only, no markdown formatting
            """,
                questionCount,
                difficulty.name(),
                topic != null && !topic.isBlank() ? "Focus on the topic: " + topic : "",
                difficultyGuide,
                courseContent,
                questionCount
        );
    }
    
    /**
     * Get difficulty-specific guidelines.
     */
    private static String getDifficultyGuide(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> """
                EASY DIFFICULTY GUIDELINES:
                - Focus on fundamental concepts and definitions
                - Questions should test basic understanding
                - Avoid complex scenarios or edge cases
                - Use straightforward language
                - Correct answers should be relatively clear to someone who studied the material
                """;
            case MEDIUM -> """
                MEDIUM DIFFICULTY GUIDELINES:
                - Test application of concepts, not just recall
                - Include some questions that require connecting multiple ideas
                - Use realistic scenarios where appropriate
                - Distractors should be plausible but distinguishable
                - Require understanding beyond surface-level
                """;
            case HARD -> """
                HARD DIFFICULTY GUIDELINES:
                - Focus on deep understanding and analysis
                - Include questions that require synthesis of multiple concepts
                - Test edge cases and nuanced understanding
                - Use complex scenarios that mirror real-world applications
                - Distractors should be very plausible, requiring careful analysis
                - May include questions about trade-offs, best practices, or optimization
                """;
        };
    }
    
    /**
     * Prompt for regenerating a specific question.
     */
    public static String regenerateQuestionPrompt(String originalQuestion, String feedback, 
                                                   String courseContent, Difficulty difficulty) {
        return String.format("""
            The following question needs to be improved based on feedback:
            
            ORIGINAL QUESTION:
            %s
            
            FEEDBACK:
            %s
            
            COURSE CONTENT FOR REFERENCE:
            %s
            
            Generate an improved question at %s difficulty level in JSON format:
            {
              "question": "The improved question text",
              "options": ["Option A", "Option B", "Option C", "Option D"],
              "correctIndex": 0,
              "explanation": "Why this answer is correct"
            }
            
            Respond with JSON only.
            """,
                originalQuestion,
                feedback,
                courseContent,
                difficulty.name()
        );
    }
    
    /**
     * Prompt for generating explanations for incorrect answers.
     */
    public static String generateExplanationsPrompt(String question, String[] options, 
                                                     int correctIndex, String baseExplanation) {
        StringBuilder sb = new StringBuilder();
        sb.append("Question: ").append(question).append("\n\nOptions:\n");
        for (int i = 0; i < options.length; i++) {
            sb.append(i).append(". ").append(options[i]);
            if (i == correctIndex) sb.append(" (CORRECT)");
            sb.append("\n");
        }
        
        return String.format("""
            For the following question, provide brief explanations for why each incorrect option is wrong:
            
            %s
            
            Base explanation for correct answer: %s
            
            Respond in JSON format:
            {
              "explanations": {
                "0": "Why option 0 is correct/incorrect",
                "1": "Why option 1 is correct/incorrect",
                "2": "Why option 2 is correct/incorrect",
                "3": "Why option 3 is correct/incorrect"
              }
            }
            """,
                sb.toString(),
                baseExplanation
        );
    }
}
