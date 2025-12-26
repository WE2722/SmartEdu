package com.smartedu.ai.rag;

import com.smartedu.ai.rag.RAGService.IndexingResult;
import com.smartedu.ai.rag.RAGService.IndexingStats;
import com.smartedu.ai.rag.RAGService.SearchResult;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST API controller for RAG operations.
 */
@RestController
@RequestMapping("/api/rag")
public class RAGApiController {
    
    private final RAGService ragService;
    
    public RAGApiController(RAGService ragService) {
        this.ragService = ragService;
    }
    
    /**
     * Index a course.
     */
    @PostMapping("/index/{courseId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<IndexingResult> indexCourse(@PathVariable Long courseId) {
        try {
            IndexingResult result = ragService.indexCourse(courseId);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    new IndexingResult(courseId, 0, 0, e.getMessage()));
        }
    }
    
    /**
     * Search course content.
     */
    @PostMapping("/search")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<SearchResult>> search(@RequestBody RAGSearchRequest request) {
        List<SearchResult> results = ragService.search(
                request.courseId(), 
                request.query(), 
                request.topK() != null ? request.topK() : 5
        );
        return ResponseEntity.ok(results);
    }
    
    /**
     * Get context for quiz generation.
     */
    @GetMapping("/context/{courseId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getContext(
            @PathVariable Long courseId,
            @RequestParam(required = false, defaultValue = "") String topic,
            @RequestParam(required = false, defaultValue = "1000") int maxTokens) {
        
        String context = ragService.getContextForQuiz(courseId, topic, maxTokens);
        
        return ResponseEntity.ok(Map.of(
                "courseId", courseId,
                "topic", topic,
                "context", context,
                "estimatedTokens", context.length() / 4
        ));
    }
    
    /**
     * Get indexing statistics.
     */
    @GetMapping("/stats/{courseId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<IndexingStats> getStats(@PathVariable Long courseId) {
        IndexingStats stats = ragService.getIndexingStats(courseId);
        return ResponseEntity.ok(stats);
    }
    
    /**
     * Check if course is indexed.
     */
    @GetMapping("/status/{courseId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getStatus(@PathVariable Long courseId) {
        boolean indexed = ragService.isCourseIndexed(courseId);
        IndexingStats stats = indexed ? ragService.getIndexingStats(courseId) : null;
        
        return ResponseEntity.ok(Map.of(
                "courseId", courseId,
                "indexed", indexed,
                "chunks", stats != null ? stats.totalChunks() : 0,
                "tokens", stats != null ? stats.totalTokens() : 0
        ));
    }
    
    /**
     * Delete course index.
     */
    @DeleteMapping("/index/{courseId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deleteIndex(@PathVariable Long courseId) {
        ragService.deleteIndex(courseId);
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Index deleted for course " + courseId
        ));
    }
}
