package com.smartedu.ai.rag;

/**
 * DTO for RAG search request.
 */
public record RAGSearchRequest(
    Long courseId,
    String query,
    Integer topK
) {
    public RAGSearchRequest {
        if (topK == null || topK <= 0) {
            topK = 5;
        }
    }
}
