package com.example.behealthy.ui.cekkesehatan;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.behealthy.data.model.HealthCheck;

public class CekKesehatanViewModel extends ViewModel {

    private final MutableLiveData<HealthCheck> resultLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public LiveData<HealthCheck> getResult() {
        return resultLiveData;
    }

    public LiveData<String> getError() {
        return errorMessage;
    }

    public void calculateBMI(double beratKg, double tinggiCm) {
        if (beratKg <= 0 || tinggiCm <= 0) {
            errorMessage.setValue("Berat dan tinggi harus lebih dari 0");
            return;
        }

        double tinggiM = tinggiCm / 100.0;
        double bmi = beratKg / (tinggiM * tinggiM);

        String kategori;
        String saran;

        if (bmi < 18.5) {
            kategori = "Kurus";
            saran = "Perbanyak asupan nutrisi seimbang dan konsultasi ahli gizi.";
        } else if (bmi < 25) {
            kategori = "Normal";
            saran = "Pertahankan pola hidup sehat saat ini.";
        } else if (bmi < 30) {
            kategori = "Gemuk";
            saran = "Kurangi kalori harian dan tambah aktivitas fisik.";
        } else {
            kategori = "Obesitas";
            saran = "Segera konsultasi dokter untuk rencana penurunan berat badan.";
        }

        HealthCheck result = new HealthCheck();
        result.setBmi(bmi);
        result.setKategori(kategori);
        result.setSaran(saran);

        resultLiveData.setValue(result);

        // Nanti: simpan ke repository
        // healthRepository.saveHealthCheck(result, ...);
    }
}