package com.example.behealthy.data.repository;

import androidx.annotation.NonNull;

import com.example.behealthy.data.model.Booking;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BookingRepositoryImpl implements BookingRepository {

    /** Batas jumlah data yang diambil per query (menghindari composite index). */
    private static final int MAX_RECORDS = 200;

    private final FirebaseFirestore db;
    private static final String BOOKINGS_COLLECTION = "bookings";


    public BookingRepositoryImpl() {
        db = FirebaseFirestore.getInstance();
    }

    @Override
    public void createBooking(Booking booking, BookingCallback callback) {
        // Generate a new document ID
        String bookingId = db.collection(BOOKINGS_COLLECTION).document().getId();
        booking.setBookingId(bookingId);
        
        // Preserve payment status/timestamp if already set by PaymentService
        // Only set defaults if missing
        if (booking.getTimestamp() == 0) {
            booking.setTimestamp(System.currentTimeMillis());
        }
        if (booking.getStatus() == null || booking.getStatus().isEmpty()) {
            booking.setStatus("confirmed");  // Default for paid bookings
        }
        // Don't override paymentStatus/paymentTimestamp if already "paid"

        db.collection(BOOKINGS_COLLECTION)
                .document(bookingId)
                .set(booking)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        callback.onSuccess(booking);
                    } else {
                        callback.onFailure(task.getException() != null ? 
                                task.getException().getMessage() : "Gagal membuat booking: " + task.getException());
                    }
                })
                .addOnFailureListener(e -> callback.onFailure("Firestore error: " + e.getMessage()));
    }

    @Override
    public void updateBookingStatus(String bookingId, String newStatus, BookingCallback callback) {
        db.collection(BOOKINGS_COLLECTION)
                .document(bookingId)
                .update("status", newStatus)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        callback.onSuccess(null);
                    } else {
                        callback.onFailure(task.getException() != null ? 
                                task.getException().getMessage() : "Gagal update status");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    @Override
    public void getUserBookings(String userId, BookingListCallback callback) {
        if (userId == null || userId.isEmpty()) {
            callback.onFailure("User ID tidak valid");
            return;
        }

        // TIDAK memakai orderBy("timestamp") di server karena butuh composite index
        // (userId + timestamp). Pengurutan dilakukan di memori agar aplikasi tetap
        // berjalan tanpa harus membuat composite index manual di Firebase Console.
        db.collection(BOOKINGS_COLLECTION)
                .whereEqualTo("userId", userId)
                .limit(MAX_RECORDS)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        List<Booking> bookings = new ArrayList<>();
                        if (task.getResult() != null) {
                            for (com.google.firebase.firestore.DocumentSnapshot doc : task.getResult()) {
                                Booking booking = doc.toObject(Booking.class);
                                if (booking != null) {
                                    booking.setBookingId(doc.getId());
                                    bookings.add(booking);
                                }
                            }
                        }
                        Collections.sort(bookings, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                        callback.onSuccess(bookings);
                    } else {
                        callback.onFailure(task.getException() != null ? 
                                task.getException().getMessage() : "Gagal load bookings");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }


    @Override
    public void getBookingById(String bookingId, BookingCallback callback) {
        db.collection(BOOKINGS_COLLECTION)
                .document(bookingId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        Booking booking = task.getResult().toObject(Booking.class);
                        if (booking != null) {
                            booking.setBookingId(bookingId);
                            callback.onSuccess(booking);
                        } else {
                            callback.onFailure("Booking tidak ditemukan");
                        }
                    } else {
                        callback.onFailure(task.getException() != null ? 
                                task.getException().getMessage() : "Gagal load booking");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    @Override
    public void deleteBooking(String bookingId, BookingCallback callback) {
        db.collection(BOOKINGS_COLLECTION)
                .document(bookingId)
                .delete()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        callback.onSuccess(null);
                    } else {
                        callback.onFailure(task.getException() != null ? 
                                task.getException().getMessage() : "Gagal hapus booking");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    @Override
    public void updateBooking(Booking booking, BookingCallback callback) {
        db.collection(BOOKINGS_COLLECTION)
                .document(booking.getBookingId())
                .set(booking)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        callback.onSuccess(booking);
                    } else {
                        callback.onFailure(task.getException() != null ? 
                                task.getException().getMessage() : "Gagal update booking");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }
}
