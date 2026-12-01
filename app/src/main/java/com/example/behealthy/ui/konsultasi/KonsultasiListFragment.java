package com.example.behealthy.ui.konsultasi;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.behealthy.R;
import com.example.behealthy.databinding.FragmentKonsultasiListBinding;
import com.example.behealthy.ui.konsultasi.adapter.DoctorListAdapter;
import com.example.behealthy.ui.konsultasi.model.Doctor;

import java.util.ArrayList;
import java.util.List;

public class KonsultasiListFragment extends Fragment implements DoctorListAdapter.OnDoctorClickListener {

    private FragmentKonsultasiListBinding binding;
    private DoctorListAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentKonsultasiListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.toolbar.setNavigationOnClickListener(v -> requireActivity().onBackPressed());

        adapter = new DoctorListAdapter(this);
        binding.rvDoctors.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDoctors.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        binding.rvDoctors.setAdapter(adapter);

        loadDoctors();
    }

    private void loadDoctors() {
        // nanti bisa ambil dari Firestore / API
        List<Doctor> doctors = new ArrayList<>();
        doctors.add(new Doctor("d1", "dr. Andi Wijaya, Sp.PD", "Spesialis Penyakit Dalam", "https://randomuser.me/api/portraits/men/32.jpg"));
        doctors.add(new Doctor("d2", "dr. Siti Rahayu, Sp.KJ", "Spesialis Kesehatan Jiwa", "https://randomuser.me/api/portraits/women/44.jpg"));
        doctors.add(new Doctor("d3", "dr. Budi Santoso, Sp.OG", "Spesialis Kandungan & Kebidanan", "https://randomuser.me/api/portraits/men/65.jpg"));
        doctors.add(new Doctor("d4", "dr. Rina Melati, Sp.A", "Spesialis Anak", "https://randomuser.me/api/portraits/women/68.jpg"));

        adapter.setDoctors(doctors);

        binding.tvEmpty.setVisibility(doctors.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDoctorClick(Doctor doctor) {
        Bundle args = new Bundle();
        args.putString("doctor_id", doctor.getId());
        args.putString("doctor_name", doctor.getName());
        args.putString("doctor_specialty", doctor.getSpecialty());
        args.putString("doctor_photo", doctor.getProfileImageUrl());

        NavHostFragment.findNavController(this)
                .navigate(R.id.action_konsultasiList_to_konsultasiChat, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}