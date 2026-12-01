package com.example.behealthy.ui.histori;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.behealthy.data.model.Booking;
import com.example.behealthy.data.repository.BookingRepository;
import com.example.behealthy.data.repository.BookingRepositoryImpl;
import com.example.behealthy.R;
import com.example.behealthy.databinding.FragmentHistoriBinding;
import com.example.behealthy.ui.histori.adapter.HistoriAdapter;

import androidx.navigation.fragment.NavHostFragment;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;


public class HistoriFragment extends Fragment implements HistoriAdapter.OnBookingActionListener {

    private FragmentHistoriBinding binding;
    private HistoriAdapter adapter;
    private BookingRepository bookingRepository;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", new Locale("id", "ID"));


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHistoriBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize repository
        bookingRepository = new BookingRepositoryImpl();

        // Setup RecyclerView
        adapter = new HistoriAdapter();
        adapter.setOnBookingActionListener(this);
        binding.rvHistori.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistori.setAdapter(adapter);


        // Load booking data
        loadBookings();
    }

    private void loadBookings() {
        // Get current user ID
        String userId = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null 
                ? com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid() 
                : null;

        if (userId == null) {
            showEmptyState("Anda harus login terlebih dahulu");
            return;
        }

        // Show loading
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.tvEmpty.setVisibility(View.GONE);

        // Load bookings from Firestore
        bookingRepository.getUserBookings(userId, new BookingRepository.BookingListCallback() {
            @Override
            public void onSuccess(List<Booking> bookings) {
                requireActivity().runOnUiThread(() -> {
                    binding.progressBar.setVisibility(View.GONE);
                    
                    if (bookings != null && !bookings.isEmpty()) {
                        // Show bookings
                        adapter.setBookings(bookings);
                        binding.tvEmpty.setVisibility(View.GONE);
                        binding.rvHistori.setVisibility(View.VISIBLE);
                    } else {
                        showEmptyState("Belum ada booking");
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                requireActivity().runOnUiThread(() -> {
                    binding.progressBar.setVisibility(View.GONE);
                    showEmptyState("Gagal load data: " + errorMessage);
                });
            }
        });
    }

    @Override
    public void onEditClick(Booking booking, int position) {
        // Show DatePickerDialog to edit the date
        Calendar calendar = Calendar.getInstance();
        
        // Parse the current date to set it as the initial date in the picker
        try {
            java.util.Date currentDate = dateFormat.parse(booking.getTanggal());
            if (currentDate != null) {
                calendar.setTime(currentDate);
            }
        } catch (Exception e) {
            // If parsing fails, use current date
        }

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, dayOfMonth) -> {
                    // Create new calendar with selected date
                    Calendar selectedCalendar = Calendar.getInstance();
                    selectedCalendar.set(year, month, dayOfMonth);
                    
                    // Format the new date
                    String newDate = dateFormat.format(selectedCalendar.getTime());
                    
                    // Update the booking
                    updateBookingDate(booking, newDate, position);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        
        datePickerDialog.show();
    }

    private void updateBookingDate(Booking booking, String newDate, int position) {
        // Show loading
        binding.progressBar.setVisibility(View.VISIBLE);
        
        // Update the booking
        booking.setTanggal(newDate);
        
        bookingRepository.updateBooking(booking, new BookingRepository.BookingCallback() {
            @Override
            public void onSuccess(Booking updatedBooking) {
                requireActivity().runOnUiThread(() -> {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Tanggal berhasil diubah", Toast.LENGTH_SHORT).show();
                    
                    // Update the adapter
                    adapter.updateBooking(position, updatedBooking);
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                requireActivity().runOnUiThread(() -> {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Gagal update: " + errorMessage, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override
    public void onDeleteClick(Booking booking, int position) {
        // Show confirmation dialog
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Hapus Booking")
                .setMessage("Apakah Anda yakin ingin menghapus booking ini?")
                .setPositiveButton("Ya", (dialog, which) -> {
                    deleteBooking(booking, position);
                })
                .setNegativeButton("Tidak", null)
                .show();
    }

    @Override
    public void onViewStrukClick(Booking booking, int position) {
        if (booking.getBookingId() != null && !booking.getBookingId().isEmpty()) {
            android.os.Bundle args = new android.os.Bundle();
            args.putString("bookingId", booking.getBookingId());
            NavHostFragment.findNavController(this).navigate(R.id.strukFragment, args);
        } else {
            Toast.makeText(requireContext(), "Struk tidak tersedia untuk booking ini", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteBooking(Booking booking, int position) {
        // Show loading
        binding.progressBar.setVisibility(View.VISIBLE);
        
        bookingRepository.deleteBooking(booking.getBookingId(), new BookingRepository.BookingCallback() {
            @Override
            public void onSuccess(Booking result) {
                requireActivity().runOnUiThread(() -> {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Booking berhasil dihapus", Toast.LENGTH_SHORT).show();
                    
                    // Remove from adapter
                    adapter.removeBooking(position);
                    
                    // Check if list is empty
                    if (adapter.getItemCount() == 0) {
                        showEmptyState("Belum ada booking");
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                requireActivity().runOnUiThread(() -> {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Gagal hapus: " + errorMessage, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void showEmptyState(String message) {
        binding.tvEmpty.setText(message);
        binding.tvEmpty.setVisibility(View.VISIBLE);
        binding.rvHistori.setVisibility(View.GONE);
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
