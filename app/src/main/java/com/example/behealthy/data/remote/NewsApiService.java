package com.example.behealthy.data.remote;

import com.example.behealthy.data.model.NewsApiResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface NewsApiService {
    
    /**
     * Get top health headlines from News API
     * @param country Country code (e.g., "id" for Indonesia, "us" for USA)
     * @param category News category (e.g., "health")
     * @param apiKey News API key
     * @return NewsApiResponse containing list of articles
     */
    @GET("v2/top-headlines")
    Call<NewsApiResponse> getHealthArticles(
            @Query("country") String country,
            @Query("category") String category,
            @Query("apiKey") String apiKey
    );
    
    /**
     * Search for health articles
     * @param query Search query
     * @param apiKey News API key
     * @return NewsApiResponse containing list of articles
     */
    @GET("v2/everything")
    Call<NewsApiResponse> searchHealthArticles(
            @Query("q") String query,
            @Query("apiKey") String apiKey,
            @Query("language") String language,
            @Query("sortBy") String sortBy
    );
}
