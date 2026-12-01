package com.example.behealthy.data.service;

import android.util.Log;

import com.example.behealthy.BuildConfig;
import com.example.behealthy.data.model.Booking;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Integrasi pembayaran Midtrans Snap (SANDBOX).
 *
 * Alur:
 * 1. createSnapTransaction() -> panggil Snap API sandbox untuk membuat
 *    transaksi dan mendapatkan SNAP TOKEN.
 * 2. Token dikembalikan ke pemanggil (BookingFragment) untuk membuka
 *    halaman pembayaran Midtrans UI Kit lewat startPaymentUiFlow().
 * 3. Hasil transaksi (success/pending/failed/canceled) ditangkap fragment,
 *    yang kemudian mengubah paymentStatus booking.
 *
 * CATATAN KEAMANAN: Server Key dipakai langsung dari aplikasi ini HANYA
 * untuk keperluan sandbox/demo. Untuk produksi, pembuatan snap token
 * HARUS dipindahkan ke server/backend (server key tidak boleh ada di APK).
 */
public class PaymentService {

    private static final String TAG = "PaymentService";

    // Endpoint Snap API sandbox
    private static final String SNAP_API_URL =
            "https://app.sandbox.midtrans.com/snap/v1/transactions";

    /**
     * URL webhook Cloud Function untuk notifikasi pembayaran (Tahap B).
     * GANTI dengan URL asli setelah Cloud Function di-deploy.
     * Lihat panduan di functions/README.md.
     */
    private static final String NOTIFICATION_URL =
            "https://asia-southeast2-behealthy-6ee8c.cloudfunctions.net/onMidtransNotification";

    private final OkHttpClient client = new OkHttpClient();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public interface SnapTokenCallback {
        /** Dipanggil di main thread saat snap token berhasil dibuat. */
        void onSuccess(String snapToken, String orderId);

        /** Dipanggil di main thread saat pembuatan transaksi gagal. */
        void onFailure(String errorMessage);
    }

    /**
     * Buat transaksi Snap di Midtrans sandbox dan kembalikan snap token.
 * Callback selalu dieksekusi di main thread.
     */
    public void createSnapTransaction(Booking booking, SnapTokenCallback callback) {
        executor.execute(() -> {
            try {
                String orderId = "booking-" + UUID.randomUUID().toString();
                long harga = Math.round(booking.getHarga());

                // Body Snap API
                JSONObject body = new JSONObject();
                body.put("transaction_details", new JSONObject()
                        .put("order_id", orderId)
                        .put("gross_amount", harga));
                body.put("item_details", new JSONArray()
                        .put(new JSONObject()
                                .put("id", "cek-kesehatan")
                                .put("price", harga)
                                .put("quantity", 1)
                                .put("name", booking.getJenisPemeriksaan())));
                body.put("customer_details", new JSONObject()
                        .put("first_name", booking.getNamaLengkap()));

                // Webhook notification: Midtrans akan mengirim status pembayaran
                // ke Cloud Function ini untuk update Firestore server-side
                body.put("notification", new JSONObject()
                        .put("url", NOTIFICATION_URL));

                // Authorization: Basic base64(SERVER_KEY + ":")
                String auth = android.util.Base64.encodeToString(
                        (BuildConfig.MIDTRANS_SERVER_KEY + ":").getBytes(),
                        android.util.Base64.NO_WRAP);

                Request request = new Request.Builder()
                        .url(SNAP_API_URL)
                        .post(RequestBody.create(body.toString(),
                                MediaType.parse("application/json; charset=utf-8")))
                        .header("Accept", "application/json")
                        .header("Authorization", "Basic " + auth)
                        .build();

                Response response = client.newCall(request).execute();
                String responseBody = response.body() != null
                        ? response.body().string() : "";

                if (!response.isSuccessful()) {
                    Log.e(TAG, "Snap API error " + response.code() + ": " + responseBody);
                    postFailure(callback, "Gagal membuat transaksi Midtrans (HTTP "
                            + response.code() + ")");
                    return;
                }

                JSONObject json = new JSONObject(responseBody);
                String snapToken = json.optString("token", "");
                if (snapToken.isEmpty()) {
                    postFailure(callback, "Snap token tidak diterima dari Midtrans");
                    return;
                }

                Log.d(TAG, "Snap token dibuat untuk order " + orderId);
                String finalToken = snapToken;
                postSuccess(callback, finalToken, orderId);

            } catch (IOException | org.json.JSONException e) {
                Log.e(TAG, "Gagal membuat snap token", e);
                postFailure(callback, "Gagal menghubungi Midtrans: " + e.getMessage());
            }
        });
    }

    private void postSuccess(SnapTokenCallback callback, String token, String orderId) {
        new android.os.Handler(android.os.Looper.getMainLooper())
                .post(() -> callback.onSuccess(token, orderId));
    }

    private void postFailure(SnapTokenCallback callback, String message) {
        new android.os.Handler(android.os.Looper.getMainLooper())
                .post(() -> callback.onFailure(message));
    }

    /**
     * Terapkan hasil transaksi Midtrans ke objek booking.
     * status: "success", "pending", "failed", "canceled"
     */
    public static void applyTransactionResult(Booking booking, String status) {
        if (booking == null) return;
        switch (status) {
            case "success":
            case "capture":
            case "settlement":
                // Pembayaran berhasil -> MENUNGGU KONFIRMASI ADMIN (bukan langsung confirmed)
                booking.setPaymentStatus("paid");
                booking.setStatus("menunggu");
                booking.setPaymentTimestamp(System.currentTimeMillis());
                break;
            case "pending":
                booking.setPaymentStatus("pending");
                booking.setStatus("payment_pending");
                break;
            case "failed":
            case "canceled":
            default:
                booking.setPaymentStatus("failed");
                booking.setStatus("cancelled");
                break;
        }
    }

    public interface TransactionStatusCallback {
        /** Dipanggil di main thread dengan status terkini dari API Midtrans. */
        void onStatus(String transactionStatus, String fraudStatus);

        void onError(String errorMessage);
    }

    /**
     * Ambil status transaksi TERKINI dari API Midtrans (server-side check).
     * Dipakai setelah UI Kit menutup, karena status dari callback UI Kit
     * bisa saja tidak sinkron (contoh: kartu masih diproses -> pending).
     */
    public void checkTransactionStatus(String orderId, TransactionStatusCallback callback) {
        executor.execute(() -> {
            try {
                String auth = android.util.Base64.encodeToString(
                        (BuildConfig.MIDTRANS_SERVER_KEY + ":").getBytes(),
                        android.util.Base64.NO_WRAP);

                Request request = new Request.Builder()
                        .url("https://api.sandbox.midtrans.com/v2/" + orderId + "/status")
                        .get()
                        .header("Accept", "application/json")
                        .header("Authorization", "Basic " + auth)
                        .build();

                Response response = client.newCall(request).execute();
                String body = response.body() != null ? response.body().string() : "";

                if (!response.isSuccessful()) {
                    Log.e(TAG, "Status API error " + response.code() + ": " + body);
                    postStatusError(callback, "Gagal cek status Midtrans (HTTP "
                            + response.code() + ")");
                    return;
                }

                JSONObject json = new JSONObject(body);
                String txStatus = json.optString("transaction_status", "");
                String fraudStatus = json.optString("fraud_status", "");
                postStatus(callback, txStatus, fraudStatus);

            } catch (IOException | org.json.JSONException e) {
                Log.e(TAG, "Gagal cek status transaksi", e);
                postStatusError(callback, "Gagal menghubungi Midtrans: " + e.getMessage());
            }
        });
    }

    private void postStatus(TransactionStatusCallback callback,
                            String txStatus, String fraudStatus) {
        new android.os.Handler(android.os.Looper.getMainLooper())
                .post(() -> callback.onStatus(txStatus, fraudStatus));
    }

    private void postStatusError(TransactionStatusCallback callback, String message) {
        new android.os.Handler(android.os.Looper.getMainLooper())
                .post(() -> callback.onError(message));
    }
}
