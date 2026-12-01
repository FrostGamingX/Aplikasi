# PANDUAN SETUP — BeHealthy

Status per **22 Oktober 2026** (sudah diuji langsung ke server Firebase dengan
user sungguhan, bukan hanya cek status endpoint).

| Komponen | Status | Catatan |
|---|---|---|
| **Cloud Firestore** | ✅ **AKTIF & TERSAMBUNG** | Database sudah dibuat. Tes end-to-end: buat user → write → read → hapus = **HTTP 200 semua** |
| Security Rules | ✅ **AKTIF** | Data user lain ditolak `403 PERMISSION_DENIED` → rules per-user bekerja |
| Firebase Auth (email/password) | ✅ **AKTIF** | Daftar + login sungguhan berhasil |
| Firebase Auth (Google) | ⚠️ | OAuth Web client OK, **Android OAuth client (SHA-1) belum terdaftar** |
| NewsAPI | ✅ OK | HTTP 200 |
| Groq AI | ✅ OK | Model `qwen/qwen3.8-27b` (model lama `llama-3.3-70b-versatile` sudah dihapus provider) |
| Gemini AI (2 key) | ✅ **KEDUA KEY VALID** | `gemini-3.8-flash` → HTTP 200. Rotasi otomatis key utama → cadangan |
| Composite index | ➖ **OPSIONAL** | App sudah diubah supaya tidak butuh index (sort di memori) |
| Build | ✅ OK | `BUILD SUCCESSFUL`, APK ±14.9 MB |

---

## Ringkasan Jawaban

**Isi aplikasi:** BeHealthy — aplikasi Android (Java, MVVM + Repository) layanan
kesehatan: cek BMI/berat badan, booking dokter + pembayaran, konsultasi AI
(dokter simulasi) dengan riwayat chat, artikel kesehatan (NewsAPI), kalender,
dan profil pengguna.

**Database yang dipakai:** **Google Cloud Firestore** (NoSQL document database)
dengan **Firebase Authentication** sebagai penyedia identitas.

| Collection | Isi | Diakses oleh |
|---|---|---|
| `users/{uid}` | profil user (nama, email, dll) | `AuthRepositoryImpl` |
| `health_checks` | riwayat cek BMI/berat badan | `HealthRepositoryImpl` |
| `bookings` | data booking dokter + status bayar | `BookingRepositoryImpl` |
| `users/{uid}/chat_history/{chatId}/messages` | riwayat chat AI | `KonsultasiChatFragment` |

Penyimpanan tambahan: `SharedPreferences` (cache email user), Retrofit + OkHttp
untuk NewsAPI / Groq / Gemini.

**Apakah masih tersambung?** ✅ **YA, sudah tersambung dan berfungsi normal.**
Diverifikasi dengan tes end-to-end nyata (bukan cuma ping endpoint).

---

## LANGKAH 1 (WAJIB) — Daftarkan Android OAuth Client (Login Google)

Email/password sudah jalan penuh. Login Google masih perlu SHA-1 terdaftar.

1. Firebase Console → **Authentication → Sign-in method → Google**
2. Klik ikon **Android** (ikon troubleshooting 🛠) di baris "Configure Google Sign-in"
3. Masukkan package name: `com.example.behealthy`
4. Ambil **SHA-1** debug keystore:
   ```powershell
   keytool -list -v -alias androiddebugkey -keypass android `
     -keystore "$env:USERPROFILE\.android\debug.keystore"
   ```
   > Di Android Studio: **View → Tool Windows → Task Manager → Signing reports**
   > untuk SHA-1 release gunakan keystore signingConfig Anda.
5. Download ulang `google-services.json` dan replace `app/google-services.json`

---

## LANGKAH 2 (OPSIONAL) — Composite index

Aplikasi **sudah berjalan tanpa** composite index karena query `health_checks` &
`bookings` tidak lagi memakai `orderBy` di server (urutan newest-first dihitung
di memori — lihat `HealthRepositoryImpl` & `BookingRepositoryImpl`).

Kalau nanti ingin mengaktifkan pengurutan sisi server (mis. untuk paginasi
skala besar), buat index di **Firestore → Indexes → Add index**:

| Collection | Fields | Query scope |
|---|---|---|
| `health_checks` | `userId` Asc, `timestamp` Desc | Collection |
| `bookings` | `userId` Asc, `timestamp` Desc | Collection |

(definisi JSON-nya sudah ada di `firestore.indexes.json`)

---

## LANGKAH 3 (SUDAH SELESAI) — Setup API Key

Semua key ada di `local.properties` (sudah masuk `.gitignore`):

```properties
GROQ_API_KEY=gsk_...
GROQ_MODEL=qwen/qwen3.8-27b
NEWS_API_KEY=...
GEMINI_API_KEY=AQ.Ab8RN...
GEMINI_SECOND_API_KEY=AQ.Ab8RN...
GEMINI_MODEL=gemini-3.8-flash
MIDTRANS_CLIENT_KEY=Mid-client-...
```

> **Catatan model Gemini:** `gemini-2.0-flash` sudah **di-retire** provider
> (balas `404: no longer available`). Yang dipakai sekarang `gemini-3.8-flash`.
> Daftar model yang tersedia bisa dicek:
> `https://generativelanguage.googleapis.com/v1beta/models?key=<GEMINI_API_KEY>`

### Provider AI: Groq → Gemini (fallback)

`AiChatService` (file baru) memakai strategi:

1. Coba **Groq** (provider utama, cepat)
2. Kalau gagal / kena limit → **Gemini**
3. Di Gemini ada **2 API key**; key pertama gagal → otomatis pakai key kedua

---

## Verifikasi

### 1. Cek koneksi database & API (ringkas)

```powershell
.\cek_koneksi.ps1
```

Output saat ini:

```
=== BeHealthy - Cek Koneksi (project: behealthy-6ee8c) ===

[OK]   Cloud Firestore                    HTTP 403  ADA & aktif (403 = rules menolak akses anonim - normal)
[OK]   Firebase Auth (email/password)     HTTP 400  AKTIF (email dummy ditolak = normal)
[OK]   NewsAPI (artikel)                  HTTP 200  OK
[OK]   Groq AI (chat dokter)              HTTP 200  model: qwen/qwen3.8-27b
[OK]   Gemini AI - key utama              HTTP 200  model: gemini-3.8-flash
[OK]   Gemini AI - key cadangan           HTTP 200  model: gemini-3.8-flash
```

> `403` pada Firestore itu **normal** — artinya database ada, tapi security rules
> menolak akses anonim (tanpa login). Ini justru tanda rules sudah aktif.

### 2. Tes end-to-end Firestore (membuat user sungguhan)

```powershell
.\tes_firestore_e2e.ps1
```

Skrip ini membuat user test di Firebase Auth, menulis & membaca dokumen
Firestore dengan token asli, mengecek security rules, lalu **menghapus semua
data test** (user + dokumen). Output saat ini:

```
=== BeHealthy - Tes End-to-End Firestore (behealthy-6ee8c) ===

[OK]   Buat user test (Auth)                      uid=...
[OK]   Write users/...                            HTTP 200
[OK]   Read users/...                             HTTP 200
[OK]   Write health_checks                        HTTP 200
[OK]   [opsional] composite index health_checks   composite index belum dibuat (OPSIONAL - app tidak memakainya)
[OK]   [opsional] composite index bookings        composite index belum dibuat (OPSIONAL - app tidak memakainya)
[OK]   Query pola aplikasi (tanpa orderBy)        HTTP 200 -> tidak butuh composite index
[OK]   Rules: akses data user lain ditolak        HTTP 403 (ditolak rules - benar)
[OK]   Cleanup health_checks                      HTTP 200
[OK]   Cleanup users/...                          HTTP 200
[OK]   Cleanup user Auth                          HTTP 200

=== HASIL: 11 sukses, 0 gagal ===
```

---

## Perubahan kode yang sudah dilakukan

### File baru
| File | Isi |
|---|---|
| `data/repository/AuthRepositoryImpl.java` | Implementasi `AuthRepository`: login/register email, Google credential, simpan & baca profil di `users/{uid}` |
| `data/remote/AiChatService.java` | Facade AI: Groq → fallback Gemini, dengan rotasi 2 API key |
| `data/remote/GeminiApiClient.java` | Retrofit client Gemini + daftar key yang dipakai rotasi |
| `data/remote/GeminiApiService.java` | Retrofit interface `generateContent` |
| `data/model/GeminiRequest.java` | Body request Gemini (systemInstruction, contents, generationConfig) |
| `data/model/GeminiResponse.java` | Body response Gemini |
| `firestore.rules` | Security Rules per-user untuk semua collection |
| `firestore.indexes.json` | Definisi composite index (opsional) |
| `cek_koneksi.ps1` | Script cek koneksi database & API |
| `tes_firestore_e2e.ps1` | Script tes end-to-end Firestore (user test + cleanup) |
| `PANDUAN_SETUP.md` | Dokumen ini |

### File yang diperbaiki
| File | Perbaikan |
|---|---|
| `ui/auth/LoginFragment.java` | Tombol "Masuk" (email/password) **sekarang berfungsi**; Google Sign-In diteruskan ke Firebase Auth via `signInWithCredential` (sebelumnya `getCurrentUser()` selalu `null`, sehingga **semua operasi Firestore ditolak**); tombol "Daftar" & auto-redirect kalau sudah login |
| `ui/auth/RegisterFragment.java` | Dari "simulasi" → registrasi sungguhan via Firebase Auth + simpan profil ke Firestore |
| `ui/konsultasi/KonsultasiChatFragment.java` | Pindah ke `AiChatService` (Groq + fallback Gemini); model Groq `llama-3.3-70b-versatile` → `qwen/qwen3.8-27b`; riwayat chat hanya untuk user login (bukan `anonymous`) |
| `data/repository/HealthRepositoryImpl.java` | `getUserHealthChecks()` yang tadinya `"Not implemented"` → implementasi sebenarnya; query tanpa `orderBy` (tanpa composite index) + sort di memori; `getLatestHealthCheck` likewise |
| `data/repository/BookingRepositoryImpl.java` | Query tanpa `orderBy` (tanpa composite index) + sort di memori |
| `data/service/PaymentService.java` | Midtrans **server key** yang bocor di komentar **dihapus**; client key diambil dari `BuildConfig` |
| `app/build.gradle.kts` | API key dibaca dari `local.properties`/`gradle.properties` (bukan di-hardcode); tambah `GROQ_API_KEY`, `GROQ_MODEL`, `GEMINI_API_KEY`, `GEMINI_SECOND_API_KEY`, `GEMINI_MODEL`, `MIDTRANS_CLIENT_KEY` |
| `local.properties` | Tambah `GROQ_MODEL`, `GEMINI_API_KEY`, `GEMINI_SECOND_API_KEY`, `GEMINI_MODEL`, `MIDTRANS_CLIENT_KEY` |
| `res/layout/fragment_login.xml` | Tambah `progress_login` |
| `data/model/GroqChatResponse.java` | File duplikat sampah **dihapus** |

---

## Catatan keamanan

- Semua API key **tidak lagi di-hardcode** di source code — semuanya di
  `local.properties` yang sudah masuk `.gitignore`. (Sudah diverifikasi:
  `grep` secret di `app/src/main/java` → bersih.)
- **Midtrans Server Key** yang tadinya tertulis di komentar
  `data/service/PaymentService.java` (`[REDACTED_MIDTRANS_SERVER_KEY]`)
  sudah **dihapus dari source**. Tetap wajib **rotasi key-nya** di dashboard
  Midtrans karena sempat terekspos. Saat ini Midtrans masih simulasi (selalu
  sukses), dependency-nya di-comment karena DNS `maven.midtrans.com` gagal.
- Dependency `firebase-firestore:24.10.3` & `firebase-auth:22.3.1` ditulis eksplisit
  lalu ditimpa `firebase-bom:34.10.0` — boleh dihapus agar versinya konsisten.
- `local.properties` ikut `.gitignore`, tapi `app/google-services.json` **tidak**
  (file itu memang wajar di-commit untuk Android, selama project Firebase-nya
  tidak sensitif). API key Firebase di dalamnya sudah pembatasan Android.
