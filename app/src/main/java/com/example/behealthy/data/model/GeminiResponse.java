package com.example.behealthy.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Response body dari Gemini API (REST v1beta generateContent).
 */
public class GeminiResponse {

    @SerializedName("candidates")
    private List<Candidate> candidates;

    @SerializedName("usageMetadata")
    private UsageMetadata usageMetadata;

    public List<Candidate> getCandidates() {
        return candidates;
    }

    public UsageMetadata getUsageMetadata() {
        return usageMetadata;
    }

    /**
     * Ambil teks jawaban pertama (bisa null kalau tidak ada).
     */
    public String getFirstText() {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        Candidate candidate = candidates.get(0);
        if (candidate == null || candidate.getContent() == null
                || candidate.getContent().getParts() == null
                || candidate.getContent().getParts().isEmpty()) {
            return null;
        }
        return candidate.getContent().getParts().get(0).getText();
    }

    // ------------------------------------------------------------------
    public static class Candidate {
        @SerializedName("content")
        private Content content;

        @SerializedName("finishReason")
        private String finishReason;

        @SerializedName("index")
        private int index;

        public Content getContent() {
            return content;
        }

        public String getFinishReason() {
            return finishReason;
        }

        public int getIndex() {
            return index;
        }
    }

    public static class Content {
        @SerializedName("role")
        private String role;

        @SerializedName("parts")
        private List<GeminiRequest.Part> parts;

        public String getRole() {
            return role;
        }

        public List<GeminiRequest.Part> getParts() {
            return parts;
        }
    }

    public static class UsageMetadata {
        @SerializedName("promptTokenCount")
        private int promptTokenCount;

        @SerializedName("candidatesTokenCount")
        private int candidatesTokenCount;

        @SerializedName("totalTokenCount")
        private int totalTokenCount;

        public int getPromptTokenCount() {
            return promptTokenCount;
        }

        public int getCandidatesTokenCount() {
            return candidatesTokenCount;
        }

        public int getTotalTokenCount() {
            return totalTokenCount;
        }
    }
}
