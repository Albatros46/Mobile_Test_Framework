package com.servet.mobile.core.device;

/**
 * Bir cihaz ve ona ayrılmış yerel portlar; paralel oturumlar port paylaşmaz. Kullanılmayan port 0'dır:
 * Android'de wdaLocalPort, iOS'ta systemPort, bulutta ikisi de.
 */
public record DeviceSlot(String udid, int systemPort, int wdaLocalPort) {

    public DeviceSlot {
        if (udid == null || udid.isBlank()) {
            throw new IllegalArgumentException("udid must not be blank");
        }
        if (systemPort < 0 || wdaLocalPort < 0) {
            throw new IllegalArgumentException("ports must not be negative");
        }
    }

    public static DeviceSlot android(String udid, int systemPort) {
        return new DeviceSlot(udid, systemPort, 0);
    }

    public static DeviceSlot ios(String udid, int wdaLocalPort) {
        return new DeviceSlot(udid, 0, wdaLocalPort);
    }

    /** Bulut yuvası: udid yerine "ad:sürüm" etiketi taşır, yerel port yoktur. */
    public static DeviceSlot cloud(String label) {
        return new DeviceSlot(label, 0, 0);
    }
}
