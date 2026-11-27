package com.servet.mobile.core.device;

import java.io.IOException;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import com.servet.mobile.core.config.Config;

/**
 * Cucumber'ın iş parçacığı sayısını cihaz sayısına bağlar: test keşfinden önce sabit paralelliği
 * havuz boyutuna ayarlar (hiç cihaz yoksa 1; bulutta browserstack.parallel ile sınırlı).
 * Komut satırından gelen -Dcucumber.execution.parallel.config.fixed.parallelism olduğu gibi kalır.
 */
public final class DeviceParallelism implements LauncherSessionListener {

    static final String PARALLELISM = "cucumber.execution.parallel.config.fixed.parallelism";
    static final String MAX_POOL_SIZE = "cucumber.execution.parallel.config.fixed.max-pool-size";

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        if (System.getProperty(PARALLELISM) != null) {
            return;
        }
        String threads = String.valueOf(currentThreads());
        System.setProperty(PARALLELISM, threads);
        System.setProperty(MAX_POOL_SIZE, threads);
    }

    /** Yerelde cihaz sayısı kadar, bulutta üst sınırı aşmayacak şekilde; en az bir. */
    static int threadsFor(Config config, int deviceCount) {
        return config.isCloud() ? Config.threads(deviceCount, config.parallel()) : Math.max(1, deviceCount);
    }

    private static int currentThreads() {
        try {
            Config config = Config.current();
            return threadsFor(config, DeviceDiscovery.ids(config).size());
        } catch (IOException | RuntimeException e) {
            // adb yok, cihaz yok veya hatalı ayar: tek iş parçacığı; gerçek sorunu senaryo başına hook bildirir
            return 1;
        }
    }
}
