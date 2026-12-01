package com.example.behealthy.ui.histori;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.behealthy.data.model.HealthCheck;

import java.util.ArrayList;
import java.util.List;

public class HistoriViewModel extends ViewModel {

    private final MutableLiveData<List<HealthCheck>> historyList = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>();

    public LiveData<List<HealthCheck>> getHistory() {
        return historyList;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public void loadHistory() {
        isLoading.setValue(true);

        // Simulasi (nanti dari HealthRepository.getUserHealthChecks() + Booking)
        new android.os.Handler().postDelayed(() -> {
            List<HealthCheck> dummy = new ArrayList<>();
            for (int i = 1; i <= 5; i++) {
                HealthCheck h = new HealthCheck();
                h.setBmi(20.0 + i);
                h.setKategori(i % 2 == 0 ? "Normal" : "Gemuk");
                h.setTimestamp(System.currentTimeMillis() - (i * 86400000L)); // hari sebelumnya
                dummy.add(h);
            }
            historyList.setValue(dummy);
            isLoading.setValue(false);
        }, 1200);
    }
}