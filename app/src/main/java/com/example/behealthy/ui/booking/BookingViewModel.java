package com.example.behealthy.ui.booking;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.behealthy.data.model.Booking;
import com.example.behealthy.data.service.PaymentService;

public class BookingViewModel extends ViewModel {

    private final MutableLiveData<Boolean> bookingSuccess = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Double> currentHarga = new MutableLiveData<>();
    private final MutableLiveData<String> currentUmurKategori = new MutableLiveData<>();

    public LiveData<Boolean> getBookingSuccess() {
        return bookingSuccess;
    }

    public LiveData<String> getError() {
        return errorMessage;
    }

    public LiveData<Double> getCurrentHarga() {
        return currentHarga;
    }

    public LiveData<String> getCurrentUmurKategori() {
        return currentUmurKategori;
    }

    /**
     * Hitung harga berdasarkan kategori umur
     */
    public void calculateHarga(String umurKategori) {
        this.currentUmurKategori.setValue(umurKategori);
        double harga = 0;
        switch (umurKategori) {
            case "Anak-anak":
                harga = 50000;
                break;
            case "Remaja-Dewasa":
                harga = 75000;
                break;
            case "Lansia":
                harga = 60000;
                break;
        }
        currentHarga.setValue(harga);
    }

    /**
     * Siapkan data booking lalu minta snap token ke Midtrans (sandbox).
     * Snap token yang berhasil dibuat dikirim lewat callback dan dipakai
     * fragment untuk membuka UI pembayaran Midtrans (startPaymentUiFlow).
     */
    public void preparePayment(Booking booking, MidtransTokenCallback callback) {
        // Update booking dengan harga dan status payment
        booking.setHarga(currentHarga.getValue() != null ? currentHarga.getValue() : 0);
        booking.setUmurKategori(currentUmurKategori.getValue());
        booking.setPaymentStatus("pending");
        booking.setStatus("payment_pending");

        errorMessage.setValue(null);

        new PaymentService().createSnapTransaction(booking,
                new PaymentService.SnapTokenCallback() {
                    @Override
                    public void onSuccess(String snapToken, String orderId) {
                        // Simpan orderId Midtrans ke booking (untuk webhook)
                        booking.setOrderId(orderId);
                        callback.onTokenReady(snapToken, orderId, booking);
                    }

                    @Override
                    public void onFailure(String error) {
                        errorMessage.setValue(error);
                        callback.onTokenError(error);
                    }
                });
    }

    public interface MidtransTokenCallback {
        void onTokenReady(String snapToken, String orderId, Booking booking);
        void onTokenError(String error);
    }

    @Deprecated
    public void submitBooking(String nama, String tanggal, String lokasi, String jenis) {
        // Deprecated - gunakan payment flow sekarang
    }
}