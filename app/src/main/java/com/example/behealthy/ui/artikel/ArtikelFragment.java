package com.example.behealthy.ui.artikel;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.behealthy.BuildConfig;
import com.example.behealthy.data.model.Article;
import com.example.behealthy.data.repository.ArticleRepository;
import com.example.behealthy.data.repository.ArticleRepositoryImpl;
import com.example.behealthy.databinding.FragmentArtikelBinding;
import com.example.behealthy.ui.artikel.adapter.ArtikelAdapter;


public class ArtikelFragment extends Fragment {

    private FragmentArtikelBinding binding;
    private ArtikelAdapter adapter;
    private ArticleRepository articleRepository;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentArtikelBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new ArtikelAdapter();
        binding.rvArtikel.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvArtikel.setAdapter(adapter);

        // Initialize repository
        articleRepository = new ArticleRepositoryImpl();

        // Load articles from News API
        loadArticlesFromApi();
    }

    private void loadArticlesFromApi() {
        // Show loading
        binding.progressLoading.setVisibility(View.VISIBLE);
        binding.tvError.setVisibility(View.GONE);
        
        // Get API key from BuildConfig
        String apiKey = BuildConfig.NEWS_API_KEY;
        
        // Load health articles from News API (country: id = Indonesia, category: health)
        articleRepository.getHealthArticles(apiKey, "id", "health", new ArticleRepository.ArticleCallback() {
            @Override
            public void onSuccess(java.util.List<Article> articles) {
                if (!isAdded()) return; // Fragment is no longer attached to activity
                
                requireActivity().runOnUiThread(() -> {
                    if (binding == null) return; // View binding is null
                    binding.progressLoading.setVisibility(View.GONE);
                    if (articles != null && !articles.isEmpty()) {
                        adapter.setArticles(articles);
                    } else {
                        // Show empty message if no articles
                        binding.tvError.setText("Tidak ada artikel ditemukan");
                        binding.tvError.setVisibility(View.VISIBLE);
                        adapter.setArticles(new java.util.ArrayList<>());
                    }
                });
            }
            
            @Override
            public void onFailure(String errorMessage) {
                if (!isAdded()) return; // Fragment is no longer attached to activity
                
                requireActivity().runOnUiThread(() -> {
                    if (binding == null) return; // View binding is null
                    binding.progressLoading.setVisibility(View.GONE);
                    // Show error message
                    binding.tvError.setText("Error: " + errorMessage);
                    binding.tvError.setVisibility(View.VISIBLE);
                });
            }
        });

    }




    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
