package com.smartedu.ai.embedding;

import java.util.List;

/**
 * Interface for embedding services.
 * Abstracts the embedding provider (OpenAI, Azure, local models, etc.)
 */
public interface EmbeddingService {
    
    /**
     * Generate embedding for a single text.
     * 
     * @param text The text to embed
     * @return The embedding vector
     */
    float[] embed(String text);
    
    /**
     * Generate embeddings for multiple texts (batch).
     * 
     * @param texts The texts to embed
     * @return List of embedding vectors
     */
    List<float[]> embedBatch(List<String> texts);
    
    /**
     * Get the dimension of embeddings produced by this service.
     * 
     * @return The embedding dimension
     */
    int getDimension();
    
    /**
     * Calculate cosine similarity between two vectors.
     * 
     * @param v1 First vector
     * @param v2 Second vector
     * @return Similarity score between 0 and 1
     */
    default double cosineSimilarity(float[] v1, float[] v2) {
        if (v1.length != v2.length) {
            throw new IllegalArgumentException("Vectors must have same dimension");
        }
        
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        
        for (int i = 0; i < v1.length; i++) {
            dotProduct += v1[i] * v2[i];
            norm1 += v1[i] * v1[i];
            norm2 += v2[i] * v2[i];
        }
        
        if (norm1 == 0 || norm2 == 0) {
            return 0.0;
        }
        
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}
