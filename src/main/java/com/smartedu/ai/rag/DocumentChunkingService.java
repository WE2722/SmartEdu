package com.smartedu.ai.rag;

import com.smartedu.ai.config.AIProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for chunking documents into smaller pieces for RAG processing.
 * Implements intelligent chunking with overlap for context preservation.
 */
@Service
public class DocumentChunkingService {
    
    private static final Logger logger = LoggerFactory.getLogger(DocumentChunkingService.class);
    
    private final AIProperties aiProperties;
    
    // Patterns for section detection
    private static final Pattern HEADING_PATTERN = Pattern.compile(
        "^(#{1,6}\\s+.+|[A-Z][^.!?]*:\\s*$|\\d+\\.\\s+[A-Z].+)",
        Pattern.MULTILINE
    );
    
    public DocumentChunkingService(AIProperties aiProperties) {
        this.aiProperties = aiProperties;
    }
    
    /**
     * Chunk a document into smaller pieces.
     * 
     * @param content The full document content
     * @return List of content chunks
     */
    public List<ChunkResult> chunkDocument(String content) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        
        int chunkSize = aiProperties.getRag().getChunkSize();
        int overlap = aiProperties.getRag().getChunkOverlap();
        
        logger.debug("Chunking document with size={}, overlap={}", chunkSize, overlap);
        
        // First, try to split by sections
        List<Section> sections = extractSections(content);
        
        List<ChunkResult> chunks = new ArrayList<>();
        int globalIndex = 0;
        
        for (Section section : sections) {
            List<ChunkResult> sectionChunks = chunkSection(section, chunkSize, overlap, globalIndex);
            chunks.addAll(sectionChunks);
            globalIndex += sectionChunks.size();
        }
        
        logger.info("Document chunked into {} pieces", chunks.size());
        return chunks;
    }
    
    /**
     * Extract sections from content based on headings.
     */
    private List<Section> extractSections(String content) {
        List<Section> sections = new ArrayList<>();
        Matcher matcher = HEADING_PATTERN.matcher(content);
        
        List<int[]> headingPositions = new ArrayList<>();
        List<String> headingTitles = new ArrayList<>();
        
        while (matcher.find()) {
            headingPositions.add(new int[]{matcher.start(), matcher.end()});
            headingTitles.add(matcher.group().trim());
        }
        
        if (headingPositions.isEmpty()) {
            // No headings found, treat entire content as one section
            sections.add(new Section(null, content.trim()));
            return sections;
        }
        
        // Content before first heading
        if (headingPositions.get(0)[0] > 0) {
            String intro = content.substring(0, headingPositions.get(0)[0]).trim();
            if (!intro.isEmpty()) {
                sections.add(new Section("Introduction", intro));
            }
        }
        
        // Content for each heading
        for (int i = 0; i < headingPositions.size(); i++) {
            String title = headingTitles.get(i);
            int start = headingPositions.get(i)[1];
            int end = (i + 1 < headingPositions.size()) 
                    ? headingPositions.get(i + 1)[0] 
                    : content.length();
            
            String sectionContent = content.substring(start, end).trim();
            if (!sectionContent.isEmpty()) {
                sections.add(new Section(cleanHeading(title), sectionContent));
            }
        }
        
        return sections;
    }
    
    /**
     * Chunk a section into smaller pieces with overlap.
     */
    private List<ChunkResult> chunkSection(Section section, int chunkSize, int overlap, int startIndex) {
        List<ChunkResult> chunks = new ArrayList<>();
        String content = section.content();
        
        if (content.length() <= chunkSize) {
            chunks.add(new ChunkResult(
                startIndex,
                content,
                section.name(),
                estimateTokens(content)
            ));
            return chunks;
        }
        
        // Split by sentences first for better chunking
        List<String> sentences = splitIntoSentences(content);
        
        StringBuilder currentChunk = new StringBuilder();
        int chunkIndex = startIndex;
        
        for (int i = 0; i < sentences.size(); i++) {
            String sentence = sentences.get(i);
            
            if (currentChunk.length() + sentence.length() > chunkSize && currentChunk.length() > 0) {
                // Save current chunk
                chunks.add(new ChunkResult(
                    chunkIndex++,
                    currentChunk.toString().trim(),
                    section.name(),
                    estimateTokens(currentChunk.toString())
                ));
                
                // Start new chunk with overlap
                currentChunk = new StringBuilder();
                
                // Add overlap from previous sentences
                int overlapStart = Math.max(0, i - getOverlapSentences(overlap, sentences, i));
                for (int j = overlapStart; j < i; j++) {
                    currentChunk.append(sentences.get(j)).append(" ");
                }
            }
            
            currentChunk.append(sentence).append(" ");
        }
        
        // Don't forget the last chunk
        if (currentChunk.length() > 0) {
            chunks.add(new ChunkResult(
                chunkIndex,
                currentChunk.toString().trim(),
                section.name(),
                estimateTokens(currentChunk.toString())
            ));
        }
        
        return chunks;
    }
    
    /**
     * Split text into sentences.
     */
    private List<String> splitIntoSentences(String text) {
        List<String> sentences = new ArrayList<>();
        // Simple sentence splitting - could be improved with NLP
        String[] parts = text.split("(?<=[.!?])\\s+");
        for (String part : parts) {
            if (!part.isBlank()) {
                sentences.add(part.trim());
            }
        }
        return sentences;
    }
    
    /**
     * Calculate how many sentences to include for overlap.
     */
    private int getOverlapSentences(int overlapChars, List<String> sentences, int currentIndex) {
        int chars = 0;
        int count = 0;
        for (int i = currentIndex - 1; i >= 0 && chars < overlapChars; i--) {
            chars += sentences.get(i).length();
            count++;
        }
        return count;
    }
    
    /**
     * Clean heading text and ensure it fits in database column (max 255 chars).
     */
    private String cleanHeading(String heading) {
        String cleaned = heading
            .replaceAll("^#+\\s*", "")  // Remove markdown heading markers
            .replaceAll("^\\d+\\.\\s*", "")  // Remove numbered list prefix
            .replaceAll(":\\s*$", "")  // Remove trailing colon
            .trim();
        
        // Truncate to 255 characters to fit in database column
        if (cleaned.length() > 255) {
            cleaned = cleaned.substring(0, 252) + "...";
        }
        
        return cleaned;
    }
    
    /**
     * Estimate token count (rough approximation: ~4 chars per token).
     */
    private int estimateTokens(String text) {
        return (int) Math.ceil(text.length() / 4.0);
    }
    
    /**
     * Record for section data.
     */
    private record Section(String name, String content) {}
    
    /**
     * Result of chunking operation.
     */
    public record ChunkResult(
        int index,
        String content,
        String sectionName,
        int estimatedTokens
    ) {}
}
