package com.example.behealthy.ui.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.behealthy.R;
import com.example.behealthy.data.model.Article;
import com.example.behealthy.data.repository.HealthRepository;
import com.example.behealthy.data.repository.HealthRepositoryImpl;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

public class HomeViewModel extends ViewModel {

    private final MutableLiveData<List<Article>> articlesLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> greetingLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> lastBmiLiveData = new MutableLiveData<>();

    private final HealthRepository healthRepository = new HealthRepositoryImpl();
    private final FirebaseAuth mAuth = FirebaseAuth.getInstance();

    public HomeViewModel() {
        loadGreeting();
        loadDummyArticles();
        loadLastBmi(); // simulasi
    }

    public LiveData<List<Article>> getArticles() {
        return articlesLiveData;
    }

    public LiveData<String> getGreeting() {
        return greetingLiveData;
    }

    public LiveData<String> getLastBmi() {
        return lastBmiLiveData;
    }

    private void loadGreeting() {
        // nanti bisa ambil dari user profile (AuthRepository)
        greetingLiveData.setValue("Halo, Frost!");
    }

    private void loadLastBmi() {
        String userId = mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : null;
        if (userId == null) {
            lastBmiLiveData.setValue("—");
            return;
        }

        healthRepository.getLatestHealthCheck(userId, new HealthRepository.HealthCheckCallback() {
            @Override
            public void onSuccess(com.example.behealthy.data.model.HealthCheck result) {
                if (result != null) {
                    String bmiText = String.format("BMI %.1f - %s", result.getBmi(), result.getKategori());
                    lastBmiLiveData.postValue("BMI Terakhir: " + bmiText);
                } else {
                    lastBmiLiveData.postValue("—");
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                lastBmiLiveData.postValue("—");
            }
        });
    }

    private void loadDummyArticles() {
        List<Article> list = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            Article a = new Article();
            a.setTitle("Tips Kesehatan Minggu Ini " + i);
            a.setSourceName("Health Portal");
            a.setUrlToImage("https://picsum.photos/300/180?random=" + i);
            list.add(a);
        }
        articlesLiveData.setValue(list);
    }

    // Method ini nanti dipanggil dari Repository setelah fetch data nyata
    public void updateArticles(List<Article> newArticles) {
        articlesLiveData.setValue(newArticles);
    }
}