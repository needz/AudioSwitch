package local.audioswitch;

import android.bluetooth.*;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.util.List;

final class Router implements BluetoothProfile.ServiceListener {
    private static final String OUTPUT = "tcl_device_out_type";
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static Router active;
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("state", 0); }
    static boolean enabled(Context c) { return prefs(c).getBoolean("enabled", true); }
    static boolean allowed(Context c) {
        return c.checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == PackageManager.PERMISSION_GRANTED
            && c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED;
    }
    static int output(Context c) {
        try { return Settings.Global.getInt(c.getContentResolver(), OUTPUT, -1); }
        catch (RuntimeException e) { return -1; }
    }
    static String label(int mode) {
        switch(mode) {
            case 4: return "Bluetooth";
            case 16: return "HDMI ARC";
            case 1: return "Auto";
            case 2: return "TV speakers";
            case 6: return "Bluetooth + TV speakers";
            case -1: return "Unavailable";
            default: return "Other output";
        }
    }
    static void enable(Context c, boolean on) {
        if (active != null) active.finish();
        prefs(c).edit().putBoolean("enabled", on).putBoolean("return", false).apply();
        if (on) sync(c, "Enabled", () -> {});
    }
    static void sync(Context c, String reason, Runnable done) {
        if (!enabled(c) || !allowed(c)) { done.run(); return; }
        if (active != null) active.finish();
        active = new Router(c.getApplicationContext(), reason, done);
        active.start();
    }

    private final Context c;
    private final String reason;
    private final Runnable done;
    private BluetoothAdapter adapter;
    private BluetoothProfile profile;
    private boolean closed;
    private boolean observed, restoring;
    private final Runnable deadline = this::finish;
    private final Runnable check = this::evaluate;
    private Router(Context c, String reason, Runnable done) {
        this.c = c;
        this.reason = reason;
        this.done = done;
    }
    private void start() {
        main.postDelayed(deadline, 7700);
        try {
            adapter = c.getSystemService(BluetoothManager.class).getAdapter();
            if (adapter == null || !adapter.getProfileProxy(c, this, BluetoothProfile.A2DP)) {
                finish();
            }
        } catch (RuntimeException ex) { finish(); }
    }
    @Override public void onServiceConnected(int type, BluetoothProfile p) {
        if (closed) { adapter.closeProfileProxy(type, p); return; }
        profile = p;
        // Allow TCL's own routing callbacks to settle, then recheck/settle ARC mute.
        long firstDelay = "Disconnected".equals(reason) ? 1500 : 950;
        main.postDelayed(check, firstDelay);
        main.postDelayed(check, 3600);
        main.postDelayed(this::finish, 4100);
    }
    @Override public void onServiceDisconnected(int type) {
        profile = null;
    }
    private static String describe(List<BluetoothDevice> devices) {
        if (devices == null || devices.isEmpty()) return "Bluetooth audio";
        BluetoothDevice first = devices.get(0);
        String name = first.getAlias();
        if (name == null || name.trim().isEmpty()) name = first.getName();
        name = (name == null || name.trim().isEmpty()) ? "Bluetooth audio" : name.trim();
        return devices.size() == 1 ? name : name + " (+" + (devices.size() - 1) + ")";
    }
    private void evaluate() {
        if (closed || !enabled(c) || !allowed(c) || profile == null) return;
        try {
            List<BluetoothDevice> devices = profile.getConnectedDevices();
            boolean connected = devices != null && !devices.isEmpty();
            SharedPreferences sp = prefs(c);
            boolean returning = restoring || sp.getBoolean("return", false);
            if (!connected && !adapter.isEnabled() && !"Disconnected".equals(reason)) return;
            if (!connected && "Connected".equals(reason) && !observed) return;
            int before = output(c);
            int savedPrev = sp.getInt("prev", Policy.AUTO);
            int prev = connected ? Policy.remember(before, savedPrev) : savedPrev;
            int wanted = Policy.choose(true, connected, returning, prev);
            String msg;
            if (wanted == Policy.KEEP) {
                msg = "No Bluetooth audio connected";
            } else {
                int targetMode = connected ? wanted : Policy.restoreTarget(wanted, restoring);
                if (before != targetMode && !Settings.Global.putInt(c.getContentResolver(), OUTPUT, targetMode)) {
                    throw new IllegalStateException("Output write rejected");
                }
                if (output(c) != targetMode) throw new IllegalStateException("Output readback failed");
                restoring = !connected;
                returning = connected;
                msg = connected ? describe(devices) + " connected" : "Restored " + label(wanted);
            }
            observed = true;
            sp.edit().putBoolean("return", returning).putInt("prev", prev)
              .putString("last", msg).putLong("time", System.currentTimeMillis()).apply();
        } catch (RuntimeException ex) {
            prefs(c).edit().putString("last", "Could not sync audio").putLong("time", System.currentTimeMillis()).apply();
        }
    }
    private void finish() {
        if (closed) return;
        closed = true;
        main.removeCallbacks(deadline);
        main.removeCallbacks(check);
        if (active == this) active = null;
        try {
            if (profile != null) adapter.closeProfileProxy(BluetoothProfile.A2DP, profile);
        } finally { done.run(); }
    }
}
