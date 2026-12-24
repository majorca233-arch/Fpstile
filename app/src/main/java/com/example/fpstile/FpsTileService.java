package com.example.fpstile;

import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

public class FpsTileService extends TileService {
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    public void onStartListening() {
        show(getSharedPreferences("s", MODE_PRIVATE).getInt("fps", 80));
    }

    @Override
    public void onClick() {
        int current = getSharedPreferences("s", MODE_PRIVATE).getInt("fps", 80);
        int next = current == 120 ? 80 : 120;
        new Thread(() -> {
            boolean ok = apply(next);
            ui.post(() -> {
                if (ok) {
                    getSharedPreferences("s", MODE_PRIVATE).edit().putInt("fps", next).apply();
                    show(next);
                } else {
                    Toast.makeText(this, "Не вышло: нет root или прошивка вернула минимум",
                            Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    private boolean apply(int fps) {
        // Samsung: адаптивный режим, низкий минимум, выбранный потолок.
        // Через 3 с проверяем, не переписала ли прошивка минимум.
        String cmd = "settings put secure refresh_rate_mode 1 && "
                + "settings put system min_refresh_rate 10.0 && "
                + "settings put system peak_refresh_rate " + fps + ".0 && "
                + "sleep 3 && "
                + "[ \"$(settings get system min_refresh_rate)\" = 10.0 ]";
        try {
            return new ProcessBuilder("su", "-c", cmd).start().waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void show(int fps) {
        Tile tile = getQsTile();
        if (tile == null) return;
        tile.setState(fps == 120 ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(fps + " FPS");
        if (Build.VERSION.SDK_INT >= 29) tile.setSubtitle("Частота экрана");
        tile.updateTile();
    }
}
