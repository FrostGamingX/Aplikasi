package com.example.behealthy.data.model;

public class HealthCheck {
    private String checkId;            // auto-generated oleh Firestore
    private String userId;
    private double beratBadan;         // dalam kg
    private double tinggiBadan;        // dalam cm
    private double bmi;
    private String kategori;           // "Kurus", "Normal", "Gemuk", "Obesitas"
    private String saran;
    private long timestamp;

    public HealthCheck() {}

    // Constructor lengkap (opsional, untuk memudahkan pembuatan objek)
    public HealthCheck(String userId, double beratBadan, double tinggiBadan, double bmi,
                       String kategori, String saran, long timestamp) {
        this.userId = userId;
        this.beratBadan = beratBadan;
        this.tinggiBadan = tinggiBadan;
        this.bmi = bmi;
        this.kategori = kategori;
        this.saran = saran;
        this.timestamp = timestamp;
    }

    // Getter dan Setter
    public String getCheckId() {
        return checkId;
    }

    public void setCheckId(String checkId) {
        this.checkId = checkId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public double getBeratBadan() {
        return beratBadan;
    }

    public void setBeratBadan(double beratBadan) {
        this.beratBadan = beratBadan;
    }

    public double getTinggiBadan() {
        return tinggiBadan;
    }

    public void setTinggiBadan(double tinggiBadan) {
        this.tinggiBadan = tinggiBadan;
    }

    public double getBmi() {
        return bmi;
    }

    public void setBmi(double bmi) {
        this.bmi = bmi;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori;
    }

    public String getSaran() {
        return saran;
    }

    public void setSaran(String saran) {
        this.saran = saran;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}