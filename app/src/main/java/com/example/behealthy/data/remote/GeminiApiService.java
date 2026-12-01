package com.example.behealthy.data.remote;

import com.example.behealthy.data.model.GeminiRequest;
import com.example.behealthy.data.model.GeminiResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface GeminiApiService {

    /**
     * Panggil model Gemini.
     *
     * @param model contoh: "gemini-3.8-flash"
     * @param key   API key Gemini
     */
    @POST("v1beta/models/{model}:generateContent")
    Call<GeminiResponse> generateContent(
            @Path("model") String model,
            @Query("key") String key,
            @Header("Content-Type") String contentType,
            @Body GeminiRequest request
    );
}
