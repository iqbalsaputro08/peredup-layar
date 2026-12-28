package com.iqbal.pereduplayar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import androidx.core.app.NotificationCompat;

public class DimmerService extends Service {

    public static final String ACTION_START = "ACTION_START";
    public static final String ACTION_UPDATE = "ACTION_UPDATE";
    public static final String ACTION_STOP = "ACTION_STOP";

    private static final String CHANNEL_ID = "dimmer_channel";
    private static final int NOTIFICATION_ID = 101;

    public static boolean isRunning = false;
    public static int currentDim = 40;
    public static int currentWarm = 0;

    private WindowManager windowManager;
    private View overlayView;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String action = intent.getAction();
            if (ACTION_STOP.equals(action)) {
                stopSelf();
                return START_NOT_STICKY;
            }
            if (intent.hasExtra("dim")) {
                currentDim = intent.getIntExtra("dim", currentDim);
            }
            if (intent.hasExtra("warm")) {
                currentWarm = intent.getIntExtra("warm", currentWarm);
            }
        }

        if (overlayView == null) {
            showOverlay();
            startForeground(NOTIFICATION_ID, buildNotification());
            isRunning = true;
        } else {
            updateOverlayColor();
        }

        return START_STICKY;
    }

    private void showOverlay() {
        overlayView = new View(this);
        updateOverlayColor();

        int layoutFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                layoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.START;

        // Pastikan area paling atas (poni/notch, jam, baterai, sinyal) ikut tertutup
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        windowManager.addView(overlayView, params);
    }

    private void updateOverlayColor() {
        if (overlayView == null) return;

        // Alpha maksimal 85% (sekitar 217 dari 255) agar layar tidak gelap total
        int safeDim = Math.min(85, Math.max(0, currentDim));
        int alpha = (int) (safeDim * 2.55f);

        // Campuran warna hangat (oranye/merah lembut) untuk mengurangi cahaya biru
        int red = (int) (currentWarm * 2.55f * 0.9f);
        int green = (int) (currentWarm * 2.55f * 0.45f);
        int blue = 0;

        overlayView.setBackgroundColor(Color.argb(alpha, red, green, blue));
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Peredup Layar",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Kontrol cepat peredup layar");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent openPendingIntent = PendingIntent.getActivity(
                this, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent stopIntent = new Intent(this, DimmerService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPendingIntent = PendingIntent.getService(
                this, 1, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Peredup Layar Aktif")
                .setContentText("Ketuk untuk mengatur tingkat kegelapan")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentIntent(openPendingIntent)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Matikan", stopPendingIntent)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        if (overlayView != null && windowManager != null) {
            windowManager.removeView(overlayView);
            overlayView = null;
        }
    }
}
