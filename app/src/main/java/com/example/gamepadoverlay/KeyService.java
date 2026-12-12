package com.example.gamepadoverlay;

import android.os.IBinder;
import android.os.SystemClock;
import android.view.InputEvent;
import android.view.KeyEvent;

import java.lang.reflect.Method;

public class KeyService extends IKeyService.Stub {
    private Object inputManager;
    private Method inject;

    public KeyService() {}

    private void init() throws Exception {
        if (inject != null) return;
        Class<?> sm = Class.forName("android.os.ServiceManager");
        IBinder b = (IBinder) sm.getMethod("getService", String.class).invoke(null, "input");
        Class<?> stub = Class.forName("android.hardware.input.IInputManager$Stub");
        inputManager = stub.getMethod("asInterface", IBinder.class).invoke(null, b);
        inject = inputManager.getClass().getMethod("injectInputEvent", InputEvent.class, int.class);
    }

    @Override
    public void injectKey(int keyCode, int action) {
        try {
            init();
            long now = SystemClock.uptimeMillis();
            // source 0x101 = SOURCE_KEYBOARD, deviceId -1 = teclado virtual
            KeyEvent e = new KeyEvent(now, now, action, keyCode, 0, 0, -1, 0, 0, 0x101);
            inject.invoke(inputManager, e, 0);
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    @Override
    public void destroy() {
        System.exit(0);
    }
}
