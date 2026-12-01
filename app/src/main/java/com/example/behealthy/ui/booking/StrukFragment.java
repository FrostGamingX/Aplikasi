package com.example.behealthy.ui.booking;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.behealthy.R;
import com.example.behealthy.data.model.Booking;
import com.example.behealthy.data.repository.BookingRepository;
import com.example.behealthy.data.repository.BookingRepositoryImpl;
import com.example.behealthy.databinding.FragmentStrukBinding;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

public class StrukFragment extends Fragment {

    private FragmentStrukBinding binding;
    private BookingRepository bookingRepository;
    private String bookingId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStrukBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookingRepository = new BookingRepositoryImpl();

        // Get bookingId from arguments
        if (getArguments() != null) {
            bookingId = getArguments().getString("bookingId");
            loadBookingData();
        } else {
            Toast.makeText(requireContext(), "Data booking tidak ditemukan", Toast.LENGTH_SHORT).show();
            navigateToHome();
        }

        // Button listeners
        binding.btnShareStruk.setOnClickListener(v -> shareStruk());
        binding.btnKembaliHome.setOnClickListener(v -> navigateToHome());
    }

    private void loadBookingData() {
        binding.progressBar.setVisibility(View.VISIBLE);
        bookingRepository.getBookingById(bookingId, new BookingRepository.BookingCallback() {
            @Override
            public void onSuccess(Booking booking) {
                binding.progressBar.setVisibility(View.GONE);
                displayStruk(booking);
            }

            @Override
            public void onFailure(String errorMessage) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Gagal memuat struk: " + errorMessage, Toast.LENGTH_LONG).show();
                navigateToHome();
            }
        });
    }

    private void displayStruk(Booking booking) {
        // Format dates
        SimpleDateFormat sdfDate = new SimpleDateFormat("dd/MM/yyyy", new Locale("id", "ID"));
        SimpleDateFormat sdfTime = new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("id", "ID"));

        String tanggalPendaftaran = sdfTime.format(new Date(booking.getTimestamp()));
        String tanggalCek = booking.getTanggal();
        String hargaFormat = "Rp " + String.format("%,.0f", booking.getHarga());
        String paymentTime = booking.getPaymentTimestamp() > 0 ?
            sdfTime.format(new Date(booking.getPaymentTimestamp())) : tanggalPendaftaran;

        // Update UI
        binding.tvNama.setText(booking.getNamaLengkap());
        binding.tvTanggalDaftar.setText(tanggalPendaftaran);
        binding.tvTanggalCek.setText(tanggalCek);
        binding.tvLokasi.setText(booking.getLokasi());
        binding.tvUmur.setText(booking.getUmurKategori());
        binding.tvKeluhan.setText(booking.getDeskripsi().isEmpty() ? "Tidak ada keluhan" : booking.getDeskripsi());
        binding.tvHarga.setText(hargaFormat);
        binding.tvPaymentStatus.setText(formatStatus(booking.getPaymentStatus()));
        binding.tvPaymentTime.setText(paymentTime);
        binding.tvBookingId.setText("ID: " + bookingId);

        showQrCode(createQrContent(booking));

        // Generate struk text for sharing
        generateStrukText(booking);
    }

    private void showQrCode(String content) {
        ImageView ivQr = binding.ivQr;
        if (content == null || content.isEmpty()) {
            ivQr.setVisibility(View.GONE);
            return;
        }

        Bitmap qrBitmap = generateQrBitmap(content, 512);
        if (qrBitmap != null) {
            ivQr.setImageBitmap(qrBitmap);
            ivQr.clearColorFilter();
            ivQr.setContentDescription("QR code detail booking " + bookingId);
            ivQr.setVisibility(View.VISIBLE);
        } else {
            ivQr.setVisibility(View.GONE);
        }
    }

    private String createQrContent(Booking booking) {
        String paymentStatus = formatStatus(booking.getPaymentStatus());
        String bookingStatus = formatStatus(booking.getStatus());
        String price = NumberFormat.getCurrencyInstance(new Locale("id", "ID"))
                .format(booking.getHarga());
        SimpleDateFormat dateTimeFormat =
                new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("id", "ID"));

        return "BEHEALTHY - DETAIL BOOKING\n"
                + "ID Booking: " + singleLine(bookingId) + "\n"
                + "Nama: " + singleLine(booking.getNamaLengkap()) + "\n"
                + "Tanggal daftar: " + dateTimeFormat.format(new Date(booking.getTimestamp())) + "\n"
                + "Tanggal pemeriksaan: " + singleLine(booking.getTanggal()) + "\n"
                + "Lokasi: " + singleLine(booking.getLokasi()) + "\n"
                + "Jenis pemeriksaan: " + singleLine(booking.getJenisPemeriksaan()) + "\n"
                + "Status booking: " + bookingStatus + "\n"
                + "Status pembayaran: " + paymentStatus + "\n"
                + (booking.getPaymentTimestamp() > 0
                ? "Waktu pembayaran: "
                + dateTimeFormat.format(new Date(booking.getPaymentTimestamp())) + "\n"
                : "")
                + "Total: " + price;
    }

    private String singleLine(String value) {
        return value == null ? "-" : value.replaceAll("[\\r\\n]+", " ").trim();
    }

    private String formatStatus(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "Tidak tersedia";
        }
        return value.trim().replace('_', ' ').toUpperCase(new Locale("id", "ID"));
    }

    /**
     * Generate bitmap QR code memakai ZXing.
     */
    private Bitmap generateQrBitmap(String content, int size) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, 1);           // margin tipis
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");

            BitMatrix matrix = new QRCodeWriter()
                    .encode(content, BarcodeFormat.QR_CODE, size, size, hints);

            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565);
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    bitmap.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return bitmap;
        } catch (WriterException e) {
            Toast.makeText(requireContext(),
                    "Gagal membuat QR code: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private void generateStrukText(Booking booking) {
        SimpleDateFormat sdfTime = new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("id", "ID"));
        String hargaFormat = "Rp " + String.format("%,.0f", booking.getHarga());
        String paymentTime = booking.getPaymentTimestamp() > 0 ? 
            sdfTime.format(new Date(booking.getPaymentTimestamp())) : sdfTime.format(new Date(booking.getTimestamp()));
        
        strukText = "🩺 STRUK DIGITAL CEK KESEHATAN BEHEALTHY 🩺\n" +
                "═══════════════════════════════════════\n\n" +
                "📋 DETAIL PENDAFTARAN\n" +
                "ID Booking       : " + bookingId + "\n" +
                "Nama Lengkap     : " + booking.getNamaLengkap() + "\n" +
                "Tanggal Daftar   : " + sdfTime.format(new Date(booking.getTimestamp())) + "\n" +
                "Tanggal Cek      : " + booking.getTanggal() + "\n" +
                "Lokasi           : " + booking.getLokasi() + "\n" +
                "Kategori Umur    : " + booking.getUmurKategori() + "\n" +
                "Keluhan          : " + (booking.getDeskripsi().isEmpty() ? "Tidak ada" : booking.getDeskripsi()) + "\n\n" +
                "💰 PEMBAYARAN\n" +
                "Harga Booking    : " + hargaFormat + "\n" +
                "Status Pembayaran: " + formatStatus(booking.getPaymentStatus()) + "\n" +
                "Waktu Bayar      : " + paymentTime + "\n\n" +
                "═══════════════════════════════════════\n" +
                "Terima kasih telah menggunakan Behealthy!\n" +
                "Simpan struk ini untuk keperluan cek kesehatan.\n\n" +
                "Booking ID: " + bookingId;
    }

    private String strukText;

    private void shareStruk() {
        if (strukText != null) {
            // Copy to clipboard
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Struk Behealthy", strukText);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(requireContext(), "Struk disalin ke clipboard", Toast.LENGTH_SHORT).show();
            
            // Share intent
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, strukText);
            startActivity(Intent.createChooser(shareIntent, "Bagikan Struk Digital"));
        }
    }

    private void navigateToHome() {
        NavHostFragment.findNavController(this).navigate(R.id.action_struk_to_home);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
