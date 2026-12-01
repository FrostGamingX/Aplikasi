package com.example.behealthy.data.model;

import com.google.firebase.Timestamp;

public class Booking {
    private String bookingId;          // auto-generated oleh Firestore
    private String userId;             // UID dari Firebase Auth
    private String namaLengkap;
    private String tanggal;            // format: "dd/MM/yyyy"
    private String lokasi;             // misal: "Puskesmas Mulyorejo" atau "RSUD Dr. Soetomo"
    private String jenisPemeriksaan;   // misal: "Cek Gula Darah", "Cek Kolesterol", dll
    private String status;             // "pending", "confirmed", "cancelled", "completed"
    private long timestamp;            // waktu pembuatan (System.currentTimeMillis())
    private String umurKategori;       // "anak-anak", "remaja-dewasa", "lansia"
    private String deskripsi;          // Keluhan/symptoma pendaftar (opsional)
    private double harga;              // harga berdasarkan kategori umur
    private String paymentStatus;      // "pending", "paid", "failed"
    private Object paymentTimestamp;   // millis dari aplikasi atau Timestamp dari server
    private String orderId;            // order ID Midtrans (untuk webhook/verifikasi)

    public Booking() {}

    // Getter dan Setter
    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getTanggal() {
        return tanggal;
    }

    public void setTanggal(String tanggal) {
        this.tanggal = tanggal;
    }

    public String getLokasi() {
        return lokasi;
    }

    public void setLokasi(String lokasi) {
        this.lokasi = lokasi;
    }

    public String getJenisPemeriksaan() {
        return jenisPemeriksaan;
    }

    public void setJenisPemeriksaan(String jenisPemeriksaan) {
        this.jenisPemeriksaan = jenisPemeriksaan;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getUmurKategori() {
        return umurKategori;
    }

    public void setUmurKategori(String umurKategori) {
        this.umurKategori = umurKategori;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }

    public double getHarga() {
        return harga;
    }

    public void setHarga(double harga) {
        this.harga = harga;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public long getPaymentTimestamp() {
        if (paymentTimestamp instanceof Number) {
            return ((Number) paymentTimestamp).longValue();
        }
        if (paymentTimestamp instanceof Timestamp) {
            return ((Timestamp) paymentTimestamp).toDate().getTime();
        }
        return 0L;
    }

    public void setPaymentTimestamp(Object paymentTimestamp) {
        this.paymentTimestamp = paymentTimestamp;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }
}
