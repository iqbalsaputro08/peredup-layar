package com.iqbal.pereduplayar;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

public class DimmerAccessibilityService extends AccessibilityService {

    public static DimmerAccessibilityService instance;
    public static boolean isOverlayVisible = false;

    private WindowManager windowManager;
    private View overlayView;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    public void showOrUpdateOverlay(int dimPercent, int warmPercent) {
        if (windowManager == null) return;

        if (overlayView == null) {
            overlayView = new View(this);

            int layoutFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1
                    ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                    : WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY;

            // Ambil ukuran fisik layar PENUH (termasuk area notch & tombol navigasi bawah)
            DisplayMetrics metrics = new DisplayMetrics();
            windowManager.getDefaultDisplay().getRealMetrics(metrics);

            int fullWidth = metrics.widthPixels;
            int fullHeight = metrics.heightPixels + 250; // Tambahan ekstra agar bar navigasi bawah pasti tertutup

            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    fullWidth,
                    fullHeight,
                    layoutFlag,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
            );

            params.gravity = Gravity.TOP | Gravity.START;
            params.x = 0;
            params.y = -100; // Mulai sedikit di atas layar agar notch/status bar juga tertutup penuh

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                params.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }

            windowManager.addView(overlayView, params);
            isOverlayVisible = true;
        }

        int safeDim = Math.min(85, Math.max(0, dimPercent));
        int alpha = (int) (safeDim * 2.55f);
        int red = (int) (warmPercent * 2.55f * 0.9f);
        int green = (int) (warmPercent * 2.55f * 0.45f);
        int blue = 0;

        overlayView.setBackgroundColor(Color.argb(alpha, red, green, blue));
    }

    public void hideOverlay() {
        if (overlayView != null && windowManager != null) {
            windowManager.removeView(overlayView);
            overlayView = null;
        }
        isOverlayVisible = false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        hideOverlay();
        instance = null;
    }
}
