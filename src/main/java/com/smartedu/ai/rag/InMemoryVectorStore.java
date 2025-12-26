package com.smartedu.ai.rag;

import com.smartedu.ai.embedding.EmbeddingService;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory vector store for development and testing.
 * In production, use a dedicated vector database like pgvector, Pinecone, or Milvus.
 */
@Component
public class InMemoryVectorStore {
    
    private final EmbeddingService embeddingService;
    
    // Course ID -> List of (chunk ID, embedding)
    private final Map<Long, List<VectorEntry>> vectors = new ConcurrentHashMap<>();
    
    public InMemoryVectorStore(EmbeddingService embeddingService) {
        this.embeddingService = embeddingService;
    }
    
    /**
     * Add a vector for a course chunk.
     */
    public void addVector(Long courseId, Long chunkId, float[] embedding) {
        vectors.computeIfAbsent(courseId, k -> Collections.synchronizedList(new ArrayList<>()))
                .add(new VectorEntry(chunkId, embedding));
    }
    
    /**
     * Add vectors in batch.
     */
    public void addVectors(Long courseId, Map<Long, float[]> embeddings) {
        List<VectorEntry> courseVectors = vectors.computeIfAbsent(courseId, 
                k -> Collections.synchronizedList(new ArrayList<>()));
        
        embeddings.forEach((chunkId, embedding) -> 
                courseVectors.add(new VectorEntry(chunkId, embedding)));
    }
    
    /**
     * Search for similar vectors.
     */
    public List<SimilarityResult> search(Long courseId, float[] queryVector, int topK, double threshold) {
        List<VectorEntry> courseVectors = vectors.get(courseId);
        if (courseVectors == null || courseVectors.isEmpty()) {
            return List.of();
        }
        
        return courseVectors.stream()
                .map(entry -> new SimilarityResult(
                        entry.chunkId(),
                        embeddingService.cosineSimilarity(queryVector, entry.embedding())
                ))
                .filter(result -> result.similarity() >= threshold)
                .sorted((a, b) -> Double.compare(b.similarity(), a.similarity()))
                .limit(topK)
                .toList();
    }
    
    /**
     * Delete all vectors for a course.
     */
    public void deleteVectors(Long courseId) {
        vectors.remove(courseId);
    }
    
    /**
     * Check if course has vectors.
     */
    public boolean hasVectors(Long courseId) {
        List<VectorEntry> courseVectors = vectors.get(courseId);
        return courseVectors != null && !courseVectors.isEmpty();
    }
    
    /**
     * Get count of vectors for a course.
     */
    public int getVectorCount(Long courseId) {
        List<VectorEntry> courseVectors = vectors.get(courseId);
        return courseVectors != null ? courseVectors.size() : 0;
    }
    
    /**
     * Clear all vectors (useful for testing).
     */
    public void clear() {
        vectors.clear();
    }
    
    /**
     * Vector entry record.
     */
    private record VectorEntry(Long chunkId, float[] embedding) {}
    
    /**
     * Similarity search result.
     */
    public record SimilarityResult(Long chunkId, double similarity) {}
}
