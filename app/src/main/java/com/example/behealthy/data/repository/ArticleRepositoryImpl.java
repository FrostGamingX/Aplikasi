package com.example.behealthy.data.repository;

import com.example.behealthy.data.model.Article;
import com.example.behealthy.data.model.NewsApiResponse;
import com.example.behealthy.data.remote.NewsApiClient;
import com.example.behealthy.data.remote.NewsApiService;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Implementation of ArticleRepository that uses News API
 */
public class ArticleRepositoryImpl implements ArticleRepository {
    
    private final NewsApiService newsApiService;
    
    public ArticleRepositoryImpl() {
        this.newsApiService = NewsApiClient.getApiService();
    }
    
    @Override
    public void getHealthArticles(String apiKey, String country, String category, ArticleCallback callback) {
        // Use search endpoint instead of top-headlines because free plan might not have health category for all countries
        // Search for health-related articles in Indonesian language
        Call<NewsApiResponse> call = newsApiService.searchHealthArticles(
                "kesehatan OR health OR medis OR dokter",  // Search query
                apiKey,
                "id",  // Indonesian language
                "publishedAt"  // Sort by date
        );
        
        call.enqueue(new Callback<NewsApiResponse>() {
            @Override
            public void onResponse(Call<NewsApiResponse> call, Response<NewsApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    NewsApiResponse newsApiResponse = response.body();
                    
                    if ("ok".equals(newsApiResponse.getStatus())) {
                        List<Article> articles = mapNewsArticlesToArticles(newsApiResponse.getArticles());
                        callback.onSuccess(articles);
                    } else {
                        callback.onFailure("API Error: " + newsApiResponse.getStatus());
                    }
                } else {
                    callback.onFailure("Failed to fetch articles: " + response.message());
                }
            }
            
            @Override
            public void onFailure(Call<NewsApiResponse> call, Throwable t) {
                callback.onFailure("Network error: " + t.getMessage());
            }
        });
    }
    
    @Override
    public void searchHealthArticles(String query, String apiKey, ArticleCallback callback) {
        Call<NewsApiResponse> call = newsApiService.searchHealthArticles(
                query,
                apiKey,
                "id",  // Indonesian language
                "publishedAt"  // Sort by date
        );
        
        call.enqueue(new Callback<NewsApiResponse>() {
            @Override
            public void onResponse(Call<NewsApiResponse> call, Response<NewsApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    NewsApiResponse newsApiResponse = response.body();
                    
                    if ("ok".equals(newsApiResponse.getStatus())) {
                        List<Article> articles = mapNewsArticlesToArticles(newsApiResponse.getArticles());
                        callback.onSuccess(articles);
                    } else {
                        callback.onFailure("API Error: " + newsApiResponse.getStatus());
                    }
                } else {
                    callback.onFailure("Failed to search articles: " + response.message());
                }
            }
            
            @Override
            public void onFailure(Call<NewsApiResponse> call, Throwable t) {
                callback.onFailure("Network error: " + t.getMessage());
            }
        });
    }
    
    /**
     * Map NewsApiResponse.Article to Article model
     */
    private List<Article> mapNewsArticlesToArticles(List<NewsApiResponse.NewsArticle> newsArticles) {
        List<Article> articles = new ArrayList<>();
        
        if (newsArticles != null) {
            for (NewsApiResponse.NewsArticle newsArticle : newsArticles) {
                Article article = new Article();
                
                // Title
                article.setTitle(newsArticle.getTitle() != null ? newsArticle.getTitle() : "");
                
                // Description - remove "[+XXX chars]" suffix if present
                String description = newsArticle.getDescription();
                if (description != null && description.contains("[+")) {
                    description = description.substring(0, description.indexOf("[+"));
                }
                article.setDescription(description != null ? description : "");
                
                // Image URL
                article.setUrlToImage(newsArticle.getUrlToImage() != null ? newsArticle.getUrlToImage() : "");
                
                // Article URL
                article.setUrl(newsArticle.getUrl() != null ? newsArticle.getUrl() : "");
                
                // Published date
                article.setPublishedAt(newsArticle.getPublishedAt() != null ? newsArticle.getPublishedAt() : "");
                
                // Source name
                if (newsArticle.getSource() != null) {
                    article.setSourceName(newsArticle.getSource().getName() != null ? 
                            newsArticle.getSource().getName() : "");
                } else {
                    article.setSourceName("");
                }
                
                articles.add(article);
            }
        }
        
        return articles;
    }
}
