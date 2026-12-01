package com.example.behealthy.data.repository;

import com.example.behealthy.data.model.HealthCheck;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HealthRepositoryImpl implements HealthRepository {

    /** Batas jumlah data yang diambil per query (menghindari composite index). */
    private static final int MAX_RECORDS = 200;

    private final FirebaseFirestore db;

    private final FirebaseAuth mAuth;

    public HealthRepositoryImpl() {
        this.db = FirebaseFirestore.getInstance();
        this.mAuth = FirebaseAuth.getInstance();
    }

    @Override
    public void saveHealthCheck(HealthCheck healthCheck, HealthCheckCallback callback) {
        db.collection("health_checks")
                .add(healthCheck)
                .addOnSuccessListener(documentReference -> callback.onSuccess(healthCheck))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    @Override
    public void getUserHealthChecks(String userId, HealthCheckListCallback callback) {
        if (userId == null || userId.isEmpty()) {
            callback.onFailure("User ID tidak valid");
            return;
        }

        // Catatan: TIDAK memakai orderBy("timestamp") di server karena butuh
        // composite index (userId + timestamp). Pengurutan dilakukan di memori
        // supaya aplikasi tetap berjalan tanpa perlu membuat index manual.
        db.collection("health_checks")
                .whereEqualTo("userId", userId)
                .limit(MAX_RECORDS)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<HealthCheck> results = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : querySnapshot) {
                        HealthCheck healthCheck = doc.toObject(HealthCheck.class);
                        if (healthCheck != null) {
                            healthCheck.setCheckId(doc.getId());
                            results.add(healthCheck);
                        }
                    }
                    sortByTimestampDesc(results);
                    callback.onSuccess(results);
                })
                .addOnFailureListener(e -> callback.onFailure(
                        "Gagal memuat riwayat cek kesehatan: " + e.getMessage()));
    }


    @Override
    public void getLatestHealthCheck(String userId, HealthCheckCallback callback) {
        if (userId == null || userId.isEmpty()) {
            callback.onFailure("User ID tidak valid");
            return;
        }

        db.collection("health_checks")
                .whereEqualTo("userId", userId)
                .limit(MAX_RECORDS)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    HealthCheck latest = null;
                    for (com.google.firebase.firestore.DocumentSnapshot doc : querySnapshot) {
                        HealthCheck healthCheck = doc.toObject(HealthCheck.class);
                        if (healthCheck == null) {
                            continue;
                        }
                        healthCheck.setCheckId(doc.getId());
                        if (latest == null || healthCheck.getTimestamp() > latest.getTimestamp()) {
                            latest = healthCheck;
                        }
                    }
                    if (latest != null) {
                        callback.onSuccess(latest);
                    } else {
                        callback.onFailure("No health check data found");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /**
     * Urutkan hasil descending berdasarkan timestamp (terbaru di atas).
     */
    private void sortByTimestampDesc(List<HealthCheck> list) {
        Collections.sort(list, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
    }


    @Override
    public void deleteHealthCheck(String checkId, HealthCheckCallback callback) {
        db.collection("health_checks")
                .document(checkId)
                .delete()
                .addOnSuccessListener(aVoid -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }
}
