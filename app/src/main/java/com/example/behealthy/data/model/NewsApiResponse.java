package com.example.behealthy.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Response model for News API
 */
public class NewsApiResponse {
    
    @SerializedName("status")
    private String status;
    
    @SerializedName("totalResults")
    private int totalResults;
    
    @SerializedName("articles")
    private List<NewsArticle> articles;
    
    // Getters
    public String getStatus() {
        return status;
    }
    
    public int getTotalResults() {
        return totalResults;
    }
    
    public List<NewsArticle> getArticles() {
        return articles;
    }
    
    // Setters
    public void setStatus(String status) {
        this.status = status;
    }
    
    public void setTotalResults(int totalResults) {
        this.totalResults = totalResults;
    }
    
    public void setArticles(List<NewsArticle> articles) {
        this.articles = articles;
    }
    
    /**
     * Inner class for individual news article from News API
     */
    public static class NewsArticle {
        
        @SerializedName("source")
        private Source source;
        
        @SerializedName("author")
        private String author;
        
        @SerializedName("title")
        private String title;
        
        @SerializedName("description")
        private String description;
        
        @SerializedName("url")
        private String url;
        
        @SerializedName("urlToImage")
        private String urlToImage;
        
        @SerializedName("publishedAt")
        private String publishedAt;
        
        @SerializedName("content")
        private String content;
        
        // Getters
        public Source getSource() {
            return source;
        }
        
        public String getAuthor() {
            return author;
        }
        
        public String getTitle() {
            return title;
        }
        
        public String getDescription() {
            return description;
        }
        
        public String getUrl() {
            return url;
        }
        
        public String getUrlToImage() {
            return urlToImage;
        }
        
        public String getPublishedAt() {
            return publishedAt;
        }
        
        public String getContent() {
            return content;
        }
        
        // Setters
        public void setSource(Source source) {
            this.source = source;
        }
        
        public void setAuthor(String author) {
            this.author = author;
        }
        
        public void setTitle(String title) {
            this.title = title;
        }
        
        public void setDescription(String description) {
            this.description = description;
        }
        
        public void setUrl(String url) {
            this.url = url;
        }
        
        public void setUrlToImage(String urlToImage) {
            this.urlToImage = urlToImage;
        }
        
        public void setPublishedAt(String publishedAt) {
            this.publishedAt = publishedAt;
        }
        
        public void setContent(String content) {
            this.content = content;
        }
    }
    
    /**
     * Source information from News API
     */
    public static class Source {
        
        @SerializedName("id")
        private String id;
        
        @SerializedName("name")
        private String name;
        
        // Getters
        public String getId() {
            return id;
        }
        
        public String getName() {
            return name;
        }
        
        // Setters
        public void setId(String id) {
            this.id = id;
        }
        
        public void setName(String name) {
            this.name = name;
        }
    }
}
