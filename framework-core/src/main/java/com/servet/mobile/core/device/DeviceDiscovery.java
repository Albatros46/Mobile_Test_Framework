package com.servet.mobile.core.device;

import java.io.IOException;
import java.util.List;

import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.Platform;

/** Cihaz listesinin kaynağı: yapılandırmadaki devices öncelik kazanır, yerel Android'de yoksa adb. */
public final class DeviceDiscovery {

    /** adb çağrısını dışarıdan verilebilir kılar; testler gerçek adb çalıştırmaz. */
    @FunctionalInterface
    public interface AdbSource {
        List<String> list() throws IOException;
    }

    private DeviceDiscovery() {
    }

    public static List<String> ids(Config config) throws IOException {
        return ids(config, AdbDevices::list);
    }

    public static List<String> ids(Config config, AdbSource adb) throws IOException {
        if (!config.devices().isEmpty()) {
            return config.devices();
        }
        if (config.platform() == Platform.ANDROID && !config.isCloud()) {
            return adb.list();
        }
        // Config bunu zaten ister; buradaki kontrol elle kurulmuş yapılandırmalar içindir
        throw new IllegalStateException("Required config key 'devices' is missing");
    }
}
