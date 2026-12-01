package com.example.behealthy.ui.booking;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.behealthy.BuildConfig;
import com.example.behealthy.R;
import com.example.behealthy.data.model.Booking;
import com.example.behealthy.data.repository.BookingRepository;
import com.example.behealthy.data.repository.BookingRepositoryImpl;
import com.example.behealthy.data.service.PaymentService;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.midtrans.sdk.uikit.SdkUIFlowBuilder;
import com.midtrans.sdk.corekit.models.snap.TransactionResult;
import com.example.behealthy.databinding.FragmentBookingBinding;

import androidx.lifecycle.ViewModelProvider;

import android.widget.AdapterView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;

import com.example.behealthy.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BookingFragment extends Fragment {

    private static final int RC_MIDTRANS_PAYMENT = 9001;
    private static final List<String> DEFAULT_LOCATIONS = Arrays.asList(
            "Puskesmas Mampang",
            "RSUD Tarakan",
            "RSCM",
            "Puskesmas Tebet"
    );

    private FragmentBookingBinding binding;
    /** Booking yang sedang menunggu pembayaran Midtrans selesai. */
    private Booking pendingBooking;
    private Calendar calendar;
    private SimpleDateFormat dateFormat;
    private BookingRepository bookingRepository;
    private BookingViewModel viewModel;
    private ArrayAdapter<String> locationAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBookingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize ViewModel & Repository
        viewModel = new ViewModelProvider(this).get(BookingViewModel.class);
        bookingRepository = new BookingRepositoryImpl();

        // Initialize date format
        dateFormat = new SimpleDateFormat("dd/MM/yyyy", new Locale("id", "ID"));
        calendar = Calendar.getInstance();

        // Set initial date
        binding.etTanggal.setText(dateFormat.format(calendar.getTime()));

        // Date picker click listener
        binding.etTanggal.setOnClickListener(v -> showDatePicker());

        // Keep existing locations available while loading admin-managed locations.
        locationAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, new ArrayList<>(DEFAULT_LOCATIONS));
        locationAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerLokasi.setAdapter(locationAdapter);
        loadAdminLocations();

        // Age category spinner
        String[] umurKategoriArray = {"Anak-anak", "Remaja-Dewasa", "Lansia"};
        ArrayAdapter<String> umurAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, umurKategoriArray);
        umurAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerUmur.setAdapter(umurAdapter);

        // Observe price changes
        viewModel.getCurrentHarga().observe(getViewLifecycleOwner(), harga -> {
            if (harga != null && harga > 0) {
                String hargaText = "Rp " + String.format("%,.0f", harga);
                binding.tvHarga.setText("Harga: " + hargaText);
                binding.btnBooking.setText("Bayar " + hargaText);
            }
        });

        // Age spinner listener
        binding.spinnerUmur.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedUmur = parent.getItemAtPosition(position).toString();
                viewModel.calculateHarga(selectedUmur);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Payment booking button
        binding.btnBooking.setOnClickListener(v -> {
            String nama = binding.etNama.getText().toString().trim();
            String tanggal = binding.etTanggal.getText().toString().trim();
            Object selectedLocation = binding.spinnerLokasi.getSelectedItem();
            Object selectedAgeCategory = binding.spinnerUmur.getSelectedItem();
            if (selectedLocation == null || selectedAgeCategory == null) {
                Toast.makeText(requireContext(),
                        "Lokasi atau kategori umur belum tersedia. Coba muat ulang halaman.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            String lokasiDipilih = selectedLocation.toString();
            String umurKategori = selectedAgeCategory.toString();
            String deskripsi = binding.etDeskripsi.getText().toString().trim();

            if (nama.isEmpty()) {
                binding.etNama.setError("Nama lengkap harus diisi");
                binding.etNama.requestFocus();
                return;
            }

            if (viewModel.getCurrentHarga().getValue() == null || viewModel.getCurrentHarga().getValue() == 0) {
                Toast.makeText(requireContext(), "Pilih kategori umur terlebih dahulu", Toast.LENGTH_SHORT).show();
                return;
            }

            // Get current user ID
            String userId = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null
                    ? com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid()
                    : null;

            if (userId == null) {
                Toast.makeText(requireContext(), "Anda harus login terlebih dahulu", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create booking object
            Booking booking = new Booking();
            booking.setUserId(userId);
            booking.setNamaLengkap(nama);
            booking.setTanggal(tanggal);
            booking.setLokasi(lokasiDipilih);
            booking.setDeskripsi(deskripsi);
            booking.setJenisPemeriksaan("Cek Kesehatan Umum");
            booking.setUmurKategori(umurKategori);
            booking.setTimestamp(System.currentTimeMillis());

            // Start payment flow: minta snap token ke Midtrans (sandbox).
            // Booking DISIMPAN DULU ke Firestore (status payment_pending)
            // SEBELUM UI Midtrans terbuka, supaya data dijamin masuk histori
            // apapun hasil pembayarannya (sukses/pending/batal).
            viewModel.preparePayment(booking, new BookingViewModel.MidtransTokenCallback() {
                @Override
                public void onTokenReady(String snapToken, String orderId, Booking bookingData) {
                    if (!isAdded()) return;

                    // Simpan booking yang menunggu pembayaran, dipakai lagi
                    // di callback hasil transaksi Midtrans
                    pendingBooking = bookingData;

                    bookingRepository.createBooking(bookingData, new BookingRepository.BookingCallback() {
                        @Override
                        public void onSuccess(Booking savedBooking) {
                            if (!isAdded()) return;
                            // ID Firestore dari dokumen yang tersimpan
                            pendingBooking.setBookingId(savedBooking.getBookingId());

                            // Buka halaman pembayaran Midtrans UI Kit (legacy API).
                            // Hasil transaksi dikirim lewat setTransactionFinishedCallback.
                            SdkUIFlowBuilder.init()
                                    .setContext(requireActivity())
                                    .setClientKey(BuildConfig.MIDTRANS_CLIENT_KEY)
                                    .setMerchantBaseUrl("https://example.com/") // dummy ok di sandbox
                                    .enableLog(true)
                                    .setTransactionFinishedCallback(result ->
                                            handlePaymentResult(result))
                                    .buildSDK()
                                    .startPaymentUiFlow(requireActivity(), snapToken);
                        }

                        @Override
                        public void onFailure(String errorMessage) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(),
                                    "Gagal menyimpan booking: " + errorMessage,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }

                @Override
                public void onTokenError(String error) {
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(), "❌ Payment Error: " + error,
                            Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void loadAdminLocations() {
        FirebaseFirestore.getInstance()
                .collection("hospitals")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!isAdded() || binding == null) return;

                    Set<String> existingNames = new HashSet<>();
                    for (String location : DEFAULT_LOCATIONS) {
                        existingNames.add(location.trim().toLowerCase(Locale.ROOT));
                    }

                    List<String> addedLocations = new ArrayList<>();
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        String name = document.getString("name");
                        if (name == null || name.trim().isEmpty()) continue;

                        String normalizedName = name.trim().toLowerCase(Locale.ROOT);
                        if (existingNames.add(normalizedName)) {
                            addedLocations.add(name.trim());
                        }
                    }

                    if (!addedLocations.isEmpty()) {
                        locationAdapter.addAll(addedLocations);
                        locationAdapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(error -> {
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(),
                            "Gagal memuat rumah sakit dari admin: " + error.getLocalizedMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    /**
     * Callback hasil transaksi dari UI Midtrans.
     * Status dari callback UI Kit bisa tidak sinkron (contoh: kartu sandbox
     * masih "pending" walau user melihat "pembayaran berhasil"), jadi status
     * selalu diverifikasi ulang ke API Midtrans sebelum update Firestore.
     */
    private void handlePaymentResult(
            com.midtrans.sdk.corekit.models.snap.TransactionResult result) {
        Booking booking = pendingBooking;
        if (booking == null || booking.getBookingId() == null
                || booking.getOrderId() == null) {
            Toast.makeText(requireContext(), "Data booking tidak ditemukan",
                    Toast.LENGTH_LONG).show();
            return;
        }

        boolean canceledByUser = result != null && result.isTransactionCanceled();

        new PaymentService().checkTransactionStatus(booking.getOrderId(),
                new PaymentService.TransactionStatusCallback() {
                    @Override
                    public void onStatus(String txStatus, String fraudStatus) {
                        // Midtrans API: settlement/capture/pending/expire/cancel/deny/failure
                        String paymentStatus;
                        String bookingStatus;
                        if (canceledByUser) {
                            paymentStatus = "failed";
                            bookingStatus = "cancelled";
                        } else if ("settlement".equals(txStatus)
                                || "capture".equals(txStatus)) {
                            // Pembayaran berhasil -> MENUNGGU KONFIRMASI ADMIN
                            // (web admin nanti yang mengubah jadi "dikonfirmasi")
                            paymentStatus = "paid";
                            bookingStatus = "menunggu";
                        } else if ("pending".equals(txStatus)) {
                            // Kartu sandbox bisa masih pending - webhook akan
                            // meng-upgrade ke paid begitu settlement masuk
                            paymentStatus = "pending";
                            bookingStatus = "payment_pending";
                        } else {
                            paymentStatus = "failed";
                            bookingStatus = "cancelled";
                        }

                        applyAndOpenStruk(booking, paymentStatus, bookingStatus);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        // Gagal cek status -> tetap tampilkan struk, webhook
                        // akan memperbaiki status di belakang layar
                        Toast.makeText(requireContext(),
                                "Gagal cek status: " + errorMessage,
                                Toast.LENGTH_LONG).show();
                        applyAndOpenStruk(booking, "pending", "payment_pending");
                    }
                });
    }

    /**
     * Terapkan status ke booking, update Firestore, lalu buka struk.
     */
    private void applyAndOpenStruk(Booking booking, String paymentStatus, String bookingStatus) {
        booking.setPaymentStatus(paymentStatus);
        booking.setStatus(bookingStatus);
        if ("paid".equals(paymentStatus)) {
            booking.setPaymentTimestamp(System.currentTimeMillis());
        }

        bookingRepository.updateBooking(booking, new BookingRepository.BookingCallback() {
            @Override
            public void onSuccess(Booking updated) {
                requireActivity().runOnUiThread(() -> {
                    if ("paid".equals(paymentStatus)) {
                        Toast.makeText(requireContext(), "Pembayaran berhasil",
                                Toast.LENGTH_SHORT).show();
                    }
                    // Langsung buka struk booking terbaru
                    openStruk(updated.getBookingId());
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(),
                            "Gagal update status pembayaran: " + errorMessage,
                            Toast.LENGTH_LONG).show();
                    if (booking.getBookingId() != null) {
                        openStruk(booking.getBookingId());
                    }
                });
            }
        });
    }

    /** Navigasi ke halaman struk untuk bookingId tertentu. */
    private void openStruk(String bookingId) {
        if (!isAdded() || bookingId == null) return;
        android.os.Bundle args = new android.os.Bundle();
        args.putString("bookingId", bookingId);
        NavHostFragment.findNavController(this).navigate(R.id.strukFragment, args);
    }

    private void showDatePicker() {
        Calendar firstAllowedDate = Calendar.getInstance();
        firstAllowedDate.set(Calendar.HOUR_OF_DAY, 0);
        firstAllowedDate.set(Calendar.MINUTE, 0);
        firstAllowedDate.set(Calendar.SECOND, 0);
        firstAllowedDate.set(Calendar.MILLISECOND, 0);

        Calendar lastAllowedDate = (Calendar) firstAllowedDate.clone();
        lastAllowedDate.add(Calendar.MONTH, 1);

        if (calendar.before(firstAllowedDate)) {
            calendar = (Calendar) firstAllowedDate.clone();
        } else if (calendar.after(lastAllowedDate)) {
            calendar = (Calendar) lastAllowedDate.clone();
        }

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, dayOfMonth) -> {
                    Calendar selectedDate = (Calendar) firstAllowedDate.clone();
                    selectedDate.set(year, month, dayOfMonth);
                    calendar = selectedDate;
                    binding.etTanggal.setText(dateFormat.format(selectedDate.getTime()));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        datePickerDialog.getDatePicker().setMinDate(firstAllowedDate.getTimeInMillis());
        datePickerDialog.getDatePicker().setMaxDate(lastAllowedDate.getTimeInMillis());

        datePickerDialog.show();
    }

    private void navigateToHome() {
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_booking_to_home);
    }

    private void showDigitalStruk(Booking booking) {
        // Format dates
        SimpleDateFormat sdfDate = new SimpleDateFormat("dd/MM/yyyy", new Locale("id", "ID"));
        SimpleDateFormat sdfTime = new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("id", "ID"));
        
        String tanggalPendaftaran = sdfTime.format(new java.util.Date(booking.getTimestamp()));
        String tanggalCek = booking.getTanggal();
        String hargaFormat = "Rp " + String.format("%,.0f", booking.getHarga());
        
        String strukText = "🩺 STRUK DIGITAL CEK KESEHATAN BEHEALTHY 🩺\n" +
                "═══════════════════════════════════════\n\n" +
                "📋 DETAIL PENDAFTARAN\n" +
                "Nama Lengkap     : " + booking.getNamaLengkap() + "\n" +
                "Tanggal Daftar   : " + tanggalPendaftaran + "\n" +
                "Tanggal Cek      : " + tanggalCek + "\n" +
                "Lokasi           : " + booking.getLokasi() + "\n" +
                "Kategori Umur    : " + booking.getUmurKategori() + "\n" +
                "Keluhan          : " + (booking.getDeskripsi().isEmpty() ? "Tidak ada" : booking.getDeskripsi()) + "\n\n" +
                "💰 PEMBAYARAN\n" +
                "Harga Booking    : " + hargaFormat + "\n" +
                "Status Pembayaran: PAID ✅\n" +
                "Waktu Bayar      : " + sdfTime.format(new java.util.Date(booking.getPaymentTimestamp())) + "\n\n" +
                "═══════════════════════════════════════\n" +
                "Terima kasih telah menggunakan Behealthy!\n" +
                "Simpan struk ini untuk keperluan cek kesehatan.";

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Struk Digital Booking");

        // Create scrollable text view
        android.widget.ScrollView scrollView = new android.widget.ScrollView(requireContext());
        android.widget.TextView textView = new android.widget.TextView(requireContext());
        textView.setText(strukText);
        textView.setTextSize(14);
        textView.setPadding(48, 32, 48, 32);
        textView.setTypeface(android.graphics.Typeface.MONOSPACE);
        textView.setMovementMethod(new android.text.method.ScrollingMovementMethod());
        scrollView.addView(textView);

        builder.setView(scrollView);

        builder.setPositiveButton("Tutup", (dialog, which) -> {
            navigateToHome();
        });

        builder.setNeutralButton("Share", (dialog, which) -> {
            // Copy to clipboard
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(requireContext().CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Struk Behealthy", strukText);
            clipboard.setPrimaryClip(clip);
            
            // Share intent
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, strukText);
            startActivity(Intent.createChooser(shareIntent, "Bagikan Struk"));
        });

        builder.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
