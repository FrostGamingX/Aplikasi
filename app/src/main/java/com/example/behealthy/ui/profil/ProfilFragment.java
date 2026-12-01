package com.example.behealthy.ui.profil;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Button;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;

import com.example.behealthy.R;
import com.example.behealthy.data.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfilFragment extends Fragment {

    private TextView tvNama, tvEmail, tvTanggalBergabung;
    private ImageView ivProfile;
    private Button btnLogout;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profil, container, false);
        
        // Initialize views
        tvNama = view.findViewById(R.id.tv_nama);
        tvEmail = view.findViewById(R.id.tv_email);
        tvTanggalBergabung = view.findViewById(R.id.tv_tanggal_bergabung);
        ivProfile = view.findViewById(R.id.iv_profile);
        btnLogout = view.findViewById(R.id.btn_logout);
        
        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        
        // Load user data
        loadUserData();
        
        // Logout button
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                logout();
            }
        });
        
        return view;
    }
    
    private void loadUserData() {
        if (mAuth.getCurrentUser() != null) {
            String userId = mAuth.getCurrentUser().getUid();
            
            DocumentReference userRef = db.collection("users").document(userId);
            userRef.get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            User user = documentSnapshot.toObject(User.class);
                            if (user != null) {
                                tvNama.setText(user.getNamaLengkap() != null ? user.getNamaLengkap() : "Nama belum diisi");
                                tvEmail.setText(mAuth.getCurrentUser().getEmail());
                                
                                if (user.getCreatedAt() > 0) {
                                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy", new java.util.Locale("id", "ID"));
                                    String tanggal = sdf.format(new java.util.Date(user.getCreatedAt()));
                                    tvTanggalBergabung.setText("Bergabung: " + tanggal);
                                } else {
                                    tvTanggalBergabung.setText("Bergabung: -");
                                }

                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        tvNama.setText(mAuth.getCurrentUser().getDisplayName() != null ? 
                                mAuth.getCurrentUser().getDisplayName() : "User");
                        tvEmail.setText(mAuth.getCurrentUser().getEmail());
                        tvTanggalBergabung.setText("Bergabung: -");
                    });
            
            // Load profile image
            if (mAuth.getCurrentUser().getPhotoUrl() != null) {
                Glide.with(this)
                        .load(mAuth.getCurrentUser().getPhotoUrl())
                        .circleCrop()
                        .placeholder(R.drawable.ic_person_placeholder)
                        .into(ivProfile);
            }
        }
    }
    
    private void logout() {
        // Sign out from Firebase Auth
        mAuth.signOut();
        
        // Sign out from Google Sign-In to force account selection on next login
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .build();
        GoogleSignInClient googleSignInClient = GoogleSignIn.getClient(requireActivity(), gso);
        googleSignInClient.signOut();
        
        // Navigate to login fragment using NavController
        Navigation.findNavController(requireView())
                .navigate(R.id.action_profil_to_login);
    }

}
