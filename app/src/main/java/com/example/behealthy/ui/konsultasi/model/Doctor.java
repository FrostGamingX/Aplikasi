package com.example.behealthy.ui.konsultasi.model;

public class Doctor {
    private String id;
    private String name;
    private String specialty;
    private String profileImageUrl;   // bisa URL atau drawable resource
    private String lastMessage;       // optional: pesan terakhir
    private String lastMessageTime;   // optional: waktu pesan terakhir

    public Doctor(String id, String name, String specialty, String profileImageUrl) {
        this.id = id;
        this.name = name;
        this.specialty = specialty;
        this.profileImageUrl = profileImageUrl;
        this.lastMessage = "Selamat datang! Bagaimana saya bisa membantu?";
        this.lastMessageTime = "Baru saja";
    }

    // Getter & Setter
    public String getId() { return id; }
    public String getName() { return name; }
    public String getSpecialty() { return specialty; }
    public String getProfileImageUrl() { return profileImageUrl; }
    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
    public String getLastMessageTime() { return lastMessageTime; }
    public void setLastMessageTime(String time) { this.lastMessageTime = time; }
}