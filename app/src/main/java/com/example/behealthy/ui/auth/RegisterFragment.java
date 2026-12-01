package com.example.behealthy.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.behealthy.R;
import com.example.behealthy.data.model.User;
import com.example.behealthy.data.remote.EmailOtpService;
import com.example.behealthy.data.repository.AuthRepository;
import com.example.behealthy.data.repository.AuthRepositoryImpl;
import com.example.behealthy.databinding.FragmentRegisterBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

import androidx.navigation.fragment.NavHostFragment;

public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedState) {
        super.onViewCreated(view, savedState);

        binding.btnRegister.setOnClickListener(v -> register());

        binding.tvLogin.setOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_register_to_login));
    }

    private void register() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();
        String nama = binding.etNama.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty() || nama.isEmpty()) {
            Toast.makeText(requireContext(), "Lengkapi semua field", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(requireContext(), "Kata sandi minimal 6 karakter", Toast.LENGTH_SHORT).show();
            return;
        }

        if (containsWhitespace(password)) {
            binding.etPassword.setError("Kata sandi tidak boleh mengandung spasi");
            binding.etPassword.requestFocus();
            return;
        }

        if (!containsSpecialCharacter(password)) {
            binding.etPassword.setError("Tambahkan minimal satu karakter khusus, misalnya @");
            binding.etPassword.requestFocus();
            return;
        }

        // Verifikasi OTP email wajib aktif untuk registrasi pertama kali
        EmailOtpService otpService = new EmailOtpService();
        if (!otpService.isConfigured()) {
            Toast.makeText(requireContext(),
                    "Atur CAPTCHA_SERVER_URL ke alamat HTTPS server BeHealthy.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);

        otpService.sendOtp(email, new EmailOtpService.OtpCallback() {
            @Override
            public void onSuccess() {
                setLoading(false);
                Toast.makeText(requireContext(),
                        "Kode verifikasi dikirim ke " + email, Toast.LENGTH_SHORT).show();

                // 2) Bawa data + OTP ke halaman verifikasi lewat action
                //    action_register_to_otp (argumennya sudah dideklarasikan
                //    di nav_graph.xml, jadi Bundle ini akan cocok).
                android.os.Bundle args = new android.os.Bundle();
                args.putString("email", email);
                args.putString("password", password);
                args.putString("nama", nama);
                NavHostFragment.findNavController(RegisterFragment.this)
                        .navigate(R.id.action_register_to_otp, args);
            }

            @Override
            public void onFailure(String errorMessage, int retryAfterSeconds) {
                setLoading(false);
                Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean containsWhitespace(String value) {
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (Character.isWhitespace(character) || Character.isSpaceChar(character)) {
                return true;
            }
        }
        return false;
    }

    private boolean containsSpecialCharacter(String value) {
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (!Character.isLetterOrDigit(character) && !Character.isWhitespace(character)
                    && !Character.isSpaceChar(character)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Dipanggil OtpVerificationFragment SETELAH kode OTP benar:
     * baru di titik ini akun Firebase + profil Firestore dibuat.
     */
    public static void registerWithVerifiedEmail(String email, String password, String nama,
                                                 Runnable onSuccess,
                                                 java.util.function.Consumer<String> onFailure) {
        AuthRepository repository = new AuthRepositoryImpl();

        // 1) Buat akun di Firebase Authentication
        repository.registerWithEmail(email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(FirebaseUser user) {
                // Tandai email sebagai terverifikasi di profil Firebase
                UserProfileChangeRequest profileUpdate =
                        new UserProfileChangeRequest.Builder()
                                .setDisplayName(nama)
                                .build();
                user.updateProfile(profileUpdate);

                // 2) Simpan profil ke Firestore collection "users"
                User profile = new User();
                profile.setUid(user.getUid());
                profile.setEmail(user.getEmail());
                profile.setNamaLengkap(nama);
                profile.setCreatedAt(System.currentTimeMillis());

                repository.saveUserProfile(profile, new AuthRepository.AuthCallback() {
                    @Override
                    public void onSuccess(FirebaseUser result) {
                        onSuccess.run();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        onFailure.accept("Akun dibuat, tetapi profil gagal disimpan: "
                                + errorMessage);
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                onFailure.accept(errorMessage);
            }
        });
    }

    private void setLoading(boolean loading) {
        if (binding == null || !isAdded()) {
            return;
        }
        binding.progressRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRegister.setEnabled(!loading);
    }

    private void navigateToHome() {
        if (!isAdded() || binding == null) {
            return;
        }
        NavHostFragment.findNavController(this).navigate(R.id.action_register_to_home);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
