package com.example.behealthy.data.remote;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.example.behealthy.BuildConfig;

/**
 * Client untuk Gemini API.
 *
 * <p>Menyediakan 2 API key (dari local.properties) dan melakukan rotasi otomatis:
 * kalau key pertama gagal (429/5xx), key kedua akan dipakai sebagai cadangan.
 */
public class GeminiApiClient {

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/";
    private static GeminiApiService apiService;

    /** Model default; bisa diubah lewat local.properties (GEMINI_MODEL). */
    public static final String DEFAULT_MODEL = "gemini-3.8-flash";

    /**
     * Daftar API key yang tersedia (tidak kosong = minimal satu key terkonfigurasi).
     */
    public static List<String> getApiKeys() {
        List<String> keys = new ArrayList<>();
        addIfPresent(keys, BuildConfig.GEMINI_API_KEY);
        addIfPresent(keys, BuildConfig.GEMINI_SECOND_API_KEY);
        return keys;
    }

    public static String getModel() {
        String model = BuildConfig.GEMINI_MODEL;
        return (model == null || model.trim().isEmpty()) ? DEFAULT_MODEL : model.trim();
    }

    public static boolean isConfigured() {
        return !getApiKeys().isEmpty();
    }

    private static void addIfPresent(List<String> keys, String key) {
        if (key != null && !key.trim().isEmpty()) {
            String trimmed = key.trim();
            if (!keys.contains(trimmed)) {
                keys.add(trimmed);
            }
        }
    }

    public static GeminiApiService getApiService() {
        if (apiService == null) {
            HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BASIC);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(loggingInterceptor)
                    .connectTimeout(60, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .build();

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            apiService = retrofit.create(GeminiApiService.class);
        }
        return apiService;
    }
}
