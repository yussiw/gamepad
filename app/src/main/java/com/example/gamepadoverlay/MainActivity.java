package com.example.gamepadoverlay;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private TextView status;

    private final Shizuku.OnRequestPermissionResultListener permListener =
            (code, result) -> refresh();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (20 * getResources().getDisplayMetrics().density);
        root.setPadding(p, p, p, p);

        status = new TextView(this);
        status.setTextSize(16);
        root.addView(status);

        root.addView(button("1. Permitir sobreposição", v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))));
        root.addView(button("2. Permitir Shizuku", v -> {
            try {
                if (Shizuku.pingBinder()) Shizuku.requestPermission(1);
            } catch (Throwable t) { t.printStackTrace(); }
            refresh();
        }));
        root.addView(button("3. Iniciar overlay", v -> {
            if (!Settings.canDrawOverlays(this) || !shizukuOk()) { refresh(); return; }
            startForegroundService(new Intent(this, OverlayService.class));
        }));
        root.addView(button("Gamepad Editor", v -> startActivity(new Intent(this, GamepadEditorActivity.class))));
        root.addView(button("Parar overlay", v ->
                stopService(new Intent(this, OverlayService.class))));
        setContentView(root);

        Shizuku.addRequestPermissionResultListener(permListener);
    }

    private Button button(String text, android.view.View.OnClickListener l) {
        Button bt = new Button(this);
        bt.setText(text);
        bt.setOnClickListener(l);
        bt.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return bt;
    }

    private boolean shizukuOk() {
        try {
            return Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) { return false; }
    }

    private void refresh() {
        boolean ov = Settings.canDrawOverlays(this);
        boolean running; boolean granted = shizukuOk();
        try { running = Shizuku.pingBinder(); } catch (Throwable t) { running = false; }
        status.setText("Sobreposição: " + (ov ? "OK" : "falta")
                + "\nShizuku rodando: " + (running ? "sim" : "não (abra o app Shizuku e inicie)")
                + "\nPermissão Shizuku: " + (granted ? "OK" : "falta") + "\n");
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    @Override protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permListener);
        super.onDestroy();
    }
}
