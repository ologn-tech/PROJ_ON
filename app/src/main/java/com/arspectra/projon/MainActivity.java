package com.arspectra.projon;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final long SCREEN_OFF_DELAY_MS = 2000L;
    private static final long SCREEN_ON_DELAY_MS = 3000L;
    private DevicePolicyManager dpm;
    private ComponentName adminComponent;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        adminComponent = new ComponentName(this, MyAdminReceiver.class);

        Button btnLock = findViewById(R.id.btnLockScreen);

        btnLock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                if (dpm.isAdminActive(adminComponent)) {
//                    handler.postDelayed(() -> {
                        dpm.lockNow();
                        handler.postDelayed(MainActivity.this::wakeScreen, SCREEN_ON_DELAY_MS);
//                    }, SCREEN_OFF_DELAY_MS);
                } else {
                    Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
                    intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent);
                    intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                            "Permission is required to turn off the screen.");
                    startActivity(intent);
                }
            }
        });
    }

    @SuppressWarnings("deprecation")
    private void wakeScreen() {
        PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (powerManager == null) {
            return;
        }

        PowerManager.WakeLock wakeLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                getPackageName() + ":screen_wake_lock"
        );
        wakeLock.acquire(1500);
    }
}