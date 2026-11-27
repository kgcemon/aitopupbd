package com.gamebazar.topup.helper.insets;

import android.graphics.Color;
import android.view.View;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Keeps the toolbar, bottom navigation and buttons clear of the status bar,
 * navigation bar, display cutout and keyboard.
 *
 * Android 15+ forces edge-to-edge for apps targeting SDK 35+, so without this
 * the toolbar slid under the status bar and the bottom nav / submit button
 * under the gesture or 3-button navigation bar on newer phones.
 */
public final class SystemBarsHelper {

    private SystemBarsHelper() {
    }

    /** Call right after super.onCreate(), before setContentView(). */
    public static void enable(ComponentActivity activity) {
        // White bars with dark icons, matching the white toolbar / bottom nav.
        EdgeToEdge.enable(activity,
                SystemBarStyle.light(Color.WHITE, Color.WHITE),
                SystemBarStyle.light(Color.WHITE, Color.WHITE));
    }

    /**
     * Pads {@code root} by the system bars (and the keyboard, replacing
     * adjustResize, which edge-to-edge windows no longer get). The root's own
     * white background fills the padded strips behind the bars.
     */
    public static void applyInsets(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            // Consumed so BottomNavigationView doesn't add the nav-bar inset a second time.
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
    }
}
