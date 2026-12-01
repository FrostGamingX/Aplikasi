package com.example.behealthy.ui.auth;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.behealthy.R;
import com.example.behealthy.data.remote.EmailOtpService;
import com.example.behealthy.databinding.FragmentOtpVerificationBinding;

/**
 * Halaman verifikasi OTP 6 digit yang dikirim ke email user
 * saat registrasi pertama kali. Akun Firebase + profil Firestore
 * HANYA dibuat setelah kode yang diketik benar.
 */
public class OtpVerificationFragment extends Fragment {

    private static final long RESEND_COOLDOWN_MS = 60_000L; // 60 detik

    private FragmentOtpVerificationBinding binding;
    private EmailOtpService emailOtpService;

    // Data registrasi yang ditunggu verifikasi
    private String email;
    private String password;
    private String nama;

    private CountDownTimer resendTimer;
    private boolean resendCooldownActive;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedState) {
        binding = FragmentOtpVerificationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedState) {
        super.onViewCreated(view, savedState);

        // Ambil data yang dikirim RegisterFragment lewat Bundle
        android.os.Bundle args = getArguments();
        if (args != null) {
            email = args.getString("email");
            password = args.getString("password");
            nama = args.getString("nama");
        }

        emailOtpService = new EmailOtpService();

        binding.tvOtpInfo.setText(
                "Masukkan 6 digit kode yang kami kirim ke\n" + email);

        binding.btnVerifyOtp.setOnClickListener(v -> verifyOtp());
        binding.btnResendOtp.setOnClickListener(v -> resendOtp());

        startResendCooldown(RESEND_COOLDOWN_MS / 1000);
    }

    private void verifyOtp() {
        String input = binding.etOtp.getText() != null
                ? binding.etOtp.getText().toString().trim() : "";

        if (input.length() != 6) {
            Toast.makeText(requireContext(), "Masukkan kode OTP 6 digit",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        emailOtpService.verifyOtp(email, input, new EmailOtpService.OtpCallback() {
            @Override
            public void onSuccess() {
                if (!isAdded()) {
                    return;
                }
                RegisterFragment.registerWithVerifiedEmail(
                        email, password, nama,
                        () -> {
                            setLoading(false);
                            Toast.makeText(requireContext(), "Registrasi berhasil",
                                    Toast.LENGTH_SHORT).show();
                            NavHostFragment.findNavController(OtpVerificationFragment.this)
                                    .navigate(R.id.action_otp_to_home);
                        },
                        errorMessage -> {
                            setLoading(false);
                            Toast.makeText(requireContext(),
                                    "Registrasi gagal: " + errorMessage, Toast.LENGTH_LONG).show();
                        });
            }

            @Override
            public void onFailure(String errorMessage, int retryAfterSeconds) {
                setLoading(false);
                Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void resendOtp() {
        setLoading(true);
        emailOtpService.sendOtp(email, new EmailOtpService.OtpCallback() {
            @Override
            public void onSuccess() {
                setLoading(false);
                Toast.makeText(requireContext(), "Kode baru dikirim ke " + email,
                        Toast.LENGTH_SHORT).show();
                startResendCooldown(RESEND_COOLDOWN_MS / 1000);
            }

            @Override
            public void onFailure(String errorMessage, int retryAfterSeconds) {
                setLoading(false);
                if (retryAfterSeconds > 0) {
                    startResendCooldown(retryAfterSeconds);
                }
                Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void startResendCooldown(long seconds) {
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        resendCooldownActive = true;
        binding.btnResendOtp.setEnabled(false);
        resendTimer = new CountDownTimer(seconds * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                binding.tvResendInfo.setText(
                        "Kirim ulang dalam " + (millisUntilFinished / 1000) + " detik");
            }

            @Override
            public void onFinish() {
                resendCooldownActive = false;
                binding.btnResendOtp.setEnabled(true);
                binding.tvResendInfo.setText("");
            }
        }.start();
    }

    private void setLoading(boolean loading) {
        if (binding == null || !isAdded()) {
            return;
        }
        binding.progressOtp.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnVerifyOtp.setEnabled(!loading);
        binding.btnResendOtp.setEnabled(!loading && !resendCooldownActive);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        binding = null;
    }
}
