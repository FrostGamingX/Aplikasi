package com.example.behealthy;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import android.view.View;
import android.widget.Toast;
import androidx.navigation.NavDestination;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);

        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
            NavigationUI.setupWithNavController(bottomNav, navController);

            // Hide bottom nav on login/register screens, show on main app screens
            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                if (destination.getId() == R.id.loginFragment
                        || destination.getId() == R.id.registerFragment
                        || destination.getId() == R.id.strukFragment) {
                    bottomNav.setVisibility(View.GONE);
                } else {
                    bottomNav.setVisibility(View.VISIBLE);
                }
            });

            // Deep link dari QR struk: behealthy://struk/<bookingId>
            handleStrukDeepLink(getIntent());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        // Kasus app sudah terbuka di background lalu QR discan lagi
        handleStrukDeepLink(intent);
    }

    /**
     * Jika activity dibuka via deep link behealthy://struk/<bookingId>
     * (hasil scan QR struk), langsung navigasi ke halaman struk detail.
     */
    private void handleStrukDeepLink(Intent intent) {
        if (intent == null || intent.getData() == null) {
            return;
        }
        Uri data = intent.getData();
        if (!"behealthy".equals(data.getScheme()) || !"struk".equals(data.getHost())) {
            return;
        }

        String bookingId = data.getPathSegments().isEmpty()
                ? null : data.getPathSegments().get(0);
        if (bookingId == null || bookingId.isEmpty()) {
            return;
        }

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment == null) {
            return;
        }

        // Harus login dulu untuk melihat struk
        if (com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Login terlebih dahulu untuk melihat struk",
                    Toast.LENGTH_LONG).show();
            return;
        }

        android.os.Bundle args = new android.os.Bundle();
        args.putString("bookingId", bookingId);
        navHostFragment.getNavController().navigate(
                com.example.behealthy.R.id.strukFragment, args);
    }
}