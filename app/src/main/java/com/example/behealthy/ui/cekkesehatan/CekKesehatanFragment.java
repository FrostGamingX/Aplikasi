package com.example.behealthy.ui.cekkesehatan;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.behealthy.databinding.FragmentCekKesehatanBinding;
import com.example.behealthy.data.model.HealthCheck;
import com.example.behealthy.data.model.HealthCheck;
import com.example.behealthy.data.repository.HealthRepository;
import com.example.behealthy.data.repository.HealthRepositoryImpl;
import com.google.firebase.auth.FirebaseAuth;

public class CekKesehatanFragment extends Fragment {

    private FragmentCekKesehatanBinding binding;
    private FirebaseAuth mAuth;
    private HealthRepository healthRepository;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCekKesehatanBinding.inflate(inflater, container, false);
        
        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        healthRepository = new HealthRepositoryImpl();
        
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnHitung.setOnClickListener(v -> hitungBMI());
    }


    private void hitungBMI() {
        String beratStr = binding.etBerat.getText().toString().trim();
        String tinggiStr = binding.etTinggi.getText().toString().trim();

        if (beratStr.isEmpty() || tinggiStr.isEmpty()) {
            Toast.makeText(requireContext(), "Isi berat dan tinggi badan", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double berat = Double.parseDouble(beratStr);
            double tinggiCm = Double.parseDouble(tinggiStr);
            double tinggiM = tinggiCm / 100.0;

            double bmi = berat / (tinggiM * tinggiM);

            String kategori;
            String saran;

            if (bmi < 18.5) {
                kategori = "Kurus (Underweight)";
                saran = "Tambah asupan kalori sehat, konsultasikan ke ahli gizi jika perlu.";
            } else if (bmi < 25) {
                kategori = "Normal";
                saran = "Pertahankan pola makan dan olahraga teratur.";
            } else if (bmi < 30) {
                kategori = "Gemuk (Overweight)";
                saran = "Kurangi makanan tinggi kalori, tingkatkan aktivitas fisik.";
            } else {
                kategori = "Obesitas";
                saran = "Segera konsultasi dokter untuk program penurunan berat badan.";
            }

            binding.tvHasilBmi.setText(String.format("BMI: %.1f", bmi));
            binding.tvKategori.setText("Kategori: " + kategori);
            binding.tvSaran.setText("Saran:\n" + saran);

            // Simpan hasil ke Firestore
            simpanHasilBMI(berat, tinggiCm, bmi, kategori, saran);

        } catch (NumberFormatException e) {

            Toast.makeText(requireContext(), "Masukkan angka yang valid", Toast.LENGTH_SHORT).show();
        }
    }

    private void simpanHasilBMI(double berat, double tinggi, double bmi, String kategori, String saran) {
        if (mAuth.getCurrentUser() == null) {
            return;
        }
        
        String userId = mAuth.getCurrentUser().getUid();
        
        HealthCheck healthCheck = new HealthCheck(
                userId,
                berat,
                tinggi,
                bmi,
                kategori,
                saran,
                System.currentTimeMillis()
        );
        
        healthRepository.saveHealthCheck(healthCheck, new HealthRepository.HealthCheckCallback() {
            @Override
            public void onSuccess(HealthCheck result) {
                android.widget.Toast.makeText(requireContext(), "Hasil BMI disimpan", android.widget.Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String errorMessage) {
                // Silent fail - don't bother the user
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
