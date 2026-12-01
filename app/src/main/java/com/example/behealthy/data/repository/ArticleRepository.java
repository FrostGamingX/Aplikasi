package com.example.behealthy.data.repository;

import com.example.behealthy.data.model.Article;

import java.util.List;

public interface ArticleRepository {

    interface ArticleCallback {
        void onSuccess(List<Article> articles);
        void onFailure(String errorMessage);
    }

    /**
     * Mengambil berita kesehatan terbaru (misalnya dari NewsAPI.org)
     * Implementasi nyata akan pakai Retrofit + NewsApiService
     */
    void getHealthArticles(String apiKey, String country, String category, ArticleCallback callback);

    // Contoh method tambahan jika butuh search
    void searchHealthArticles(String query, String apiKey, ArticleCallback callback);
}