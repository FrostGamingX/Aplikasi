package com.example.behealthy.data.remote;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.behealthy.BuildConfig;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Mengirim dan memverifikasi OTP melalui server BeHealthy agar kode dan
 * pembatasan pengiriman tidak dapat dilewati dari aplikasi.
 */
public class EmailOtpService {

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private final String serverUrl;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final OkHttpClient httpClient = new OkHttpClient();

    public interface OtpCallback {
        void onSuccess();

        void onFailure(String errorMessage, int retryAfterSeconds);
    }

    public EmailOtpService() {
        serverUrl = BuildConfig.CAPTCHA_SERVER_URL.trim().replaceAll("/+$", "");
    }

    public boolean isConfigured() {
        try {
            URI uri = URI.create(serverUrl);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null
                    && (uri.getRawPath() == null || uri.getRawPath().isEmpty()
                    || "/".equals(uri.getRawPath()))
                    && uri.getRawQuery() == null
                    && uri.getRawFragment() == null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public void sendOtp(@NonNull String email, @NonNull OtpCallback callback) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("email", email);
        } catch (JSONException exception) {
            callback.onFailure("Alamat email tidak valid.", 0);
            return;
        }
        post("/api/otp/send", payload, "sent", callback);
    }

    public void verifyOtp(@NonNull String email, @NonNull String code,
                         @NonNull OtpCallback callback) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("email", email);
            payload.put("code", code);
        } catch (JSONException exception) {
            callback.onFailure("Email atau kode OTP tidak valid.", 0);
            return;
        }
        post("/api/otp/verify", payload, "verified", callback);
    }

    private void post(String path, JSONObject payload, String successField, OtpCallback callback) {
        if (!isConfigured()) {
            callback.onFailure("URL HTTPS server BeHealthy belum dikonfigurasi.", 0);
            return;
        }

        executor.execute(() -> {
            String errorMessage = null;
            int retryAfterSeconds = 0;
            try {
                Request request = new Request.Builder()
                        .url(serverUrl + path)
                        .post(RequestBody.create(payload.toString(), JSON))
                        .build();

                try (Response response = httpClient.newCall(request).execute()) {
                    String responseBody = response.body() != null
                            ? response.body().string() : "";
                    JSONObject result = new JSONObject(responseBody);
                    if (!response.isSuccessful() || !result.optBoolean(successField)) {
                        errorMessage = result.optString(
                                "error", "Permintaan OTP gagal. Silakan coba lagi.");
                        retryAfterSeconds = Math.max(0, result.optInt("retryAfterSeconds", 0));
                    }
                }
            } catch (IOException | JSONException exception) {
                errorMessage = "Tidak dapat menghubungi server OTP. Periksa koneksi internet.";
            }

            String finalErrorMessage = errorMessage;
            int finalRetryAfterSeconds = retryAfterSeconds;
            mainHandler.post(() -> {
                if (finalErrorMessage == null) {
                    callback.onSuccess();
                } else {
                    callback.onFailure(finalErrorMessage, finalRetryAfterSeconds);
                }
            });
        });
    }
}
