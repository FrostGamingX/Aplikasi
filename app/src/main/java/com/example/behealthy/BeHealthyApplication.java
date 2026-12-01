package com.example.behealthy;

import android.app.Application;

import com.google.firebase.FirebaseApp;
import com.midtrans.sdk.uikit.SdkUIFlowBuilder;
import com.midtrans.sdk.corekit.core.MidtransSDK;

public class BeHealthyApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);  // Inisialisasi Firebase di sini

        // Inisialisasi Midtrans UI Kit (Snap checkout) - SANDBOX
        SdkUIFlowBuilder.init()
                .setContext(this)
                .setClientKey(BuildConfig.MIDTRANS_CLIENT_KEY)
                .setMerchantBaseUrl("https://example.com/") // dummy ok di sandbox
                .enableLog(true)                        // log untuk debugging (matikan di production)
                .buildSDK();
    }
}