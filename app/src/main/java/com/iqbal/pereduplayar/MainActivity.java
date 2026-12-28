package com.iqbal.pereduplayar;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "DimmerPrefs";
    private static final String KEY_DIM = "dim_level";
    private static final String KEY_WARM = "warm_level";

    private TextView tvStatus;
    private Button btnToggle;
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
        Button btnPermission = findViewById(R.id.btnPermission);
        btnToggle = findViewById(R.id.btnToggle);
        tvDimLabel = findViewById(R.id.tvDimLabel);
        tvWarmLabel = findViewById(R.id.tvWarmLabel);
        seekDim = findViewById(R.id.seekDim);
        seekWarm = findViewById(R.id.seekWarm);

        int savedDim = prefs.getInt(KEY_DIM, 40);
        int savedWarm = prefs.getInt(KEY_WARM, 0);

        seekDim.setProgress(savedDim);
        seekWarm.setProgress(savedWarm);
        tvDimLabel.setText("Tingkat Kegelapan: " + savedDim + "%");
        tvWarmLabel.setText("Filter Warna Hangat: " + savedWarm + "%");

        btnPermission.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Izin sudah aktif!", Toast.LENGTH_SHORT).show();
            }
        });

        btnToggle.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Aktifkan izin nomor 1 dulu ya!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (DimmerService.isRunning) {
                Intent stopIntent = new Intent(this, DimmerService.class);
                stopIntent.setAction(DimmerService.ACTION_STOP);
                startService(stopIntent);
                updateUI(false);
            } else {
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
        });

        seekDim.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvDimLabel.setText("Tingkat Kegelapan: " + progress + "%");
                prefs.edit().putInt(KEY_DIM, progress).apply();
                if (DimmerService.isRunning) {
                    sendUpdateToService();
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
                if (DimmerService.isRunning) {
                    sendUpdateToService();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUI(DimmerService.isRunning);
    }

    private void sendUpdateToService() {
        Intent updateIntent = new Intent(this, DimmerService.class);
        updateIntent.setAction(DimmerService.ACTION_UPDATE);
        updateIntent.putExtra("dim", seekDim.getProgress());
        updateIntent.putExtra("warm", seekWarm.getProgress());
        startService(updateIntent);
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
