package com.example.behealthy.data.repository;

import com.example.behealthy.data.model.Booking;

import java.util.List;

public interface BookingRepository {

    interface BookingCallback {
        void onSuccess(Booking booking);
        void onFailure(String errorMessage);
    }

    interface BookingListCallback {
        void onSuccess(List<Booking> bookings);
        void onFailure(String errorMessage);
    }

    /**
     * Membuat pemesanan baru (simpan ke Firestore collection "bookings")
     */
    void createBooking(Booking booking, BookingCallback callback);

    /**
     * Update status booking (misal dari pending → confirmed)
     */
    void updateBookingStatus(String bookingId, String newStatus, BookingCallback callback);

    /**
     * Update booking (tanggal atau data lainnya)
     */
    void updateBooking(Booking booking, BookingCallback callback);


    /**
     * Ambil semua booking milik user tertentu
     */
    void getUserBookings(String userId, BookingListCallback callback);

    /**
     * Ambil booking berdasarkan ID
     */
    void getBookingById(String bookingId, BookingCallback callback);

    /**
     * Hapus/cancel booking
     */
    void deleteBooking(String bookingId, BookingCallback callback);
}
