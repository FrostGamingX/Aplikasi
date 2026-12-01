package com.example.behealthy.data.remote;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.behealthy.BuildConfig;
import com.example.behealthy.data.model.GeminiRequest;
import com.example.behealthy.data.model.GeminiResponse;
import com.example.behealthy.data.model.GroqChatRequest;
import com.example.behealthy.data.model.GroqChatResponse;
import com.example.behealthy.data.model.GroqMessage;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Facade untuk fitur chat AI (dokter simulasi).
 *
 * <p>Strategi:
 * <ol>
 *   <li>Coba provider utama: <b>Groq</b> ( cepat, gratis )</li>
 *   <li>Kalau gagal / limit → fallback ke <b>Gemini</b></li>
 *   <li>Gemini punya 2 API key; kalau key pertama gagal, otomatis pakai key kedua</li>
 * </ol>
 *
 * <p>Semua key diambil dari {@code BuildConfig} (diisi dari local.properties).
 */
public class AiChatService {

    private static final String TAG = "AiChatService";

    public interface AiCallback {
        void onSuccess(String reply);

        void onFailure(String errorMessage);
    }

    private AiChatService() {
    }

    /**
     * Kirim pertanyaan ke AI dan kirim hasilnya lewat callback.
     *
     * @param systemPrompt instruksi sistem (peran dokter)
     * @param userMessage  pertanyaan user
     */
    public static void ask(String systemPrompt, String userMessage, AiCallback callback) {
        if (isGroqConfigured()) {
            askGroq(systemPrompt, userMessage, new AiCallback() {
                @Override
                public void onSuccess(String reply) {
                    callback.onSuccess(reply);
                }

                @Override
                public void onFailure(String errorMessage) {
                    Log.w(TAG, "Groq gagal, fallback ke Gemini: " + errorMessage);
                    askGemini(systemPrompt, userMessage, callback);
                }
            });
        } else {
            askGemini(systemPrompt, userMessage, callback);
        }
    }

    // ------------------------------------------------------------------
    // Groq
    // ------------------------------------------------------------------
    private static void askGroq(String systemPrompt, String userMessage, AiCallback callback) {
        List<GroqMessage> messages = new ArrayList<>();
        messages.add(new GroqMessage("system", systemPrompt));
        messages.add(new GroqMessage("user", userMessage));

        GroqChatRequest request = new GroqChatRequest(BuildConfig.GROQ_MODEL, messages);

        Call<GroqChatResponse> call = GroqApiClient.getApiService().chatCompletion(
                "Bearer " + BuildConfig.GROQ_API_KEY,
                "application/json",
                request);

        call.enqueue(new Callback<GroqChatResponse>() {
            @Override
            public void onResponse(@NonNull Call<GroqChatResponse> call,
                                   @NonNull Response<GroqChatResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    GroqChatResponse body = response.body();
                    if (body.getChoices() != null && !body.getChoices().isEmpty()
                            && body.getChoices().get(0).getMessage() != null) {
                        String reply = body.getChoices().get(0).getMessage().getContent();
                        if (reply != null && !reply.trim().isEmpty()) {
                            callback.onSuccess(reply);
                            return;
                        }
                    }
                }
                callback.onFailure("Groq: HTTP " + response.code());
            }

            @Override
            public void onFailure(@NonNull Call<GroqChatResponse> call, @NonNull Throwable t) {
                callback.onFailure(t.getMessage() != null ? t.getMessage() : "Groq: error jaringan");
            }
        });
    }

    // ------------------------------------------------------------------
    // Gemini (dengan rotasi 2 API key)
    // ------------------------------------------------------------------
    private static void askGemini(String systemPrompt, String userMessage, AiCallback callback) {
        List<String> keys = GeminiApiClient.getApiKeys();
        if (keys.isEmpty()) {
            callback.onFailure("Tidak ada provider AI yang tersedia (Groq & Gemini tidak dikonfigurasi)");
            return;
        }
        callGeminiWithKeys(keys, 0, systemPrompt, userMessage, callback);
    }

    private static void callGeminiWithKeys(List<String> keys, int index, String systemPrompt,
                                           String userMessage, AiCallback callback) {
        if (index >= keys.size()) {
            callback.onFailure("Semua provider AI gagal merespons");
            return;
        }

        String key = keys.get(index);
        GeminiRequest request = GeminiRequest.create(systemPrompt, userMessage);

        Call<GeminiResponse> call = GeminiApiClient.getApiService().generateContent(
                GeminiApiClient.getModel(),
                key,
                "application/json",
                request);

        call.enqueue(new Callback<GeminiResponse>() {
            @Override
            public void onResponse(@NonNull Call<GeminiResponse> call,
                                   @NonNull Response<GeminiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String text = response.body().getFirstText();
                    if (text != null && !text.trim().isEmpty()) {
                        callback.onSuccess(text);
                        return;
                    }
                }
                Log.w(TAG, "Gemini key #" + (index + 1) + " gagal: HTTP " + response.code());
                // Coba key berikutnya
                callGeminiWithKeys(keys, index + 1, systemPrompt, userMessage, callback);
            }

            @Override
            public void onFailure(@NonNull Call<GeminiResponse> call, @NonNull Throwable t) {
                Log.w(TAG, "Gemini key #" + (index + 1) + " error: " + t.getMessage());
                callGeminiWithKeys(keys, index + 1, systemPrompt, userMessage, callback);
            }
        });
    }

    // ------------------------------------------------------------------
    private static boolean isGroqConfigured() {
        String key = BuildConfig.GROQ_API_KEY;
        return key != null && !key.trim().isEmpty();
    }
}
