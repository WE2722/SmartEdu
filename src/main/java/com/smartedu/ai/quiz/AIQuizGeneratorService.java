package com.smartedu.ai.quiz;

import com.smartedu.ai.llm.LLMService;
import com.smartedu.ai.llm.LLMService.ChatMessage;
import com.smartedu.ai.quiz.QuizResponseParser.ParsedQuestion;
import com.smartedu.ai.quiz.QuizResponseParser.QuizParseException;
import com.smartedu.ai.quiz.QuizResponseParser.QuizResponse;
import com.smartedu.ai.rag.RAGService;
import com.smartedu.course.Course;
import com.smartedu.course.CourseService;
import com.smartedu.quiz.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for generating quizzes using AI (LLM + RAG).
 */
@Service
public class AIQuizGeneratorService {
    
    private static final Logger logger = LoggerFactory.getLogger(AIQuizGeneratorService.class);
    private static final int MAX_CONTEXT_TOKENS = 2000;
    private static final int MAX_RETRIES = 3;
    
    private final LLMService llmService;
    private final RAGService ragService;
    private final QuizResponseParser responseParser;
    private final CourseService courseService;
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    
    public AIQuizGeneratorService(LLMService llmService,
                                   RAGService ragService,
                                   QuizResponseParser responseParser,
                                   CourseService courseService,
                                   QuizRepository quizRepository,
                                   QuestionRepository questionRepository) {
        this.llmService = llmService;
        this.ragService = ragService;
        this.responseParser = responseParser;
        this.courseService = courseService;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
    }
    
    /**
     * Generate a quiz using AI.
     * 
     * @param courseId The course to generate quiz for
     * @param difficulty The difficulty level
     * @param questionCount Number of questions to generate
     * @param topic Optional topic to focus on
     * @return The generated quiz
     */
    @Transactional
    public Quiz generateQuiz(Long courseId, Difficulty difficulty, int questionCount, String topic) {
        logger.info("Generating {} question quiz for course {} at {} difficulty", 
                questionCount, courseId, difficulty);
        
        Course course = courseService.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));
        
        // Get relevant content using RAG
        String context = getContextForQuiz(courseId, topic);
        
        if (context.isBlank()) {
            logger.warn("No content available for course {}, using course description", courseId);
            context = course.getDescription() != null ? course.getDescription() : 
                    "Course: " + course.getTitle();
        }
        
        // Generate questions using LLM
        List<ParsedQuestion> parsedQuestions = generateQuestionsWithRetry(
                context, difficulty, questionCount, topic);
        
        if (parsedQuestions.isEmpty()) {
            throw new QuizGenerationException("Failed to generate questions after " + MAX_RETRIES + " attempts");
        }
        
        // Create and save quiz
        Quiz quiz = createQuiz(course, difficulty, parsedQuestions, topic);
        
        logger.info("Generated quiz {} with {} questions", quiz.getId(), quiz.getQuestions().size());
        return quiz;
    }
    
    /**
     * Generate quiz with default topic (null).
     */
    @Transactional
    public Quiz generateQuiz(Long courseId, Difficulty difficulty, int questionCount) {
        return generateQuiz(courseId, difficulty, questionCount, null);
    }
    
    /**
     * Get context from RAG or course content.
     */
    private String getContextForQuiz(Long courseId, String topic) {
        // Try RAG first
        if (ragService.isCourseIndexed(courseId)) {
            String query = topic != null && !topic.isBlank() ? topic : "main concepts and key topics";
            return ragService.getContextForQuiz(courseId, query, MAX_CONTEXT_TOKENS);
        }
        
        // Fall back to raw course content
        Course course = courseService.findById(courseId).orElse(null);
        if (course != null && course.getContent() != null) {
            String content = course.getContent();
            // Truncate if too long
            if (content.length() > MAX_CONTEXT_TOKENS * 4) {
                content = content.substring(0, MAX_CONTEXT_TOKENS * 4);
            }
            return content;
        }
        
        return "";
    }
    
    /**
     * Generate questions with retry logic.
     */
    private List<ParsedQuestion> generateQuestionsWithRetry(String context, Difficulty difficulty, 
                                                             int questionCount, String topic) {
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                String prompt = QuizPromptTemplates.generateQuizPrompt(
                        context, difficulty, questionCount, topic);
                
                List<ChatMessage> messages = List.of(
                        ChatMessage.system(QuizPromptTemplates.SYSTEM_PROMPT),
                        ChatMessage.user(prompt)
                );
                
                String response = llmService.chat(messages);
                QuizResponse quizResponse = responseParser.parse(response);
                
                if (quizResponse.questions() != null && !quizResponse.questions().isEmpty()) {
                    logger.debug("Successfully generated {} questions on attempt {}", 
                            quizResponse.questions().size(), attempt);
                    return quizResponse.questions();
                }
                
            } catch (QuizParseException e) {
                logger.warn("Attempt {} failed to parse quiz response: {}", attempt, e.getMessage());
            } catch (Exception e) {
                logger.error("Attempt {} failed with error: {}", attempt, e.getMessage());
            }
            
            if (attempt < MAX_RETRIES) {
                try {
                    Thread.sleep(1000 * attempt); // Exponential backoff
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        
        return List.of();
    }
    
    /**
     * Create quiz entity from parsed questions.
     */
    private Quiz createQuiz(Course course, Difficulty difficulty, 
                            List<ParsedQuestion> parsedQuestions, String topic) {
        Quiz quiz = new Quiz();
        quiz.setTitle(generateQuizTitle(course, difficulty, topic));
        quiz.setDescription(generateQuizDescription(course, difficulty, parsedQuestions.size()));
        quiz.setCourse(course);
        quiz.setDifficulty(difficulty);
        quiz.setTimeLimit(parsedQuestions.size() * 2); // 2 minutes per question
        quiz.setPassingScore((int) Math.ceil(parsedQuestions.size() * 0.6));
        quiz.setActive(true);
        quiz.setAiGenerated(true);
        quiz.setCreatedAt(LocalDateTime.now());
        quiz.setUpdatedAt(LocalDateTime.now());
        
        quiz = quizRepository.save(quiz);
        
        // Create questions
        List<Question> questions = new ArrayList<>();
        for (int i = 0; i < parsedQuestions.size(); i++) {
            ParsedQuestion pq = parsedQuestions.get(i);
            
            Question question = new Question();
            question.setQuiz(quiz);
            question.setQuestionText(pq.question());
            question.setOptions(pq.options());
            question.setCorrectOptionIndex(pq.correctIndex());
            question.setExplanation(pq.explanation());
            question.setPoints(1);
            question.setOrderIndex(i + 1);
            
            questions.add(questionRepository.save(question));
        }
        
        quiz.setQuestions(questions);
        return quiz;
    }
    
    /**
     * Generate quiz title.
     */
    private String generateQuizTitle(Course course, Difficulty difficulty, String topic) {
        StringBuilder title = new StringBuilder();
        title.append(course.getCode()).append(" - ");
        
        if (topic != null && !topic.isBlank()) {
            title.append(topic).append(" ");
        }
        
        title.append("(").append(difficulty.name()).append(")");
        return title.toString();
    }
    
    /**
     * Generate quiz description.
     */
    private String generateQuizDescription(Course course, Difficulty difficulty, int questionCount) {
        return String.format("AI-generated %s-level quiz for %s with %d questions.", 
                difficulty.name().toLowerCase(), course.getTitle(), questionCount);
    }
    
    /**
     * Check if AI quiz generation is available.
     */
    public boolean isAvailable() {
        return llmService.isAvailable();
    }
    
    /**
     * Check if a course is ready for AI quiz generation.
     * A course is ready if it has content indexed in the RAG system.
     */
    public boolean isCourseReady(Long courseId) {
        try {
            Course course = courseService.findById(courseId).orElse(null);
            if (course == null) {
                return false;
            }
            // Check if RAG has indexed content for this course
            return ragService.isCourseIndexed(courseId);
        } catch (Exception e) {
            logger.warn("Error checking course readiness: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * Regenerate a single question in an existing quiz.
     */
    @Transactional
    public Question regenerateQuestion(Long quizId, int questionIndex) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found: " + quizId));
        
        if (questionIndex < 0 || questionIndex >= quiz.getQuestions().size()) {
            throw new IllegalArgumentException("Invalid question index: " + questionIndex);
        }
        
        Question existingQuestion = quiz.getQuestions().get(questionIndex);
        Course course = quiz.getCourse();
        
        // Get context for regeneration
        String context = getContextForQuiz(course.getId(), existingQuestion.getQuestionText());
        
        // Generate a single new question
        List<ParsedQuestion> newQuestions = generateQuestionsWithRetry(
                context, quiz.getDifficulty(), 1, null);
        
        if (newQuestions.isEmpty()) {
            return null;
        }
        
        // Update the existing question
        ParsedQuestion parsed = newQuestions.get(0);
        existingQuestion.setQuestionText(parsed.question());
        existingQuestion.setOptions(parsed.options());
        existingQuestion.setCorrectOptionIndex(parsed.correctIndex());
        existingQuestion.setExplanation(parsed.explanation());
        
        return questionRepository.save(existingQuestion);
    }
    
    /**
     * Exception for quiz generation failures.
     */
    public static class QuizGenerationException extends RuntimeException {
        public QuizGenerationException(String message) {
            super(message);
        }
        
        public QuizGenerationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
