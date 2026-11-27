package dev.rgdock;

import android.os.IBinder;
import android.system.Os;
import java.lang.reflect.Method;

/** Uses the same Android 14 native entry points as scrcpy/Extinguish, targeting the internal token only. */
// This class runs only under shell UID in app_process, not in the target-SDK app process.
@android.annotation.SuppressLint({"BlockedPrivateApi", "PrivateApi"})
final class PanelControl {
    private final Class<?> surface = Class.forName("android.view.SurfaceControl");
    private final Class<?> control;
    private String active = "on";
    private String oldBrightness = "128", oldMode = "0";
    PanelControl() throws Exception {
        Class<?> factory = Class.forName("com.android.internal.os.ClassLoaderFactory");
        Method create = factory.getDeclaredMethod("createClassLoader", String.class, String.class, String.class, ClassLoader.class, int.class, boolean.class, String.class);
        ClassLoader loader = (ClassLoader) create.invoke(null, Os.getenv("SYSTEMSERVERCLASSPATH"), null, null, ClassLoader.getSystemClassLoader(), 0, true, null);
        control = loader.loadClass("com.android.server.display.DisplayControl");
        Method load = Runtime.class.getDeclaredMethod("loadLibrary0", Class.class, String.class);
        load.setAccessible(true); load.invoke(Runtime.getRuntime(), control, "android_servers");
    }
    long[] ids() throws Exception { return (long[]) control.getMethod("getPhysicalDisplayIds").invoke(null); }
    IBinder internal() throws Exception {
        // RG477M V1.32: physical port 0 is the built-in panel. Do not assume array order.
        for (long id : ids()) if ((id & 0xffL) == 0)
            return (IBinder) control.getMethod("getPhysicalDisplayToken", long.class).invoke(null, id);
        throw new IllegalStateException("Internal panel was not found; no screen was changed.");
    }
    boolean externalPresent() throws Exception {
        for (long id : ids()) if ((id & 0xffL) != 0) return true;
        return false;
    }
    synchronized String state() { return active; }
    synchronized void set(String mode) throws Exception {
        if (!mode.equals("on") && !mode.equals("power") && !mode.equals("brightness")) throw new IllegalArgumentException("Unknown panel action");
        if (!mode.equals("on") && !externalPresent()) throw new IllegalStateException("Connect an external display before turning off the internal screen.");
        if (!active.equals("on")) restore();
        if (mode.equals("on")) return;
        oldBrightness = Shell.run("settings", "get", "system", "screen_brightness");
        oldMode = Shell.run("settings", "get", "system", "screen_brightness_mode");
        if (!oldBrightness.matches("[0-9]{1,4}")) oldBrightness="128";
        if (!oldMode.matches("[01]")) oldMode="0";
        // Set state before touching hardware so partial failures are recoverable.
        active = mode;
        try {
            Shell.run("settings", "put", "system", "screen_brightness_mode", "0");
            IBinder token = internal();
            if (mode.equals("power")) surface.getMethod("setDisplayPowerMode", IBinder.class, int.class).invoke(null, token, 0);
            else {
                Object accepted = surface.getMethod("setDisplayBrightness", IBinder.class, float.class).invoke(null, token, -1f);
                if (Boolean.FALSE.equals(accepted)) throw new IllegalStateException("Firmware rejected panel brightness control");
            }
        } catch (Exception e) { try { restore(); } catch (Exception ignored) {} throw e; }
    }
    synchronized void restore() throws Exception {
        if (active.equals("on")) return;
        IBinder token = internal();
        surface.getMethod("setDisplayPowerMode", IBinder.class, int.class).invoke(null, token, 2);
        if (active.equals("brightness")) surface.getMethod("setDisplayBrightness", IBinder.class, float.class).invoke(null, token, 0f);
        int brightness = Integer.parseInt(oldBrightness);
        Shell.run("settings", "put", "system", "screen_brightness", String.valueOf(brightness < 8 ? brightness+5 : brightness-5));
        Shell.run("settings", "put", "system", "screen_brightness", oldBrightness);
        Shell.run("settings", "put", "system", "screen_brightness_mode", oldMode);
        active = "on";
    }
}
