package com.example.behealthy.ui.kalender;

import android.os.Bundle;
import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.behealthy.R;
import com.example.behealthy.data.model.Booking;
import com.example.behealthy.data.repository.BookingRepository;
import com.example.behealthy.data.repository.BookingRepositoryImpl;
import com.google.firebase.auth.FirebaseAuth;


import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class KalenderFragment extends Fragment {

    private CalendarView calendarView;
    private TextView tvSelectedDate;
    private TextView tvBookingInfo;
    private BookingRepository bookingRepository;
    private List<Booking> bookings = new ArrayList<>();
    private FirebaseAuth mAuth;
    private Calendar selectedDate = Calendar.getInstance();


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_kalender, container, false);
        
        calendarView = view.findViewById(R.id.calendarView);
        tvSelectedDate = view.findViewById(R.id.tv_selected_date);
        tvBookingInfo = view.findViewById(R.id.tv_booking_info);
        
        bookingRepository = new BookingRepositoryImpl();
        mAuth = FirebaseAuth.getInstance();
        
        // Set date change listener
        calendarView.setOnDateChangeListener(new CalendarView.OnDateChangeListener() {
            @Override
            public void onSelectedDayChange(@NonNull CalendarView view, int year, int month, int dayOfMonth) {
                selectedDate.set(year, month, dayOfMonth, 0, 0, 0);
                selectedDate.set(Calendar.MILLISECOND, 0);
                showSelectedDateInfo();
            }
        });
        
        selectedDate.setTimeInMillis(calendarView.getDate());
        showSelectedDateInfo();
        
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isAdded() && calendarView != null && tvBookingInfo != null) {
            loadBookings();
        }
    }
    
    private void loadBookings() {
        if (!isAdded() || tvBookingInfo == null) return;
        if (mAuth.getCurrentUser() == null) {
            bookings = new ArrayList<>();
            tvBookingInfo.setText("Silakan masuk untuk melihat jadwal booking");
            tvBookingInfo.setVisibility(View.VISIBLE);
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        bookingRepository.getUserBookings(userId, new BookingRepository.BookingListCallback() {
            @Override
            public void onSuccess(List<Booking> bookingList) {
                Activity activity = getActivity();
                if (activity == null) return;
                activity.runOnUiThread(() -> {
                    if (!isAdded() || getView() == null || tvBookingInfo == null) return;
                    bookings = bookingList == null ? new ArrayList<>() : bookingList;
                    showSelectedDateInfo();
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                Activity activity = getActivity();
                if (activity == null) return;
                activity.runOnUiThread(() -> {
                    if (!isAdded() || getView() == null || tvBookingInfo == null) return;
                    tvBookingInfo.setText("Gagal memuat booking: " + errorMessage);
                    tvBookingInfo.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    
    private void showSelectedDateInfo() {
        SimpleDateFormat displayFormat = new SimpleDateFormat("dd MMMM yyyy", new Locale("id", "ID"));
        tvSelectedDate.setText(displayFormat.format(selectedDate.getTime()));
        checkBookingForDate(selectedDate.getTime());
    }
    
    private void checkBookingForDate(Date date) {
        String selectedDateKey = formatDateKey(date);
        List<Booking> bookingsForDate = new ArrayList<>();
        for (Booking booking : bookings) {
            if (booking != null && formatBookingDateKey(booking.getTanggal()).equals(selectedDateKey)) {
                bookingsForDate.add(booking);
            }
        }
        
        if (bookingsForDate.isEmpty()) {
            tvBookingInfo.setText("Tidak ada booking pada tanggal ini");
            tvBookingInfo.setVisibility(View.VISIBLE);
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append("Jadwal booking pada ")
                    .append(new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(date))
                    .append(":\n\n");
            for (Booking booking : bookingsForDate) {
                sb.append("• ").append(valueOrFallback(booking.getJenisPemeriksaan(), "Cek kesehatan")).append("\n");
                sb.append("  Lokasi: ").append(valueOrFallback(booking.getLokasi(), "Belum ditentukan")).append("\n");
                sb.append("  Status: ").append(valueOrFallback(booking.getStatus(), "Menunggu")).append("\n\n");
            }
            tvBookingInfo.setText(sb.toString());
            tvBookingInfo.setVisibility(View.VISIBLE);
        }
    }

    private String formatBookingDateKey(String value) {
        if (value == null || value.trim().isEmpty()) return "";
        String[] supportedFormats = {"dd/MM/yyyy", "d/M/yyyy", "yyyy-MM-dd"};
        for (String pattern : supportedFormats) {
            SimpleDateFormat parser = new SimpleDateFormat(pattern, Locale.ROOT);
            parser.setLenient(false);
            parser.setTimeZone(TimeZone.getDefault());
            try {
                Date parsedDate = parser.parse(value.trim());
                if (parsedDate != null) return formatDateKey(parsedDate);
            } catch (java.text.ParseException ignored) {
                // Try the next supported representation.
            }
        }
        return "";
    }

    private String formatDateKey(Date date) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        formatter.setTimeZone(TimeZone.getDefault());
        return formatter.format(date);
    }

    private String valueOrFallback(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    @Override
    public void onDestroyView() {
        calendarView = null;
        tvSelectedDate = null;
        tvBookingInfo = null;
        super.onDestroyView();
    }
}
