package com.arspectra.projon;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class MainActivity extends AppCompatActivity {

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
                    setProjOnProperty(false);
                        dpm.lockNow();
                        handler.postDelayed(MainActivity.this::wakeScreen, SCREEN_ON_DELAY_MS);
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
        setProjOnProperty(true);

        PowerManager.WakeLock wakeLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                getPackageName() + ":screen_wake_lock"
        );
        wakeLock.acquire(1500);
    }

    private void setProjOnProperty(boolean enabled) {
        String value = enabled ? "1" : "0";
        String command = "setprop debug.dlpc.proj_on " + value;

        new Thread(() -> {
            CommandResult suResult = tryRunCommand(new String[]{"su", "-c", command}, "su");
            if (suResult.exitCode == 0) {
                Log.i("MainActivity", "setprop succeeded via su");
                return;
            }

            CommandResult shResult = tryRunCommand(new String[]{"sh", "-c", command}, "sh");
            if (shResult.exitCode == 0) {
                Log.i("MainActivity", "setprop succeeded via sh");
                return;
            }

            Log.e(
                    "MainActivity",
                    "setprop failed. su exit=" + suResult.exitCode + " err=" + suResult.stderr
                            + " | sh exit=" + shResult.exitCode + " err=" + shResult.stderr
            );
        }).start();
    }

    private CommandResult tryRunCommand(String[] commandParts, String label) {
        try {
            return runCommand(commandParts);
        } catch (Exception e) {
            Log.w("MainActivity", label + " command unavailable: " + e.getMessage());
            return new CommandResult(-1, e.toString());
        }
    }

    private CommandResult runCommand(String[] commandParts) throws IOException, InterruptedException {
        Process process = Runtime.getRuntime().exec(commandParts);
        String stderr = readAll(process.getErrorStream());
        int exitCode = process.waitFor();
        return new CommandResult(exitCode, stderr);
    }

    private String readAll(java.io.InputStream stream) throws IOException {
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (output.length() > 0) {
                    output.append('\n');
                }
                output.append(line);
            }
        }
        return output.toString();
    }

    private static class CommandResult {
        final int exitCode;
        final String stderr;

        CommandResult(int exitCode, String stderr) {
            this.exitCode = exitCode;
            this.stderr = stderr;
        }
    }
}