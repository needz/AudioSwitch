package local.audioswitch;

final class Policy {
    static final int AUTO = 1, SPEAKERS = 2, BLUETOOTH = 4, BT_AND_SPEAKERS = 6, ARC = 16, KEEP = -1;

    static boolean isBluetooth(int mode) {
        return mode == BLUETOOTH || mode == BT_AND_SPEAKERS;
    }

    static int remember(int current, int saved) {
        if (current > 0 && !isBluetooth(current)) return current;
        return (saved > 0 && !isBluetooth(saved)) ? saved : AUTO;
    }

    // Switch to Bluetooth when any paired A2DP audio device is connected.
    // Restore the previous non-Bluetooth output only if AudioSwitch took control.
    static int choose(boolean enabled, boolean connected, boolean returning, int previous) {
        if (!enabled) return KEEP;
        if (connected) return BLUETOOTH;
        if (!returning) return KEEP;
        return (previous > 0 && !isBluetooth(previous)) ? previous : AUTO;
    }

    // TCL's HAL can leave ARC hardware-muted when transitioning directly out of Bluetooth.
    // On the first restore pass for AUTO or ARC, bounce through the alternate ARC-capable mode
    // so the follow-up pass settles cleanly onto the target mode with ARC unmuted.
    static int restoreTarget(int wanted, boolean settling) {
        if (!settling) {
            if (wanted == AUTO) return ARC;
            if (wanted == ARC) return AUTO;
        }
        return wanted;
    }
}
