package com.smartedu.ai.rag;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for DocumentChunk entity operations.
 */
@Repository
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {
    
    /**
     * Find all chunks for a course.
     */
    List<DocumentChunk> findByCourseIdOrderByChunkIndex(Long courseId);
    
    /**
     * Find chunks by course and section.
     */
    List<DocumentChunk> findByCourseIdAndSectionNameOrderByChunkIndex(Long courseId, String sectionName);
    
    /**
     * Count chunks for a course.
     */
    long countByCourseId(Long courseId);
    
    /**
     * Delete all chunks for a course.
     */
    @Modifying
    @Query("DELETE FROM DocumentChunk d WHERE d.courseId = :courseId")
    void deleteByCourseId(@Param("courseId") Long courseId);
    
    /**
     * Check if course has indexed chunks.
     */
    boolean existsByCourseId(Long courseId);
    
    /**
     * Find chunks that have embeddings.
     */
    @Query("SELECT d FROM DocumentChunk d WHERE d.courseId = :courseId AND d.embedding IS NOT NULL")
    List<DocumentChunk> findByCourseIdWithEmbeddings(@Param("courseId") Long courseId);
    
    /**
     * Find distinct sections for a course.
     */
    @Query("SELECT DISTINCT d.sectionName FROM DocumentChunk d WHERE d.courseId = :courseId AND d.sectionName IS NOT NULL")
    List<String> findDistinctSectionsByCourseId(@Param("courseId") Long courseId);
}
