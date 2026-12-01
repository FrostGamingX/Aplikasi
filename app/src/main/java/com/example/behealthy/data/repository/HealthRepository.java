package com.example.behealthy.data.repository;

import com.example.behealthy.data.model.HealthCheck;

import java.util.List;

public interface HealthRepository {

    interface HealthCheckCallback {
        void onSuccess(HealthCheck result);
        void onFailure(String errorMessage);
    }

    interface HealthCheckListCallback {
        void onSuccess(List<HealthCheck> results);
        void onFailure(String errorMessage);
    }

    /**
     * Simpan hasil cek kesehatan baru (BMI) ke Firestore collection "health_checks"
     */
    void saveHealthCheck(HealthCheck healthCheck, HealthCheckCallback callback);

    /**
     * Ambil semua riwayat cek kesehatan milik user
     */
    void getUserHealthChecks(String userId, HealthCheckListCallback callback);

    /**
     * Ambil hasil cek kesehatan terakhir (untuk ditampilkan di home)
     */
    void getLatestHealthCheck(String userId, HealthCheckCallback callback);

    /**
     * Hapus riwayat cek tertentu (opsional)
     */
    void deleteHealthCheck(String checkId, HealthCheckCallback callback);
}