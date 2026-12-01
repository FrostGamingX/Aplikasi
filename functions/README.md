# Firebase Cloud Functions - BeHealthy

Folder ini berisi Cloud Function untuk webhook notifikasi pembayaran Midtrans.

## Isi

- `functions/index.js` - webhook `onMidtransNotification`
- `functions/package.json` - dependensi Node.js
- `../firebase.json` - konfigurasi deploy

## Cara Deploy

Jalankan dari root project (folder `Behealthy`):

```bash
# 1. Login ke Firebase (sekali saja)
npx firebase-tools login

# 2. Pilih project (behealthy-6ee8c)
npx firebase-tools use behealthy-6ee8c

# 3. Simpan server key Midtrans sebagai secret (JANGAN commit!)
npx firebase-tools functions:secrets:set MIDTRANS_SERVER_KEY
#    Tempel: [REDACTED_MIDTRANS_SERVER_KEY]

# 4. Deploy
npx firebase-tools deploy --only functions
```

Setelah deploy, Firebase menampilkan URL function, contoh:

```
https://asia-southeast2-behealthy-6ee8c.cloudfunctions.net/onMidtransNotification
```

## Daftarkan URL ke Midtrans

Di `PaymentService.createSnapTransaction()` sudah ada field `notification` yang
mengirim URL ini ke Midtrans. Ganti konstanta `NOTIFICATION_URL` di file itu
dengan URL asli hasil deploy di atas.

Alternatif: daftarkan manual di Midtrans Dashboard (Settings > Configuration >
Payment Notification URL) dengan URL yang sama.

## Aturan penting

- Jangan pernah commit `MIDTRANS_SERVER_KEY` ke repository - gunakan secrets.
- Signature diverifikasi dengan SHA512(order_id + status_code + gross_amount + serverKey).
- Booking dicari via field `orderId` di collection `bookings`.
