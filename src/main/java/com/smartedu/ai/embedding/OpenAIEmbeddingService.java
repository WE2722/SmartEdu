package com.smartedu.ai.embedding;

import com.smartedu.ai.config.AIProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * OpenAI embedding service implementation.
 * Uses the OpenAI API to generate text embeddings.
 */
@Service
@ConditionalOnProperty(name = "smartedu.ai.embedding.provider", havingValue = "openai", matchIfMissing = true)
public class OpenAIEmbeddingService implements EmbeddingService {
    
    private static final Logger logger = LoggerFactory.getLogger(OpenAIEmbeddingService.class);
    private static final String OPENAI_API_URL = "https://api.openai.com/v1/embeddings";
    
    private final AIProperties aiProperties;
    private final WebClient webClient;
    
    public OpenAIEmbeddingService(AIProperties aiProperties, WebClient.Builder webClientBuilder) {
        this.aiProperties = aiProperties;
        
        String endpoint = aiProperties.getOpenai().getEndpoint();
        if (endpoint == null || endpoint.isEmpty()) {
            endpoint = OPENAI_API_URL;
        }
        
        this.webClient = webClientBuilder
                .baseUrl(endpoint)
                .defaultHeader("Authorization", "Bearer " + aiProperties.getOpenai().getApiKey())
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
    
    @Override
    public float[] embed(String text) {
        if (text == null || text.isBlank()) {
            return new float[getDimension()];
        }
        
        List<float[]> results = embedBatch(List.of(text));
        return results.isEmpty() ? new float[getDimension()] : results.get(0);
    }
    
    @Override
    @SuppressWarnings("unchecked")
    public List<float[]> embedBatch(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }
        
        // Check if API key is configured
        String apiKey = aiProperties.getOpenai().getApiKey();
        if (apiKey == null || apiKey.isBlank() || apiKey.equals("your-api-key-here")) {
            logger.warn("OpenAI API key not configured, returning mock embeddings");
            return generateMockEmbeddings(texts.size());
        }
        
        try {
            Map<String, Object> request = Map.of(
                "model", aiProperties.getOpenai().getEmbeddingModel(),
                "input", texts
            );
            
            Map<String, Object> response = webClient.post()
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
            
            if (response == null || !response.containsKey("data")) {
                logger.error("Invalid response from OpenAI API");
                return generateMockEmbeddings(texts.size());
            }
            
            List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
            List<float[]> embeddings = new ArrayList<>();
            
            for (Map<String, Object> item : data) {
                List<Number> embeddingList = (List<Number>) item.get("embedding");
                float[] embedding = new float[embeddingList.size()];
                for (int i = 0; i < embeddingList.size(); i++) {
                    embedding[i] = embeddingList.get(i).floatValue();
                }
                embeddings.add(embedding);
            }
            
            logger.debug("Generated {} embeddings via OpenAI API", embeddings.size());
            return embeddings;
            
        } catch (Exception e) {
            logger.error("Error calling OpenAI API: {}", e.getMessage());
            return generateMockEmbeddings(texts.size());
        }
    }
    
    @Override
    public int getDimension() {
        return aiProperties.getEmbedding().getDimensions();
    }
    
    /**
     * Generate mock embeddings for testing/development.
     */
    private List<float[]> generateMockEmbeddings(int count) {
        List<float[]> embeddings = new ArrayList<>();
        int dim = getDimension();
        
        for (int i = 0; i < count; i++) {
            float[] embedding = new float[dim];
            // Generate deterministic pseudo-random values based on index
            for (int j = 0; j < dim; j++) {
                embedding[j] = (float) Math.sin(i * 0.1 + j * 0.01);
            }
            // Normalize
            float norm = 0;
            for (float v : embedding) norm += v * v;
            norm = (float) Math.sqrt(norm);
            if (norm > 0) {
                for (int j = 0; j < dim; j++) embedding[j] /= norm;
            }
            embeddings.add(embedding);
        }
        
        return embeddings;
    }
}
