/**
 * BeHealthy - Webhook Notifikasi Pembayaran Midtrans (Tahap B)
 *
 * Alur:
 * 1. Midtrans mengirim POST ke URL function ini setelah status transaksi berubah.
 * 2. Function memverifikasi signature: SHA512(order_id + status_code + gross_amount + SERVER_KEY).
 * 3. Mapping status transaksi -> paymentStatus booking di Firestore:
 *      capture / settlement -> "paid"     (status "confirmed", paymentTimestamp = now)
 *      pending              -> "pending"  (status "payment_pending")
 *      expire / cancel / deny / failure -> "failed" (status "cancelled")
 * 4. Dokumen dicari berdasarkan field orderId pada collection "bookings".
 *
 * Deploy:
 *   firebase deploy --only functions
 *
 * Wajib: set secret server key sebelum deploy
 *   firebase functions:secrets:set MIDTRANS_SERVER_KEY
 */

const functions = require("firebase-functions");
const crypto = require("crypto");
const admin = require("firebase-admin");

admin.initializeApp();

const db = admin.firestore();

// Versi API yang direkomendasikan Midtrans
const runtimeOpts = {
  region: "asia-southeast2", // Jakarta - dekat dengan pengguna aplikasi
};

exports.onMidtransNotification = functions
  .runWith(runtimeOpts)
  .https.onRequest(async (req, res) => {
    // Hanya terima POST dari Midtrans
    if (req.method !== "POST") {
      return res.status(405).send("Method Not Allowed");
    }

    const notification = req.body || {};

    const orderId = notification.order_id;
    const statusCode = String(notification.status_code ?? "");
    const grossAmount = String(notification.gross_amount ?? "");
    const signatureKey = notification.signature_key;
    const transactionStatus = notification.transaction_status;
    const fraudStatus = notification.fraud_status;

    if (!orderId || !signatureKey || !transactionStatus) {
      functions.logger.warn("Payload tidak lengkap", { body: notification });
      return res.status(400).send("Bad Request");
    }

    // ---- 1. Verifikasi signature (SHA512) ----
    const serverKey = process.env.MIDTRANS_SERVER_KEY;
    if (!serverKey) {
      functions.logger.error("MIDTRANS_SERVER_KEY belum di-set di secrets");
      return res.status(500).send("Server misconfigured");
    }

    const expected = crypto
      .createHash("sha512")
      .update(orderId + statusCode + grossAmount + serverKey)
      .digest("hex");

    if (expected !== signatureKey) {
      functions.logger.error("Signature tidak valid", { orderId });
      return res.status(403).send("Invalid signature");
    }

    // ---- 2. Mapping status Midtrans -> status aplikasi ----
    let paymentStatus;
    let bookingStatus;

    switch (transactionStatus) {
      case "capture":
      case "settlement":
        // Card fraud check: hanya terima bila fraud_status accept.
        // Booking masuk ke status "menunggu" = menunggu konfirmasi admin via web
        if (fraudStatus && fraudStatus !== "accept") {
          paymentStatus = "pending";
          bookingStatus = "payment_pending";
        } else {
          paymentStatus = "paid";
          bookingStatus = "menunggu";
        }
        break;
      case "pending":
        paymentStatus = "pending";
        bookingStatus = "payment_pending";
        break;
      case "expire":
      case "cancel":
      case "deny":
      case "failure":
        paymentStatus = "failed";
        bookingStatus = "cancelled";
        break;
      case "refund":
      case "partial_refund":
        paymentStatus = "refunded";
        bookingStatus = "cancelled";
        break;
      default:
        functions.logger.warn("Status tidak dikenal", { orderId, transactionStatus });
        paymentStatus = "pending";
        bookingStatus = "payment_pending";
    }

    // ---- 3. Update dokumen booking berdasarkan orderId ----
    try {
      const snapshot = await db.collection("bookings")
        .where("orderId", "==", orderId)
        .limit(1)
        .get();

      if (snapshot.empty) {
        functions.logger.warn("Booking tidak ditemukan untuk orderId", { orderId });
        // Tetap 200 supaya Midtrans tidak retry terus
        return res.status(200).send("Booking not found, ignored");
      }

      const doc = snapshot.docs[0];

      // Jangan menurunkan status: kalau sudah paid, abaikan update lama/pending
      const current = doc.data();
      if (current.paymentStatus === "paid" && paymentStatus !== "paid") {
        functions.logger.info("Skip: booking sudah paid", { orderId });
        return res.status(200).send("Already paid, ignored");
      }
      // Jangan timpa status "menunggu" (menunggu konfirmasi admin) dengan
      // status lebih rendah dari webhook yang datang terlambat
      if (current.status === "menunggu" && bookingStatus !== "menunggu") {
        functions.logger.info("Skip: booking sudah menunggu konfirmasi admin", { orderId });
        return res.status(200).send("Already waiting for admin, ignored");
      }

      const update = {
        paymentStatus,
        status: bookingStatus,
      };
      if (paymentStatus === "paid") {
        update.paymentTimestamp = Date.now();
      }

      await doc.ref.update(update);

      functions.logger.info("Booking diperbarui", { orderId, paymentStatus });
      return res.status(200).send("OK");
    } catch (err) {
      functions.logger.error("Gagal update booking", { orderId, error: err.message });
      return res.status(500).send("Internal Error");
    }
  });
