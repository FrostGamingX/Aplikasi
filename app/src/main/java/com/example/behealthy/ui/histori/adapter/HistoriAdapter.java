package com.example.behealthy.ui.histori.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.behealthy.R;
import com.example.behealthy.data.model.Booking;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HistoriAdapter extends RecyclerView.Adapter<HistoriAdapter.ViewHolder> {

    private List<Booking> bookings = new ArrayList<>();
    private OnBookingActionListener listener;

public interface OnBookingActionListener {
    void onEditClick(Booking booking, int position);
    void onViewStrukClick(Booking booking, int position);
    void onDeleteClick(Booking booking, int position);
}

    public void setOnBookingActionListener(OnBookingActionListener listener) {
        this.listener = listener;
    }

    public void setBookings(List<Booking> bookings) {
        this.bookings = bookings != null ? bookings : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_histori, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Booking booking = bookings.get(position);
        
        // Use the selected date from the booking
        String tanggal = booking.getTanggal();
        
        holder.tvTanggal.setText("Tanggal: " + tanggal);

        holder.tvJenis.setText("Jenis: " + booking.getJenisPemeriksaan());
        holder.tvDetail.setText("Lokasi: " + booking.getLokasi() + "\nNama: " + booking.getNamaLengkap());
        
        // Tampilkan status dengan warna berbeda
        // paymentStatus = hasil pembayaran (paid/pending/failed)
        // status        = tahap booking (payment_pending/confirmed/completed/cancelled)
        String status = booking.getStatus();
        String paymentStatus = booking.getPaymentStatus();
        if ("paid".equalsIgnoreCase(paymentStatus)
                && ("payment_pending".equalsIgnoreCase(status)
                    || "pending".equalsIgnoreCase(status))) {
            // Pembayaran sudah berhasil tapi belum dikonfirmasi admin
            holder.tvStatus.setText("Status: Menunggu Konfirmasi");
            holder.tvStatus.setTextColor(0xFFFFA000); // Orange
        } else if ("pending".equalsIgnoreCase(status)
                || "payment_pending".equalsIgnoreCase(status)) {
            holder.tvStatus.setText("Status: Menunggu Pembayaran");
            holder.tvStatus.setTextColor(0xFFFFA000); // Orange
        } else if ("confirmed".equalsIgnoreCase(status)) {
            holder.tvStatus.setText("Status: Dikonfirmasi");
            holder.tvStatus.setTextColor(0xFF4CAF50); // Green
        } else if ("completed".equalsIgnoreCase(status)) {
            holder.tvStatus.setText("Status: Selesai");
            holder.tvStatus.setTextColor(0xFF2196F3); // Blue
        } else if ("cancelled".equalsIgnoreCase(status)) {
            holder.tvStatus.setText("Status: Dibatalkan");
            holder.tvStatus.setTextColor(0xFFF44336); // Red
        } else {
            holder.tvStatus.setText("Status: " + status);
            holder.tvStatus.setTextColor(0xFF757575); // Gray
        }

        // Set click listeners
        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditClick(booking, position);
            }
        });

        holder.btnViewStruk.setOnClickListener(v -> {
            if (listener != null) {
                listener.onViewStrukClick(booking, position);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteClick(booking, position);
            }
        });
    }

    public void updateBooking(int position, Booking updatedBooking) {
        if (position >= 0 && position < bookings.size()) {
            bookings.set(position, updatedBooking);
            notifyItemChanged(position);
        }
    }

    public void removeBooking(int position) {
        if (position >= 0 && position < bookings.size()) {
            bookings.remove(position);
            notifyItemRemoved(position);
        }
    }

    @Override
    public int getItemCount() {
        return bookings.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTanggal, tvJenis, tvDetail, tvStatus;
        View btnEdit, btnViewStruk, btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTanggal = itemView.findViewById(R.id.tv_tanggal);
            tvJenis = itemView.findViewById(R.id.tv_jenis);
            tvDetail = itemView.findViewById(R.id.tv_detail);
            tvStatus = itemView.findViewById(R.id.tv_status);
            btnEdit = itemView.findViewById(R.id.btn_edit);
            btnViewStruk = itemView.findViewById(R.id.btn_view_struk);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}
