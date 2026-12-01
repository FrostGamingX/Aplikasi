package com.example.behealthy.data.repository;

import com.example.behealthy.data.model.User;
import com.google.firebase.auth.FirebaseUser;

public interface AuthRepository {

    interface AuthCallback {
        void onSuccess(FirebaseUser user);
        void onFailure(String errorMessage);
    }

    interface UserProfileCallback {
        void onSuccess(User user);
        void onFailure(String errorMessage);
    }

    /**
     * Login dengan email dan password
     */
    void loginWithEmail(String email, String password, AuthCallback callback);

    /**
     * Register user baru
     */
    void registerWithEmail(String email, String password, AuthCallback callback);

    /**
     * Logout
     */
    void logout();

    /**
     * Cek apakah user sudah login
     */
    FirebaseUser getCurrentUser();

    /**
     * Simpan atau update profil user ke Firestore setelah register/login
     */
    void saveUserProfile(User user, AuthCallback callback);

    /**
     * Ambil data profil user dari Firestore
     */
    void getUserProfile(String uid, UserProfileCallback callback);
}