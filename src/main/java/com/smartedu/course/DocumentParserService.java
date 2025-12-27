package com.smartedu.course;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Service for parsing text content from PDF and DOCX files.
 */
@Service
public class DocumentParserService {
    
    private static final Logger logger = LoggerFactory.getLogger(DocumentParserService.class);
    
    /**
     * Parse content from uploaded file (PDF or DOCX).
     */
    public String parseDocument(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new IllegalArgumentException("File has no name");
        }
        
        String lowercaseName = filename.toLowerCase();
        
        if (lowercaseName.endsWith(".pdf")) {
            return parsePdf(file);
        } else if (lowercaseName.endsWith(".docx")) {
            return parseDocx(file);
        } else if (lowercaseName.endsWith(".txt")) {
            return parseTxt(file);
        } else {
            throw new IllegalArgumentException("Unsupported file type. Please upload a PDF, DOCX, or TXT file.");
        }
    }
    
    /**
     * Parse PDF file and extract text content.
     */
    private String parsePdf(MultipartFile file) throws IOException {
        logger.info("Parsing PDF file: {}", file.getOriginalFilename());
        
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);
            
            // Clean and format the extracted text
            return formatExtractedContent(text, file.getOriginalFilename());
        }
    }
    
    /**
     * Parse DOCX file and extract text content.
     */
    private String parseDocx(MultipartFile file) throws IOException {
        logger.info("Parsing DOCX file: {}", file.getOriginalFilename());
        
        StringBuilder content = new StringBuilder();
        
        try (InputStream is = file.getInputStream();
             XWPFDocument document = new XWPFDocument(is)) {
            
            // Extract paragraphs
            List<XWPFParagraph> paragraphs = document.getParagraphs();
            for (XWPFParagraph paragraph : paragraphs) {
                String text = paragraph.getText();
                if (text != null && !text.trim().isEmpty()) {
                    String style = paragraph.getStyle();
                    
                    // Format headings based on style
                    if (style != null && style.toLowerCase().contains("heading")) {
                        if (style.contains("1")) {
                            content.append("\n# ").append(text.trim()).append("\n\n");
                        } else if (style.contains("2")) {
                            content.append("\n## ").append(text.trim()).append("\n\n");
                        } else if (style.contains("3")) {
                            content.append("\n### ").append(text.trim()).append("\n\n");
                        } else {
                            content.append("\n#### ").append(text.trim()).append("\n\n");
                        }
                    } else {
                        content.append(text.trim()).append("\n\n");
                    }
                }
            }
            
            // Extract tables
            List<XWPFTable> tables = document.getTables();
            for (XWPFTable table : tables) {
                content.append("\n");
                for (XWPFTableRow row : table.getRows()) {
                    content.append("| ");
                    for (XWPFTableCell cell : row.getTableCells()) {
                        content.append(cell.getText().trim()).append(" | ");
                    }
                    content.append("\n");
                }
                content.append("\n");
            }
        }
        
        return formatExtractedContent(content.toString(), file.getOriginalFilename());
    }
    
    /**
     * Parse plain text file.
     */
    private String parseTxt(MultipartFile file) throws IOException {
        logger.info("Parsing TXT file: {}", file.getOriginalFilename());
        String text = new String(file.getBytes());
        return formatExtractedContent(text, file.getOriginalFilename());
    }
    
    /**
     * Format extracted content with proper structure.
     */
    private String formatExtractedContent(String rawContent, String filename) {
        StringBuilder formatted = new StringBuilder();
        
        // Add source header
        formatted.append("\n---\n");
        formatted.append("## Content from: ").append(filename).append("\n");
        formatted.append("---\n\n");
        
        // Clean up the content
        String cleaned = rawContent
                // Normalize line endings
                .replaceAll("\r\n", "\n")
                .replaceAll("\r", "\n")
                // Remove excessive blank lines (more than 2)
                .replaceAll("\n{3,}", "\n\n")
                // Remove leading/trailing whitespace from each line
                .lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty() || true) // Keep structure
                .reduce((a, b) -> a + "\n" + b)
                .orElse("")
                .trim();
        
        formatted.append(cleaned);
        formatted.append("\n\n");
        
        return formatted.toString();
    }
    
    /**
     * Validate uploaded file.
     */
    public void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file to upload");
        }
        
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new IllegalArgumentException("File has no name");
        }
        
        String lowercaseName = filename.toLowerCase();
        if (!lowercaseName.endsWith(".pdf") && 
            !lowercaseName.endsWith(".docx") && 
            !lowercaseName.endsWith(".txt")) {
            throw new IllegalArgumentException("Unsupported file type. Please upload a PDF, DOCX, or TXT file.");
        }
        
        // Limit file size to 10MB
        long maxSize = 10 * 1024 * 1024; // 10MB
        if (file.getSize() > maxSize) {
            throw new IllegalArgumentException("File is too large. Maximum size is 10MB.");
        }
    }
}
