package com.isdow.apps.ultranoti;

final class AlarmVolume {
    private AlarmVolume() {
    }

    static float fraction(int selectedVolume, int maxVolume) {
        if (maxVolume <= 0) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, (float) selectedVolume / maxVolume));
    }
}
