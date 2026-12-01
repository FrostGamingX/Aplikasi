package com.example.behealthy.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class GroqChatRequest {
    
    @SerializedName("model")
    private String model;
    
    @SerializedName("messages")
    private List<GroqMessage> messages;
    
    @SerializedName("temperature")
    private double temperature;
    
    @SerializedName("max_tokens")
    private int maxTokens;
    
    @SerializedName("stream")
    private boolean stream;
    
    public GroqChatRequest() {}
    
    public GroqChatRequest(String model, List<GroqMessage> messages) {
        this.model = model;
        this.messages = messages;
        this.temperature = 0.7;
        this.maxTokens = 1024;
        this.stream = false;
    }
    
    public String getModel() {
        return model;
    }
    
    public void setModel(String model) {
        this.model = model;
    }
    
    public List<GroqMessage> getMessages() {
        return messages;
    }
    
    public void setMessages(List<GroqMessage> messages) {
        this.messages = messages;
    }
    
    public double getTemperature() {
        return temperature;
    }
    
    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }
    
    public int getMaxTokens() {
        return maxTokens;
    }
    
    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }
    
    public boolean isStream() {
        return stream;
    }
    
    public void setStream(boolean stream) {
        this.stream = stream;
    }
}
