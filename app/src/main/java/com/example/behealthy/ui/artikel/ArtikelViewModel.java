package com.example.behealthy.ui.artikel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.behealthy.data.model.Article;

import java.util.ArrayList;
import java.util.List;

public class ArtikelViewModel extends ViewModel {

    private final MutableLiveData<List<Article>> articlesLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public LiveData<List<Article>> getArticles() {
        return articlesLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getError() {
        return errorMessage;
    }

    public void loadArticles() {
        isLoading.setValue(true);

        // Simulasi fetch data (nanti ganti dengan ArticleRepository.getHealthArticles())
        new android.os.Handler().postDelayed(() -> {
            List<Article> list = new ArrayList<>();
            for (int i = 1; i <= 10; i++) {
                Article a = new Article();
                a.setTitle("Berita Kesehatan Hari Ini " + i);
                a.setDescription("Deskripsi singkat artikel...");
                a.setSourceName("Sumber Resmi");
                a.setUrlToImage("https://picsum.photos/400/250?random=" + i);
                list.add(a);
            }
            articlesLiveData.setValue(list);
            isLoading.setValue(false);
        }, 1500);
    }
}