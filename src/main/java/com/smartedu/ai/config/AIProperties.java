package com.smartedu.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for AI services (LLM and embeddings).
 */
@Configuration
@ConfigurationProperties(prefix = "smartedu.ai")
public class AIProperties {
    
    private OpenAI openai = new OpenAI();
    private Embedding embedding = new Embedding();
    private Rag rag = new Rag();
    private boolean enabled = true;
    
    public boolean isEnabled() {
        return enabled;
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    public OpenAI getOpenai() {
        return openai;
    }
    
    public void setOpenai(OpenAI openai) {
        this.openai = openai;
    }
    
    public Embedding getEmbedding() {
        return embedding;
    }
    
    public void setEmbedding(Embedding embedding) {
        this.embedding = embedding;
    }
    
    public Rag getRag() {
        return rag;
    }
    
    public void setRag(Rag rag) {
        this.rag = rag;
    }
    
    /**
     * OpenAI/Azure OpenAI configuration.
     */
    public static class OpenAI {
        private String apiKey;
        private String endpoint;
        private String model = "gpt-4";
        private String embeddingModel = "text-embedding-ada-002";
        private double temperature = 0.7;
        private int maxTokens = 2000;
        
        public String getApiKey() {
            return apiKey;
        }
        
        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }
        
        public String getEndpoint() {
            return endpoint;
        }
        
        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }
        
        public String getModel() {
            return model;
        }
        
        public void setModel(String model) {
            this.model = model;
        }
        
        public String getEmbeddingModel() {
            return embeddingModel;
        }
        
        public void setEmbeddingModel(String embeddingModel) {
            this.embeddingModel = embeddingModel;
        }
        
        public double getTemperature() {
            return temperature;
        }
        
        public void setTemperature(double temperature) {
            this.temperature = temperature;
        }
        
        public int getMaxTokens() {
            return maxTokens;
        }
        
        public void setMaxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
        }
    }
    
    /**
     * Embedding configuration.
     */
    public static class Embedding {
        private int dimensions = 1536; // OpenAI ada-002 dimensions
        private String provider = "openai"; // openai, azure, local
        private String model = "text-embedding-ada-002";
        
        public int getDimensions() {
            return dimensions;
        }
        
        public void setDimensions(int dimensions) {
            this.dimensions = dimensions;
        }
        
        public String getProvider() {
            return provider;
        }
        
        public void setProvider(String provider) {
            this.provider = provider;
        }
        
        public String getModel() {
            return model;
        }
        
        public void setModel(String model) {
            this.model = model;
        }
    }
    
    /**
     * RAG configuration.
     */
    public static class Rag {
        private int chunkSize = 500;
        private int chunkOverlap = 50;
        private int topK = 5;
        private double similarityThreshold = 0.7;
        
        public int getChunkSize() {
            return chunkSize;
        }
        
        public void setChunkSize(int chunkSize) {
            this.chunkSize = chunkSize;
        }
        
        public int getChunkOverlap() {
            return chunkOverlap;
        }
        
        public void setChunkOverlap(int chunkOverlap) {
            this.chunkOverlap = chunkOverlap;
        }
        
        public int getTopK() {
            return topK;
        }
        
        public void setTopK(int topK) {
            this.topK = topK;
        }
        
        public double getSimilarityThreshold() {
            return similarityThreshold;
        }
        
        public void setSimilarityThreshold(double similarityThreshold) {
            this.similarityThreshold = similarityThreshold;
        }
    }
}
