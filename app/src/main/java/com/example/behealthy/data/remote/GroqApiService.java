package com.example.behealthy.data.remote;

import com.example.behealthy.data.model.GroqChatRequest;
import com.example.behealthy.data.model.GroqChatResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface GroqApiService {
    
    @POST("chat/completions")
    Call<GroqChatResponse> chatCompletion(
            @Header("Authorization") String authorization,
            @Header("Content-Type") String contentType,
            @Body GroqChatRequest request
    );
}
