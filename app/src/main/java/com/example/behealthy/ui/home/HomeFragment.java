package com.example.behealthy.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.behealthy.R;
import com.example.behealthy.ui.home.HomeViewModel;
import com.example.behealthy.ui.home.adapter.ArticleHorizontalAdapter;

public class HomeFragment extends Fragment {

    private HomeViewModel homeViewModel;
    private RecyclerView rvArtikelHome;
    private ArticleHorizontalAdapter adapter;
    private TextView tvGreeting;
    private TextView tvLastBmi;
    private View btnCekKesehatan, btnBooking, btnHistori, btnKonsultasi;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NavController navController = NavHostFragment.findNavController(HomeFragment.this);

        homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        tvGreeting = view.findViewById(R.id.tv_greeting);
        tvLastBmi = view.findViewById(R.id.tv_last_bmi);
        rvArtikelHome = view.findViewById(R.id.rv_artikel_home);
        btnCekKesehatan = view.findViewById(R.id.btn_cek_kesehatan);
        btnBooking = view.findViewById(R.id.btn_booking);
        btnHistori = view.findViewById(R.id.btn_histori);
        btnKonsultasi = view.findViewById(R.id.btn_konsultasi);

        setupRecyclerView();
        setupActionButtons(navController);
        personalizeGreeting();
        
        // Observe latest BMI
        homeViewModel.getLastBmi().observe(getViewLifecycleOwner(), bmiText -> {
            if (tvLastBmi != null && bmiText != null) {
                tvLastBmi.setText(bmiText);
            }
        });
    }

    private void setupRecyclerView() {
        if (rvArtikelHome != null) {
            rvArtikelHome.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
            adapter = new ArticleHorizontalAdapter(new ArticleHorizontalAdapter.DiffCallback());
            rvArtikelHome.setAdapter(adapter);

            homeViewModel.getArticles().observe(getViewLifecycleOwner(), articles -> {
                if (articles != null && !articles.isEmpty()) {
                    adapter.submitList(articles);
                }
            });
        }
    }

    private void setupActionButtons(NavController navController) {
        if (btnCekKesehatan != null) {
            btnCekKesehatan.setOnClickListener(v -> {
                navController.navigate(R.id.action_home_to_cekKesehatan);
            });
        }
        if (btnBooking != null) {
            btnBooking.setOnClickListener(v -> {
                navController.navigate(R.id.action_home_to_booking);
            });
        }
        if (btnHistori != null) {
            btnHistori.setOnClickListener(v -> {
                navController.navigate(R.id.action_home_to_histori);
            });
        }
        if (btnKonsultasi != null) {
            btnKonsultasi.setOnClickListener(v -> {
                navController.navigate(R.id.action_home_to_konsultasiList);
            });
        }
    }

    private void personalizeGreeting() {
        if (tvGreeting != null) {
            tvGreeting.setText("Selamat Datang di BeHealthy!");
            // TODO: Personalize with user name from SharedPrefs or args
        }
    }
}
