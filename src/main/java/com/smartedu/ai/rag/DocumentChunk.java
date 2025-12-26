package com.smartedu.ai.rag;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Entity representing a document chunk for RAG.
 * Stores text chunks with their vector embeddings.
 */
@Entity
@Table(name = "document_chunks", indexes = {
    @Index(name = "idx_chunk_course", columnList = "course_id"),
    @Index(name = "idx_chunk_section", columnList = "section_name")
})
public class DocumentChunk {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "course_id", nullable = false)
    private Long courseId;
    
    @Column(name = "section_name")
    private String sectionName;
    
    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;
    
    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private String content;
    
    @Column(name = "token_count")
    private int tokenCount;
    
    /**
     * Vector embedding stored as comma-separated floats.
     * In production, use pgvector extension for PostgreSQL.
     */
    @Column(name = "embedding", columnDefinition = "TEXT")
    private String embedding;
    
    @Column(name = "metadata", columnDefinition = "TEXT")
    private String metadata;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    // Constructors
    public DocumentChunk() {
    }
    
    public DocumentChunk(Long courseId, String content, int chunkIndex) {
        this.courseId = courseId;
        this.content = content;
        this.chunkIndex = chunkIndex;
        this.createdAt = LocalDateTime.now();
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Long getCourseId() {
        return courseId;
    }
    
    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }
    
    public String getSectionName() {
        return sectionName;
    }
    
    public void setSectionName(String sectionName) {
        this.sectionName = sectionName;
    }
    
    public int getChunkIndex() {
        return chunkIndex;
    }
    
    public void setChunkIndex(int chunkIndex) {
        this.chunkIndex = chunkIndex;
    }
    
    public String getContent() {
        return content;
    }
    
    public void setContent(String content) {
        this.content = content;
    }
    
    public int getTokenCount() {
        return tokenCount;
    }
    
    public void setTokenCount(int tokenCount) {
        this.tokenCount = tokenCount;
    }
    
    public String getEmbedding() {
        return embedding;
    }
    
    public void setEmbedding(String embedding) {
        this.embedding = embedding;
    }
    
    /**
     * Convert embedding string to float array.
     */
    public float[] getEmbeddingVector() {
        if (embedding == null || embedding.isEmpty()) {
            return new float[0];
        }
        String[] parts = embedding.split(",");
        float[] vector = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vector[i] = Float.parseFloat(parts[i].trim());
        }
        return vector;
    }
    
    /**
     * Set embedding from float array.
     */
    public void setEmbeddingVector(float[] vector) {
        if (vector == null || vector.length == 0) {
            this.embedding = null;
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(vector[i]);
        }
        this.embedding = sb.toString();
    }
    
    public String getMetadata() {
        return metadata;
    }
    
    public void setMetadata(String metadata) {
        this.metadata = metadata;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
