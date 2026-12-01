package com.example.behealthy.data.repository;

import androidx.annotation.NonNull;

import com.example.behealthy.data.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Implementasi AuthRepository yang memakai Firebase Authentication
 * (email/password + Google) dan menyimpan profil user di Firestore
 * pada collection "users".
 */
public class AuthRepositoryImpl implements AuthRepository {

    private static final String USERS_COLLECTION = "users";

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    public AuthRepositoryImpl() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    @Override
    public void loginWithEmail(String email, String password, AuthCallback callback) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null
                            && task.getResult().getUser() != null) {
                        FirebaseUser user = task.getResult().getUser();
                        // Pastikan dokumen profil tersedia di Firestore
                        ensureUserProfile(user, callback);
                    } else {
                        callback.onFailure(readableError(task.getException()));
                    }
                });
    }

    @Override
    public void registerWithEmail(String email, String password, AuthCallback callback) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null
                            && task.getResult().getUser() != null) {
                        callback.onSuccess(task.getResult().getUser());
                    } else {
                        callback.onFailure(readableError(task.getException()));
                    }
                });
    }

    @Override
    public void logout() {
        mAuth.signOut();
    }

    @Override
    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }

    @Override
    public void saveUserProfile(User user, AuthCallback callback) {
        if (user == null || user.getUid() == null || user.getUid().isEmpty()) {
            callback.onFailure("UID user tidak valid");
            return;
        }

        // createdAt hanya diisi saat profil pertama kali dibuat
        if (user.getCreatedAt() <= 0) {
            user.setCreatedAt(System.currentTimeMillis());
        }

        db.collection(USERS_COLLECTION)
                .document(user.getUid())
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    FirebaseUser current = mAuth.getCurrentUser();
                    if (current != null) {
                        callback.onSuccess(current);
                    } else {
                        callback.onFailure("Profil tersimpan, tetapi sesi login tidak ditemukan");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(
                        "Gagal menyimpan profil: " + e.getMessage()));
    }

    @Override
    public void getUserProfile(String uid, UserProfileCallback callback) {
        if (uid == null || uid.isEmpty()) {
            callback.onFailure("UID user tidak valid");
            return;
        }

        db.collection(USERS_COLLECTION)
                .document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) {
                            callback.onSuccess(user);
                        } else {
                            callback.onFailure("Profil tidak dapat dibaca");
                        }
                    } else {
                        callback.onFailure("Profil user tidak ditemukan");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(
                        "Gagal memuat profil: " + e.getMessage()));
    }

    /**
     * Cek apakah dokumen users/{uid} sudah ada. Jika belum, buat otomatis
     * dari data basic FirebaseUser (email + nama tampilan).
     */
    private void ensureUserProfile(FirebaseUser user, AuthCallback callback) {
        db.collection(USERS_COLLECTION)
                .document(user.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        callback.onSuccess(user);
                        return;
                    }

                    User profile = new User();
                    profile.setUid(user.getUid());
                    profile.setEmail(user.getEmail());
                    profile.setNamaLengkap(user.getDisplayName() != null
                            ? user.getDisplayName() : (user.getEmail() != null ? user.getEmail() : "User"));
                    profile.setFotoProfilUrl(user.getPhotoUrl() != null
                            ? user.getPhotoUrl().toString() : "");
                    profile.setCreatedAt(System.currentTimeMillis());

                    saveUserProfile(profile, callback);
                })
                .addOnFailureListener(e -> {
                    // Profil tidak bisa dibaca, tapi login tetap dianggap sukses
                    callback.onSuccess(user);
                });
    }

    /**
     * Terjemahkan exception Firebase Auth menjadi pesan yang ramah untuk user.
     */
    private String readableError(Exception exception) {
        if (exception instanceof FirebaseAuthException) {
            String code = ((FirebaseAuthException) exception).getErrorCode();
            switch (code) {
                case "ERROR_INVALID_EMAIL":
                    return "Format email tidak valid";
                case "ERROR_WRONG_PASSWORD":
                case "ERROR_INVALID_LOGIN_CREDENTIALS":
                    return "Email atau kata sandi salah";
                case "ERROR_USER_NOT_FOUND":
                    return "Akun tidak ditemukan. Silakan daftar terlebih dahulu.";
                case "ERROR_EMAIL_ALREADY_IN_USE":
                    return "Email sudah terdaftar. Silakan masuk.";
                case "ERROR_WEAK_PASSWORD":
                    return "Kata sandi terlalu lemah (minimal 6 karakter)";
                case "ERROR_INVALID_CREDENTIAL":
                    return "Email atau kata sandi salah";
                case "ERROR_TOO_MANY_REQUESTS":
                    return "Terlalu banyak percobaan. Coba lagi nanti.";
                case "ERROR_OPERATION_NOT_ALLOWED":
                    return "Metode login email/password dinonaktifkan di Firebase Console";
                case "ERROR_NETWORK_REQUEST_FAILED":
                    return "Koneksi jaringan gagal. Periksa koneksi Anda.";
                default:
                    return exception.getMessage() != null
                            ? exception.getMessage() : "Terjadi kesalahan saat login";
            }
        }
        if (exception != null && exception.getMessage() != null) {
            return exception.getMessage();
        }
        return "Terjadi kesalahan yang tidak diketahui";
    }

    @NonNull
    @Override
    public String toString() {
        return "AuthRepositoryImpl{Firestore users/" + USERS_COLLECTION + "}";
    }
}
