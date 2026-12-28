package com.iqbal.pereduplayar;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "DimmerPrefs";
    private static final String KEY_DIM = "dim_level";
    private static final String KEY_WARM = "warm_level";
    private static final String KEY_USE_ACCESSIBILITY = "use_accessibility";

    private TextView tvStatus;
    private Button btnToggle;
    private CheckBox cbAccessibility;
    private TextView tvDimLabel;
    private TextView tvWarmLabel;
    private SeekBar seekDim;
    private SeekBar seekWarm;

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        tvStatus = findViewById(R.id.tvStatus);
        cbAccessibility = findViewById(R.id.cbAccessibility);
        Button btnPermission = findViewById(R.id.btnPermission);
        Button btnAccessibility = findViewById(R.id.btnAccessibility);
        btnToggle = findViewById(R.id.btnToggle);
        tvDimLabel = findViewById(R.id.tvDimLabel);
        tvWarmLabel = findViewById(R.id.tvWarmLabel);
        seekDim = findViewById(R.id.seekDim);
        seekWarm = findViewById(R.id.seekWarm);

        int savedDim = prefs.getInt(KEY_DIM, 40);
        int savedWarm = prefs.getInt(KEY_WARM, 0);
        boolean useAcc = prefs.getBoolean(KEY_USE_ACCESSIBILITY, false);

        seekDim.setProgress(savedDim);
        seekWarm.setProgress(savedWarm);
        cbAccessibility.setChecked(useAcc);
        tvDimLabel.setText("Tingkat Kegelapan: " + savedDim + "%");
        tvWarmLabel.setText("Filter Warna Hangat: " + savedWarm + "%");

        cbAccessibility.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(KEY_USE_ACCESSIBILITY, isChecked).apply();
            stopAllDimmer();
            updateUI(false);
        });

        btnPermission.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Izin overlay sudah aktif!", Toast.LENGTH_SHORT).show();
            }
        });

        btnAccessibility.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(intent);
            Toast.makeText(this, "Cari dan aktifkan: Peredup Layar", Toast.LENGTH_LONG).show();
        });

        btnToggle.setOnClickListener(v -> {
            if (isAnyRunning()) {
                stopAllDimmer();
                updateUI(false);
            } else {
                startSelectedDimmer();
            }
        });

        seekDim.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvDimLabel.setText("Tingkat Kegelapan: " + progress + "%");
                prefs.edit().putInt(KEY_DIM, progress).apply();
                if (isAnyRunning()) {
                    sendUpdate();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        seekWarm.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvWarmLabel.setText("Filter Warna Hangat: " + progress + "%");
                prefs.edit().putInt(KEY_WARM, progress).apply();
                if (isAnyRunning()) {
                    sendUpdate();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private boolean isAnyRunning() {
        return DimmerService.isRunning || DimmerAccessibilityService.isOverlayVisible;
    }

    private void startSelectedDimmer() {
        if (cbAccessibility.isChecked()) {
            if (DimmerAccessibilityService.instance == null) {
                Toast.makeText(this, "Aktifkan 'Peredup Layar' di tombol 1b dulu ya!", Toast.LENGTH_LONG).show();
                return;
            }
            DimmerAccessibilityService.instance.showOrUpdateOverlay(
                    seekDim.getProgress(), seekWarm.getProgress()
            );
            updateUI(true);
        } else {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Aktifkan izin nomor 1 dulu ya!", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent startIntent = new Intent(this, DimmerService.class);
            startIntent.setAction(DimmerService.ACTION_START);
            startIntent.putExtra("dim", seekDim.getProgress());
            startIntent.putExtra("warm", seekWarm.getProgress());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(startIntent);
            } else {
                startService(startIntent);
            }
            updateUI(true);
        }
    }

    private void stopAllDimmer() {
        if (DimmerService.isRunning) {
            Intent stopIntent = new Intent(this, DimmerService.class);
            stopIntent.setAction(DimmerService.ACTION_STOP);
            startService(stopIntent);
        }
        if (DimmerAccessibilityService.instance != null) {
            DimmerAccessibilityService.instance.hideOverlay();
        }
    }

    private void sendUpdate() {
        if (DimmerAccessibilityService.isOverlayVisible && DimmerAccessibilityService.instance != null) {
            DimmerAccessibilityService.instance.showOrUpdateOverlay(
                    seekDim.getProgress(), seekWarm.getProgress()
            );
        } else if (DimmerService.isRunning) {
            Intent updateIntent = new Intent(this, DimmerService.class);
            updateIntent.setAction(DimmerService.ACTION_UPDATE);
            updateIntent.putExtra("dim", seekDim.getProgress());
            updateIntent.putExtra("warm", seekWarm.getProgress());
            startService(updateIntent);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUI(isAnyRunning());
    }

    private void updateUI(boolean running) {
        if (running) {
            tvStatus.setText("Peredup Layar: AKTIF");
            btnToggle.setText("2. Matikan Peredup Layar");
        } else {
            tvStatus.setText("Peredup Layar: MATI");
            btnToggle.setText("2. Aktifkan Peredup Layar");
        }
    }
}
