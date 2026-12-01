package com.example.behealthy.data.model;

public class User {
    private String uid;                // Firebase Auth UID
    private String email;
    private String namaLengkap;
    private String noTelepon;
    private String tanggalLahir;       // format: "dd/MM/yyyy"
    private String jenisKelamin;       // "Laki-laki" / "Perempuan"
    private String fotoProfilUrl;      // URL gambar profil (opsional)
    private long createdAt;

    public User() {}

    // Getter dan Setter
    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getNoTelepon() {
        return noTelepon;
    }

    public void setNoTelepon(String noTelepon) {
        this.noTelepon = noTelepon;
    }

    public String getTanggalLahir() {
        return tanggalLahir;
    }

    public void setTanggalLahir(String tanggalLahir) {
        this.tanggalLahir = tanggalLahir;
    }

    public String getJenisKelamin() {
        return jenisKelamin;
    }

    public void setJenisKelamin(String jenisKelamin) {
        this.jenisKelamin = jenisKelamin;
    }

    public String getFotoProfilUrl() {
        return fotoProfilUrl;
    }

    public void setFotoProfilUrl(String fotoProfilUrl) {
        this.fotoProfilUrl = fotoProfilUrl;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}