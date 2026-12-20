package local.audioswitch;

import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class RouteReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (!Router.enabled(c) || !Router.allowed(c)) return;
        String action = i.getAction();
        String reason;
        if (BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED.equals(action)) {
            BluetoothDevice device = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            if (device == null) return;
            int state = i.getIntExtra(BluetoothProfile.EXTRA_STATE, -1);
            if (state == BluetoothProfile.STATE_CONNECTED) reason = "Connected";
            else if (state == BluetoothProfile.STATE_DISCONNECTED) reason = "Disconnected";
            else return;
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(action)) reason = "Boot";
        else if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) reason = "Update";
        else return;
        PendingResult result = goAsync();
        Router.sync(c, reason, result::finish);
    }
}
