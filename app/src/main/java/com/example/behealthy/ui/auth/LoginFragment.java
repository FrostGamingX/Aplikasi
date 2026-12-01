package com.example.behealthy.ui.auth;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.behealthy.BuildConfig;
import com.example.behealthy.R;
import com.example.behealthy.data.model.User;
import com.example.behealthy.data.repository.AuthRepository;
import com.example.behealthy.data.repository.AuthRepositoryImpl;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LoginFragment extends Fragment {

    private static final String TAG = "LoginFragment";
    private static final int RC_SIGN_IN = 100;
    private static final String LOGIN_LIMIT_PREFS = "login_attempt_limits";
    private static final long LOGIN_INITIAL_DELAY_MS = 15_000L;
    private static final long LOGIN_MAX_DELAY_MS = 5 * 60_000L;

    private GoogleSignInClient googleSignInClient;
    private AuthRepository authRepository;
    private View btnGoogleLogin;
    private View btnLogin;
    private View progressBar;
    private View btnCaptchaVerify;
    private TextView captchaNotice;
    private AlertDialog captchaDialog;
    private WebView captchaWebView;
    private boolean captchaVerified;
    private boolean captchaCheckInProgress;
    private long captchaVerifiedAt;
    private String captchaServerUrl;

    private final OkHttpClient captchaHttpClient = new OkHttpClient();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedState) {
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedState) {
        super.onViewCreated(view, savedState);

        authRepository = new AuthRepositoryImpl();

        btnGoogleLogin = view.findViewById(R.id.btnGoogleLogin);
        btnLogin = view.findViewById(R.id.btnLogin);
        progressBar = view.findViewById(R.id.progress_login);
        btnCaptchaVerify = view.findViewById(R.id.btnCaptchaVerify);
        captchaNotice = view.findViewById(R.id.tvLoginCaptchaNotice);
        captchaServerUrl = BuildConfig.CAPTCHA_SERVER_URL.trim().replaceAll("/+$", "");
        if (isValidCaptchaServerUrl(captchaServerUrl)) {
            btnCaptchaVerify.setOnClickListener(v -> showCaptchaChallenge());
        } else {
            captchaNotice.setText("Atur CAPTCHA_SERVER_URL ke alamat HTTPS server BeHealthy.");
            btnCaptchaVerify.setEnabled(false);
        }

        // Set up Google Sign-In (meminta idToken agar bisa dipakai Firebase Auth)
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(requireActivity(), gso);

        btnGoogleLogin.setOnClickListener(v -> handleGoogleLogin());
        btnLogin.setOnClickListener(v -> handleEmailLogin());

        View tvRegister = view.findViewById(R.id.tvRegister);
        if (tvRegister != null) {
            tvRegister.setOnClickListener(v ->
                    NavHostFragment.findNavController(this).navigate(R.id.action_login_to_register));
        }

        // Kalau user sudah login sebelumnya, langsung ke Home
        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        if (current != null) {
            navigateToHome();
        }
    }

    // ------------------------------------------------------------------
    // Login dengan Email / Password
    // ------------------------------------------------------------------
    private void handleEmailLogin() {
        if (!isLoginAllowed()) {
            return;
        }
        if (!hasValidCaptchaVerification()) {
            captchaVerified = false;
            updateCaptchaButtons();
            Toast.makeText(getContext(), "Verifikasi CAPTCHA terlebih dahulu", Toast.LENGTH_SHORT).show();
            return;
        }
        String email = text(R.id.etEmail);
        String password = text(R.id.etPassword);

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(getContext(), "Lengkapi email dan kata sandi", Toast.LENGTH_SHORT).show();
            return;
        }

        captchaVerified = false;
        setLoading(true);
        authRepository.loginWithEmail(email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(FirebaseUser user) {
                setLoading(false);
                clearLoginFailures();
                Toast.makeText(getContext(), "Login berhasil", Toast.LENGTH_SHORT).show();
                saveUserInfo(user.getEmail(), user.getDisplayName());
                navigateToHome();
            }

            @Override
            public void onFailure(String errorMessage) {
                setLoading(false);
                long delaySeconds = recordLoginFailure();
                Toast.makeText(getContext(), "Login gagal: " + errorMessage
                        + "\nCoba lagi dalam " + delaySeconds + " detik.", Toast.LENGTH_LONG).show();
            }
        });
    }

    // ------------------------------------------------------------------
    // Login dengan Google -> diteruskan ke Firebase Auth
    // ------------------------------------------------------------------
    private void handleGoogleLogin() {
        if (!isLoginAllowed()) {
            return;
        }
        if (!hasValidCaptchaVerification()) {
            captchaVerified = false;
            updateCaptchaButtons();
            Toast.makeText(getContext(), "Verifikasi CAPTCHA terlebih dahulu", Toast.LENGTH_SHORT).show();
            return;
        }
        captchaVerified = false;
        updateCaptchaButtons();
        Intent signInIntent = googleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    private boolean isValidCaptchaServerUrl(String value) {
        try {
            URI uri = URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null
                    && (uri.getRawPath() == null || uri.getRawPath().isEmpty()
                    || "/".equals(uri.getRawPath()))
                    && uri.getRawQuery() == null
                    && uri.getRawFragment() == null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private void showCaptchaChallenge() {
        if (!isAdded() || captchaDialog != null) {
            return;
        }

        captchaWebView = new WebView(requireContext());
        FrameLayout container = new FrameLayout(requireContext());
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding, padding, padding);
        container.addView(captchaWebView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (int) (300 * getResources().getDisplayMetrics().density)));

        WebSettings settings = captchaWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(captchaWebView, true);
        captchaWebView.addJavascriptInterface(new CaptchaBridge(), "BeHealthyCaptcha");
        captchaWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(@NonNull WebView view,
                                                   @NonNull WebResourceRequest request) {
                return !isCaptchaOrigin(request.getUrl());
            }
        });

        captchaDialog = new AlertDialog.Builder(requireContext())
                .setTitle("Pemeriksaan keamanan")
                .setView(container)
                .setNegativeButton("Batal", (dialog, which) -> dialog.dismiss())
                .create();
        captchaDialog.setOnDismissListener(dialog -> destroyCaptchaWebView());
        captchaDialog.show();
        captchaWebView.loadUrl(captchaServerUrl + "/captcha-mobile.html");
    }

    private boolean isCaptchaOrigin(Uri uri) {
        Uri base = Uri.parse(captchaServerUrl);
        return "https".equalsIgnoreCase(uri.getScheme())
                && base.getHost() != null
                && base.getHost().equalsIgnoreCase(uri.getHost())
                && base.getPort() == uri.getPort();
    }

    private void verifyCaptchaToken(String token) {
        if (captchaCheckInProgress) {
            return;
        }
        captchaCheckInProgress = true;
        new Thread(() -> {
            String errorMessage = null;
            try {
                JSONObject payload = new JSONObject().put("token", token);
                RequestBody requestBody = RequestBody.create(
                        payload.toString(),
                        MediaType.parse("application/json; charset=utf-8"));
                Request request = new Request.Builder()
                        .url(captchaServerUrl + "/api/captcha/verify")
                        .post(requestBody)
                        .build();

                try (Response response = captchaHttpClient.newCall(request).execute()) {
                    String responseBody = response.body() != null ? response.body().string() : "";
                    JSONObject result = new JSONObject(responseBody);
                    if (!response.isSuccessful() || !result.optBoolean("verified")) {
                        errorMessage = result.optString(
                                "error", "Pemeriksaan CAPTCHA gagal. Coba lagi.");
                    }
                }
            } catch (IOException | JSONException exception) {
                errorMessage = "Tidak dapat memverifikasi CAPTCHA. Periksa koneksi internet.";
                Log.e(TAG, "CAPTCHA verification request failed", exception);
            }

            String finalErrorMessage = errorMessage;
            androidx.fragment.app.FragmentActivity activity = getActivity();
            if (activity == null) {
                return;
            }
            activity.runOnUiThread(() -> {
                if (!isAdded()) {
                    return;
                }
                captchaCheckInProgress = false;
                if (finalErrorMessage == null) {
                    captchaVerified = true;
                    captchaVerifiedAt = SystemClock.elapsedRealtime();
                    captchaNotice.setText("Pemeriksaan keamanan berhasil.");
                    updateCaptchaButtons();
                    if (captchaDialog != null) {
                        captchaDialog.dismiss();
                    }
                } else {
                    Toast.makeText(requireContext(), finalErrorMessage, Toast.LENGTH_LONG).show();
                    if (captchaWebView != null) {
                        captchaWebView.evaluateJavascript(
                                "if (window.turnstileWidget) window.turnstile.reset(window.turnstileWidget);",
                                null);
                    }
                }
            });
        }).start();
    }

    private void updateCaptchaButtons() {
        boolean enabled = hasValidCaptchaVerification();
        if (btnLogin != null) {
            btnLogin.setEnabled(enabled);
        }
        if (btnGoogleLogin != null) {
            btnGoogleLogin.setEnabled(enabled);
        }
    }

    private boolean hasValidCaptchaVerification() {
        return captchaVerified
                && SystemClock.elapsedRealtime() - captchaVerifiedAt < 120_000L;
    }

    private void destroyCaptchaWebView() {
        if (captchaWebView != null) {
            captchaWebView.removeJavascriptInterface("BeHealthyCaptcha");
            captchaWebView.stopLoading();
            captchaWebView.destroy();
            captchaWebView = null;
        }
        captchaDialog = null;
    }

    private final class CaptchaBridge {
        @JavascriptInterface
        public void onToken(String token) {
            if (token == null || token.trim().isEmpty() || token.length() > 2048) {
                return;
            }
            verifyCaptchaToken(token.trim());
        }

        @JavascriptInterface
        public void onError(String message) {
            androidx.fragment.app.FragmentActivity activity = getActivity();
            if (activity == null) {
                return;
            }
            activity.runOnUiThread(() -> {
                if (isAdded() && captchaNotice != null) {
                    captchaNotice.setText(message);
                }
            });
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != RC_SIGN_IN) {
            return;
        }

        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
        try {
            GoogleSignInAccount account = task.getResult(ApiException.class);
            if (account == null) {
                Toast.makeText(getContext(), "Akun Google tidak ditemukan", Toast.LENGTH_SHORT).show();
                return;
            }

            String idToken = account.getIdToken();
            if (idToken == null) {
                Toast.makeText(getContext(),
                        "Gagal login Google: idToken kosong. Pastikan konfigurasi OAuth Android di Firebase Console.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            setLoading(true);

            // Kredensial Google -> Firebase Auth (supaya dapat UID untuk Firestore)
            FirebaseAuth.getInstance()
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .addOnCompleteListener(authTask -> {
                        if (!authTask.isSuccessful() || authTask.getResult() == null
                                || authTask.getResult().getUser() == null) {
                            setLoading(false);
                            long delaySeconds = recordLoginFailure();
                            String msg = authTask.getException() != null
                                    ? authTask.getException().getMessage() : "Tidak diketahui";
                            Toast.makeText(getContext(),
                                    "Login Google gagal: " + msg
                                            + "\n\nPastikan Android OAuth Client + SHA-1 sudah didaftarkan di Firebase Console."
                                            + "\nCoba lagi dalam " + delaySeconds + " detik.",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }

                        FirebaseUser user = authTask.getResult().getUser();
                        clearLoginFailures();
                        saveUserInfo(user.getEmail(), user.getDisplayName());
                        saveProfileToFirestore(user, account.getDisplayName());
                    });

        } catch (ApiException e) {
            setLoading(false);
            Log.e(TAG, "Google sign-in failed", e);
            Toast.makeText(getContext(), "Login Google gagal: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Simpan profil hasil login Google ke Firestore collection "users".
     */
    private void saveProfileToFirestore(FirebaseUser user, String displayName) {
        User profile = new User();
        profile.setUid(user.getUid());
        profile.setEmail(user.getEmail());
        profile.setNamaLengkap(displayName != null ? displayName : user.getEmail());
        profile.setFotoProfilUrl(user.getPhotoUrl() != null ? user.getPhotoUrl().toString() : "");
        profile.setCreatedAt(System.currentTimeMillis());

        authRepository.saveUserProfile(profile, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(FirebaseUser result) {
                setLoading(false);
                Toast.makeText(getContext(), "Login berhasil", Toast.LENGTH_SHORT).show();
                navigateToHome();
            }

            @Override
            public void onFailure(String errorMessage) {
                // Login tetap berhasil walau profil gagal disimpan
                setLoading(false);
                Log.w(TAG, "Gagal simpan profil: " + errorMessage);
                navigateToHome();
            }
        });
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------
    private String text(int id) {
        View view = getView();
        if (view == null) {
            return "";
        }
        android.widget.EditText et = view.findViewById(id);
        return et != null && et.getText() != null ? et.getText().toString().trim() : "";
    }

    private boolean isLoginAllowed() {
        if (!isAdded()) {
            return false;
        }
        SharedPreferences prefs = requireActivity()
                .getSharedPreferences(LOGIN_LIMIT_PREFS, Context.MODE_PRIVATE);
        long remainingMs = prefs.getLong("next_allowed_at", 0L) - System.currentTimeMillis();
        if (remainingMs <= 0) {
            return true;
        }
        showLoginCooldown((remainingMs + 999) / 1000);
        return false;
    }

    private long recordLoginFailure() {
        if (!isAdded()) {
            return 0L;
        }
        SharedPreferences prefs = requireActivity()
                .getSharedPreferences(LOGIN_LIMIT_PREFS, Context.MODE_PRIVATE);
        int failures = prefs.getInt("failure_count", 0) + 1;
        int exponent = Math.min(failures - 1, 5);
        long delayMs = Math.min(LOGIN_INITIAL_DELAY_MS * (1L << exponent), LOGIN_MAX_DELAY_MS);
        prefs.edit()
                .putInt("failure_count", failures)
                .putLong("next_allowed_at", System.currentTimeMillis() + delayMs)
                .apply();
        return delayMs / 1000;
    }

    private void clearLoginFailures() {
        if (isAdded()) {
            requireActivity().getSharedPreferences(LOGIN_LIMIT_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .remove("failure_count")
                    .remove("next_allowed_at")
                    .apply();
        }
    }

    private void showLoginCooldown(long seconds) {
        if (!isAdded() || seconds <= 0) {
            return;
        }
        Toast.makeText(requireContext(),
                "Terlalu banyak percobaan. Coba lagi dalam " + seconds + " detik.",
                Toast.LENGTH_LONG).show();
    }

    private void setLoading(boolean loading) {
        if (!isAdded()) {
            return;
        }
        if (btnLogin != null) {
            btnLogin.setEnabled(!loading && hasValidCaptchaVerification());
        }
        if (btnGoogleLogin != null) {
            btnGoogleLogin.setEnabled(!loading && hasValidCaptchaVerification());
        }
        if (btnCaptchaVerify != null) {
            btnCaptchaVerify.setEnabled(!loading && isValidCaptchaServerUrl(captchaServerUrl));
        }
        if (progressBar != null) {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    private void saveUserInfo(String email, String displayName) {
        if (!isAdded()) {
            return;
        }
        SharedPreferences prefs = requireActivity().getSharedPreferences("user_prefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("user_email", email != null ? email : "");
        editor.putString("user_name", displayName != null ? displayName : "");
        editor.apply();
    }

    private void navigateToHome() {
        if (!isAdded()) {
            return;
        }
        NavController navController = NavHostFragment.findNavController(this);
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == R.id.loginFragment) {
            navController.navigate(R.id.action_login_to_home);
        }
    }

    @Override
    public void onDestroyView() {
        if (captchaDialog != null) {
            AlertDialog dialog = captchaDialog;
            captchaDialog = null;
            dialog.setOnDismissListener(null);
            dialog.dismiss();
        }
        destroyCaptchaWebView();
        super.onDestroyView();
    }
}
