package com.example.behealthy.ui.konsultasi;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.example.behealthy.R;
import com.example.behealthy.data.remote.AiChatService;
import com.example.behealthy.databinding.FragmentKonsultasiChatBinding;
import com.example.behealthy.ui.konsultasi.ChatAdapter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KonsultasiChatFragment extends Fragment {

    private FragmentKonsultasiChatBinding binding;
    private ChatAdapter chatAdapter;
    private final List<ChatMessage> messages = new ArrayList<>();
    private FirebaseFirestore db;
    private String chatId;
    private String doctorName = "Dokter AI";



    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentKonsultasiChatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Inisialisasi Firebase Firestore
        db = FirebaseFirestore.getInstance();


        // Setup back button
        binding.toolbarChat.setNavigationOnClickListener(v -> requireActivity().onBackPressed());

        // Ambil data dokter dari argument
        Bundle args = getArguments();
        if (args != null) {
            doctorName = args.getString("doctor_name", "Dokter AI");
            String specialty = args.getString("doctor_specialty", "Spesialis Umum (AI Simulasi)");
            String photoUrl = args.getString("doctor_photo", "");

            binding.tvDoctorName.setText(doctorName);
            binding.tvDoctorSpecialty.setText(specialty);

            if (!photoUrl.isEmpty()) {
                Glide.with(this)
                        .load(photoUrl)
                        .circleCrop()
                        .placeholder(R.drawable.ic_person_placeholder)
                        .into(binding.ivDoctorPhoto);
            }
        }

        // Setup RecyclerView chat
        chatAdapter = new ChatAdapter(messages);
        binding.rvChat.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvChat.setAdapter(chatAdapter);

        // Load chat history from Firestore
        loadChatHistory();

        // Tombol kirim
        binding.btnSend.setOnClickListener(v -> {
            String text = binding.etMessage.getText().toString().trim();
            if (text.isEmpty()) return;

            // Tambah pesan user
            ChatMessage userMsg = new ChatMessage(text, true);
            messages.add(userMsg);
            chatAdapter.notifyItemInserted(messages.size() - 1);
            binding.rvChat.scrollToPosition(messages.size() - 1);

            // Simpan pesan user ke Firestore
            saveMessageToFirestore(text, true);

            // Kosongkan input
            binding.etMessage.setText("");

            // Dapatkan balasan dari AI
            getAIDoctorReply(text);
        });
    }

    private void loadChatHistory() {
        // Riwayat chat hanya bisa diakses user yang sudah login
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            showWelcomeMessage();
            return;
        }
        String userId = currentUser.getUid();


        // Chat ID berdasarkan nama dokter
        chatId = "chat_" + doctorName.replaceAll("\\s+", "_").toLowerCase();

        // Load pesan dari Firestore
        db.collection("users")
                .document(userId)
                .collection("chat_history")
                .document(chatId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        // Clear existing messages and add loaded ones
                        messages.clear();
                        for (com.google.firebase.firestore.DocumentSnapshot doc : queryDocumentSnapshots) {
                            String content = doc.getString("content");
                            Boolean isUser = doc.getBoolean("isUser");
                            if (content != null && isUser != null) {
                                messages.add(new ChatMessage(content, isUser));
                            }
                        }
                        chatAdapter.notifyDataSetChanged();
                        binding.rvChat.scrollToPosition(messages.size() - 1);
                    } else {
                        // Jika tidak ada history, tampilkan pesan awal
                        messages.add(new ChatMessage("Selamat datang! Saya adalah AI simulasi dokter. Jawaban saya hanya untuk informasi umum, bukan diagnosis atau pengobatan resmi. Untuk keluhan kesehatan, konsultasikan dokter sungguhan. Apa yang bisa saya bantu hari ini?", false));
                        chatAdapter.notifyItemInserted(messages.size() - 1);
                    }
                })
                .addOnFailureListener(e -> {
                    // Jika gagal load, tampilkan pesan awal
                    messages.add(new ChatMessage("Selamat datang! Saya adalah AI simulasi dokter. Jawaban saya hanya untuk informasi umum, bukan diagnosis atau pengobatan resmi. Untuk keluhan kesehatan, konsultasikan dokter sungguhan. Apa yang bisa saya bantu hari ini?", false));
                    chatAdapter.notifyItemInserted(messages.size() - 1);
                });
    }

    private void saveMessageToFirestore(String content, boolean isUser) {
        // Hanya user yang sudah login yang boleh menyimpan riwayat chat
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            return;
        }
        String userId = currentUser.getUid();


        // Buat data pesan
        Map<String, Object> messageData = new HashMap<>();
        messageData.put("content", content);
        messageData.put("isUser", isUser);
        messageData.put("timestamp", System.currentTimeMillis());

        // Simpan ke Firestore
        db.collection("users")
                .document(userId)
                .collection("chat_history")
                .document(chatId)
                .collection("messages")
                .add(messageData)
                .addOnFailureListener(e -> {
                    // Gagal simpan, tidak apa-apa
                });
    }

    private void getAIDoctorReply(String userMessage) {
        // Tambah indikator loading (dokter mengetik)
        messages.add(new ChatMessage("Dokter sedang mengetik...", false));
        chatAdapter.notifyItemInserted(messages.size() - 1);
        binding.rvChat.scrollToPosition(messages.size() - 1);

        // Prompt system untuk membuat AI bertingkah seperti dokter hati-hati
        String systemPrompt = "Kamu adalah dokter umum berpengalaman di Indonesia. Jawab pertanyaan pasien dengan bahasa Indonesia yang sopan, jelas, dan hati-hati. " +
                "Jangan berikan diagnosis pasti, resep obat, atau saran medis spesifik tanpa pemeriksaan. Selalu tekankan untuk konsultasi dokter sungguhan jika gejala serius. " +
                "Jawab singkat tapi informatif.";

        // AiChatService mencoba Groq dulu, kalau gagal fallback ke Gemini
        // (2 API key dipakai bergantian sebagai cadangan).
        AiChatService.ask(systemPrompt, userMessage, new AiChatService.AiCallback() {
            @Override
            public void onSuccess(String reply) {
                if (getActivity() == null) return;

                requireActivity().runOnUiThread(() -> {
                    removeTypingIndicator();

                    messages.add(new ChatMessage(reply, false));
                    chatAdapter.notifyItemInserted(messages.size() - 1);
                    binding.rvChat.scrollToPosition(messages.size() - 1);

                    // Simpan respons AI ke Firestore
                    saveMessageToFirestore(reply, false);
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() == null) return;

                requireActivity().runOnUiThread(() -> {
                    removeTypingIndicator();

                    messages.add(new ChatMessage("Maaf, layanan AI sedang tidak tersedia. Coba lagi nanti.", false));
                    chatAdapter.notifyItemInserted(messages.size() - 1);
                    binding.rvChat.scrollToPosition(messages.size() - 1);
                });
            }
        });
    }

    /**
     * Hapus indikator "Dokter sedang mengetik..." dari daftar pesan.
     */
    private void removeTypingIndicator() {
        if (!messages.isEmpty()) {
            ChatMessage last = messages.get(messages.size() - 1);
            if (last != null && !last.isFromUser
                    && last.text != null
                    && last.text.contains("sedang mengetik")) {
                messages.remove(messages.size() - 1);
                chatAdapter.notifyItemRemoved(messages.size());
            }
        }
    }



    /**
     * Tampilkan pesan pembuka ketika belum ada riwayat chat.
     */
    private void showWelcomeMessage() {
        if (chatAdapter == null || binding == null || !isAdded()) {
            return;
        }
        messages.add(new ChatMessage(
                "Selamat datang! Saya adalah AI simulasi dokter. Jawaban saya hanya untuk informasi umum, "
                        + "bukan diagnosis atau pengobatan resmi. Untuk keluhan kesehatan, konsultasikan dokter sungguhan. "
                        + "Apa yang bisa saya bantu hari ini?", false));
        chatAdapter.notifyItemInserted(messages.size() - 1);
        binding.rvChat.scrollToPosition(messages.size() - 1);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}


