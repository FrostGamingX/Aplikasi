package com.example.behealthy.ui.konsultasi;

public class ChatMessage {
    public String text;
    public boolean isFromUser;

    public ChatMessage(String text, boolean isFromUser) {
        this.text = text;
        this.isFromUser = isFromUser;
    }
}