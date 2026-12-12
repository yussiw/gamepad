package com.example.gamepadoverlay;

import android.animation.ValueAnimator;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.Shizuku;

public class OverlayService extends Service {
    private static final String ACTION_STOP = "stop";
    private static final int BTN = 56; // dp
    private static final int BUTTON_IDLE = 0x884A4A55;
    private static final int BUTTON_PRESSED = 0xCC5B8DEF;

    private WindowManager wm;
    private final ArrayList<View> controlViews = new ArrayList<>();
    private TextView toggleView;
    private boolean controlsVisible = true;
    private IKeyService keys;
    private final ExecutorService exec = Executors.newSingleThreadExecutor();

    private final ServiceConnection conn = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName n, IBinder b) {
            keys = IKeyService.Stub.asInterface(b);
        }
        @Override public void onServiceDisconnected(ComponentName n) { keys = null; }
    };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startForegroundCompat();
        if (toggleView == null) {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            buildProfileControls();
            toggleView = buildToggle();

            WindowManager.LayoutParams toggleParams = params(Gravity.TOP | Gravity.END);
            toggleParams.x = dp(12);
            toggleParams.y = dp(12);
            wm.addView(toggleView, toggleParams);

            try {
                Shizuku.bindUserService(
                        new Shizuku.UserServiceArgs(new ComponentName(getPackageName(), KeyService.class.getName()))
                                .daemon(false).processNameSuffix("keys").version(1),
                        conn);
            } catch (Throwable t) { t.printStackTrace(); }
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        for (View control : controlViews) { try { wm.removeView(control); } catch (Throwable ignored) {} }
        controlViews.clear();
        try { if (toggleView != null) wm.removeView(toggleView); } catch (Throwable ignored) {}
        try { Shizuku.unbindUserService(
                new Shizuku.UserServiceArgs(new ComponentName(getPackageName(), KeyService.class.getName()))
                        .daemon(false).processNameSuffix("keys").version(1), conn, true); } catch (Throwable ignored) {}
        exec.shutdownNow();
        super.onDestroy();
    }

    private void startForegroundCompat() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("ov", "Overlay", NotificationManager.IMPORTANCE_LOW));
        Intent stop = new Intent(this, OverlayService.class).setAction(ACTION_STOP);
        PendingIntent pi = PendingIntent.getService(this, 0, stop, PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "ov")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("Gamepad Overlay ativo")
                .setContentText("Toque para parar")
                .setContentIntent(pi)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
    }

    private WindowManager.LayoutParams params(int gravity) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = gravity;
        lp.x = dp(12);
        lp.y = dp(12);
        return lp;
    }

    private void buildProfileControls() {
        JSONObject profile = ProfileStore.get(this, ProfileStore.active(this));
        JSONArray buttons = profile != null ? profile.optJSONArray("buttons") : null;
        if (buttons == null) return;
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        for (int i = 0; i < buttons.length(); i++) {
            JSONObject item = buttons.optJSONObject(i);
            if (item == null) continue;
            String label = item.optString("label", "?");
            int code = item.optInt("code", KeyEvent.KEYCODE_UNKNOWN);
            int units = Math.max(1, Math.min(4, item.optInt("width", 1)));
            TextView control = key(label, code, units);
            WindowManager.LayoutParams lp = params(Gravity.TOP | Gravity.START);
            int width = dp(BTN * units + (units - 1) * 8);
            int height = dp(BTN + 8);
            lp.width = width;
            lp.height = height;
            lp.x = Math.max(0, Math.min(screenW - width, (int)(item.optDouble("x", .1) * Math.max(1, screenW - width))));
            lp.y = Math.max(0, Math.min(screenH - height, (int)(item.optDouble("y", .75) * Math.max(1, screenH - height))));
            wm.addView(control, lp);
            controlViews.add(control);
        }
    }

    // ---------- Layout ----------
    private View buildDpad() {
        LinearLayout col = vertical();
        LinearLayout r1 = row();
        r1.addView(spacer());
        r1.addView(key("▲", KeyEvent.KEYCODE_DPAD_UP, 1));
        LinearLayout r2 = row();
        r2.addView(key("◀", KeyEvent.KEYCODE_DPAD_LEFT, 1));
        r2.addView(key("▼", KeyEvent.KEYCODE_DPAD_DOWN, 1));
        r2.addView(key("▶", KeyEvent.KEYCODE_DPAD_RIGHT, 1));
        col.addView(r1);
        col.addView(r2);
        return col;
    }

    private View buildRight() {
        LinearLayout col = vertical();
        LinearLayout r1 = row();
        r1.addView(key("Esc", KeyEvent.KEYCODE_ESCAPE, 1));
        r1.addView(key("F1", KeyEvent.KEYCODE_F1, 1));
        r1.addView(key("F3", KeyEvent.KEYCODE_F3, 1));
        r1.addView(key("F4", KeyEvent.KEYCODE_F4, 1));
        LinearLayout r2 = row();
        r2.addView(key("7", KeyEvent.KEYCODE_7, 1));
        r2.addView(key("⌫", KeyEvent.KEYCODE_DEL, 3));
        LinearLayout r3 = row();
        r3.addView(key("Space", KeyEvent.KEYCODE_SPACE, 4));
        col.addView(r1);
        col.addView(r2);
        col.addView(r3);
        return col;
    }

    private TextView buildToggle() {
        TextView toggle = new TextView(this);
        toggle.setText("Hide");
        toggle.setTextColor(Color.WHITE);
        toggle.setTextSize(14);
        toggle.setTypeface(Typeface.DEFAULT_BOLD);
        toggle.setGravity(Gravity.CENTER);
        toggle.setPadding(dp(18), dp(10), dp(18), dp(10));
        toggle.setBackground(shape(0xDD30303A));
        toggle.setElevation(dp(8));
        toggle.setOnClickListener(v -> {
            controlsVisible = !controlsVisible;
            int visibility = controlsVisible ? View.VISIBLE : View.GONE;
            for (View control : controlViews) control.setVisibility(visibility);
            toggle.setText(controlsVisible ? "Hide" : "Show");
        });
        return toggle;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    private View spacer() {
        View v = new View(this);
        int m = dp(4);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(BTN), dp(BTN));
        lp.setMargins(m, m, m, m);
        v.setLayoutParams(lp);
        return v;
    }

    private TextView key(String label, final int code, int widthUnits) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextColor(Color.WHITE);
        t.setTextSize(18);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        int m = dp(4);
        int w = dp(BTN) * widthUnits + (widthUnits - 1) * 2 * m;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, dp(BTN));
        lp.setMargins(m, m, m, m);
        t.setLayoutParams(lp);

        GradientDrawable background = shape(BUTTON_IDLE);
        t.setBackground(background);

        t.setOnTouchListener((v, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.setPressed(true);
                    animateButtonColor(t, background, BUTTON_PRESSED, 75);
                    send(code, KeyEvent.ACTION_DOWN);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    animateButtonColor(t, background, BUTTON_IDLE, 145);
                    send(code, KeyEvent.ACTION_UP);
                    return true;
            }
            return true;
        });
        return t;
    }

    private void animateButtonColor(TextView view, GradientDrawable background, int target, long duration) {
        Object previous = view.getTag();
        if (previous instanceof ValueAnimator) {
            ((ValueAnimator) previous).cancel();
        }
        int current = background.getColor() != null
                ? background.getColor().getDefaultColor() : BUTTON_IDLE;
        ValueAnimator animator = ValueAnimator.ofArgb(current, target);
        animator.setDuration(duration);
        animator.addUpdateListener(a -> background.setColor((Integer) a.getAnimatedValue()));
        animator.start();
        view.setTag(animator);
    }

    private GradientDrawable shape(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(12));
        return g;
    }

    private void send(final int code, final int action) {
        exec.execute(() -> {
            IKeyService k = keys;
            if (k == null) return;
            try { k.injectKey(code, action); } catch (Throwable ignored) {}
        });
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
