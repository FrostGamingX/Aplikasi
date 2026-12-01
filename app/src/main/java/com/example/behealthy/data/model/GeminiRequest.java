package com.example.behealthy.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Request body untuk Gemini API (REST v1beta generateContent).
 *
 * <p>Contoh:
 * <pre>
 * {
 *   "systemInstruction": {"parts":[{"text":"..."}]},
 *   "contents": [{"role":"user","parts":[{"text":"..."}]}],
 *   "generationConfig": {"temperature":0.7,"maxOutputTokens":1024}
 * }
 * </pre>
 */
public class GeminiRequest {

    @SerializedName("systemInstruction")
    private SystemInstruction systemInstruction;

    @SerializedName("contents")
    private List<Content> contents;

    @SerializedName("generationConfig")
    private GenerationConfig generationConfig;

    public GeminiRequest() {
    }

    public static GeminiRequest create(String systemPrompt, String userPrompt) {
        GeminiRequest request = new GeminiRequest();
        request.systemInstruction = new SystemInstruction(systemPrompt);
        request.contents = new ArrayList<>();
        request.contents.add(Content.user(userPrompt));
        request.generationConfig = new GenerationConfig(0.7f, 1024);

        return request;
    }

    public SystemInstruction getSystemInstruction() {
        return systemInstruction;
    }

    public List<Content> getContents() {
        return contents;
    }

    public GenerationConfig getGenerationConfig() {
        return generationConfig;
    }

    // ------------------------------------------------------------------
    public static class SystemInstruction {
        @SerializedName("parts")
        private List<Part> parts;

        public SystemInstruction(String text) {
            parts = new ArrayList<>();
            parts.add(new Part(text));
        }

        public List<Part> getParts() {
            return parts;
        }
    }

    public static class Content {
        @SerializedName("role")
        private String role;

        @SerializedName("parts")
        private List<Part> parts;

        public Content() {
        }

        public Content(String role, String text) {
            this.role = role;
            this.parts = new ArrayList<>();
            this.parts.add(new Part(text));
        }

        public static Content user(String text) {
            return new Content("user", text);
        }

        public String getRole() {
            return role;
        }

        public List<Part> getParts() {
            return parts;
        }
    }

    public static class Part {
        @SerializedName("text")
        private String text;

        public Part() {
        }

        public Part(String text) {
            this.text = text;
        }

        public String getText() {
            return text;
        }
    }

    public static class GenerationConfig {
        @SerializedName("temperature")
        private float temperature;

        @SerializedName("maxOutputTokens")
        private int maxOutputTokens;

        public GenerationConfig(float temperature, int maxOutputTokens) {
            this.temperature = temperature;
            this.maxOutputTokens = maxOutputTokens;
        }

        public float getTemperature() {
            return temperature;
        }

        public int getMaxOutputTokens() {
            return maxOutputTokens;
        }
    }
}
