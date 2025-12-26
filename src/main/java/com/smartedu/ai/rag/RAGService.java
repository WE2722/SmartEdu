package com.smartedu.ai.rag;

import com.smartedu.ai.config.AIProperties;
import com.smartedu.ai.embedding.EmbeddingService;
import com.smartedu.course.Course;
import com.smartedu.course.CourseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * RAG (Retrieval-Augmented Generation) Service.
 * Handles document indexing and semantic search for course content.
 */
@Service
@Transactional(readOnly = true)
public class RAGService {
    
    private static final Logger logger = LoggerFactory.getLogger(RAGService.class);
    
    private final DocumentChunkRepository chunkRepository;
    private final DocumentChunkingService chunkingService;
    private final EmbeddingService embeddingService;
    private final CourseService courseService;
    private final AIProperties aiProperties;
    
    public RAGService(DocumentChunkRepository chunkRepository,
                      DocumentChunkingService chunkingService,
                      EmbeddingService embeddingService,
                      CourseService courseService,
                      AIProperties aiProperties) {
        this.chunkRepository = chunkRepository;
        this.chunkingService = chunkingService;
        this.embeddingService = embeddingService;
        this.courseService = courseService;
        this.aiProperties = aiProperties;
    }
    
    /**
     * Index a course's content for RAG.
     * Chunks the content, generates embeddings, and stores in database.
     */
    @Transactional
    public IndexingResult indexCourse(Long courseId) {
        logger.info("Starting indexing for course {}", courseId);
        
        Course course = courseService.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));
        
        String content = course.getContent();
        if (content == null || content.isBlank()) {
            logger.warn("Course {} has no content to index", courseId);
            return new IndexingResult(courseId, 0, 0, "No content to index");
        }
        
        // Delete existing chunks for this course
        chunkRepository.deleteByCourseId(courseId);
        
        // Chunk the document
        List<DocumentChunkingService.ChunkResult> chunkResults = chunkingService.chunkDocument(content);
        
        if (chunkResults.isEmpty()) {
            return new IndexingResult(courseId, 0, 0, "No chunks created");
        }
        
        // Generate embeddings in batches
        List<String> texts = chunkResults.stream()
                .map(DocumentChunkingService.ChunkResult::content)
                .toList();
        
        List<float[]> embeddings = embeddingService.embedBatch(texts);
        
        // Save chunks with embeddings
        List<DocumentChunk> chunks = new ArrayList<>();
        for (int i = 0; i < chunkResults.size(); i++) {
            DocumentChunkingService.ChunkResult cr = chunkResults.get(i);
            DocumentChunk chunk = new DocumentChunk(courseId, cr.content(), cr.index());
            chunk.setSectionName(cr.sectionName());
            chunk.setTokenCount(cr.estimatedTokens());
            chunk.setCreatedAt(LocalDateTime.now());
            
            if (i < embeddings.size()) {
                chunk.setEmbeddingVector(embeddings.get(i));
            }
            
            chunks.add(chunk);
        }
        
        chunkRepository.saveAll(chunks);
        
        // Mark course as indexed
        courseService.markAsIndexed(courseId);
        
        int totalTokens = chunks.stream().mapToInt(DocumentChunk::getTokenCount).sum();
        logger.info("Indexed course {} with {} chunks and ~{} tokens", courseId, chunks.size(), totalTokens);
        
        return new IndexingResult(courseId, chunks.size(), totalTokens, "Success");
    }
    
    /**
     * Asynchronously index a course.
     */
    @Async
    @Transactional
    public void indexCourseAsync(Long courseId) {
        indexCourse(courseId);
    }
    
    /**
     * Search for relevant content using semantic similarity.
     */
    public List<SearchResult> search(Long courseId, String query, int topK) {
        logger.debug("Searching course {} for: {}", courseId, query);
        
        // Get query embedding
        float[] queryEmbedding = embeddingService.embed(query);
        
        // Get all chunks with embeddings for this course
        List<DocumentChunk> chunks = chunkRepository.findByCourseIdWithEmbeddings(courseId);
        
        if (chunks.isEmpty()) {
            logger.warn("No indexed chunks found for course {}", courseId);
            return List.of();
        }
        
        // Calculate similarities
        List<ScoredChunk> scoredChunks = chunks.stream()
                .map(chunk -> {
                    float[] chunkEmbedding = chunk.getEmbeddingVector();
                    double similarity = embeddingService.cosineSimilarity(queryEmbedding, chunkEmbedding);
                    return new ScoredChunk(chunk, similarity);
                })
                .filter(sc -> sc.similarity >= aiProperties.getRag().getSimilarityThreshold())
                .sorted((a, b) -> Double.compare(b.similarity, a.similarity))
                .limit(topK)
                .toList();
        
        logger.debug("Found {} relevant chunks", scoredChunks.size());
        
        return scoredChunks.stream()
                .map(sc -> new SearchResult(
                        sc.chunk.getId(),
                        sc.chunk.getContent(),
                        sc.chunk.getSectionName(),
                        sc.similarity
                ))
                .toList();
    }
    
    /**
     * Search with default topK from configuration.
     */
    public List<SearchResult> search(Long courseId, String query) {
        return search(courseId, query, aiProperties.getRag().getTopK());
    }
    
    /**
     * Get context for quiz generation.
     * Retrieves relevant chunks and formats them as context.
     */
    public String getContextForQuiz(Long courseId, String topic, int maxTokens) {
        List<SearchResult> results = search(courseId, topic, aiProperties.getRag().getTopK() * 2);
        
        StringBuilder context = new StringBuilder();
        int currentTokens = 0;
        
        for (SearchResult result : results) {
            int chunkTokens = result.content().length() / 4; // Rough estimate
            if (currentTokens + chunkTokens > maxTokens) {
                break;
            }
            
            if (result.sectionName() != null) {
                context.append("[Section: ").append(result.sectionName()).append("]\n");
            }
            context.append(result.content()).append("\n\n");
            currentTokens += chunkTokens;
        }
        
        return context.toString().trim();
    }
    
    /**
     * Check if a course is indexed.
     */
    public boolean isCourseIndexed(Long courseId) {
        return chunkRepository.existsByCourseId(courseId);
    }
    
    /**
     * Get indexing statistics for a course.
     */
    public IndexingStats getIndexingStats(Long courseId) {
        List<DocumentChunk> chunks = chunkRepository.findByCourseIdOrderByChunkIndex(courseId);
        List<String> sections = chunkRepository.findDistinctSectionsByCourseId(courseId);
        
        int totalChunks = chunks.size();
        int totalTokens = chunks.stream().mapToInt(DocumentChunk::getTokenCount).sum();
        int chunksWithEmbeddings = (int) chunks.stream()
                .filter(c -> c.getEmbedding() != null && !c.getEmbedding().isEmpty())
                .count();
        
        return new IndexingStats(courseId, totalChunks, chunksWithEmbeddings, totalTokens, sections);
    }
    
    /**
     * Delete index for a course.
     */
    @Transactional
    public void deleteIndex(Long courseId) {
        chunkRepository.deleteByCourseId(courseId);
        logger.info("Deleted index for course {}", courseId);
    }
    
    // Result records
    
    public record IndexingResult(
        Long courseId,
        int chunksCreated,
        int totalTokens,
        String status
    ) {}
    
    public record SearchResult(
        Long chunkId,
        String content,
        String sectionName,
        double similarity
    ) {}
    
    public record IndexingStats(
        Long courseId,
        int totalChunks,
        int chunksWithEmbeddings,
        int totalTokens,
        List<String> sections
    ) {}
    
    private record ScoredChunk(DocumentChunk chunk, double similarity) {}
}
