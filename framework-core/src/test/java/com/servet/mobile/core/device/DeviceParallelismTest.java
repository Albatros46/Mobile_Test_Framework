package com.servet.mobile.core.device;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.TestConfigs;

@Tag("unit")
class DeviceParallelismTest {

    @Test
    void localThreadsFollowTheDeviceCountWithAFloorOfOne() {
        Config local = TestConfigs.local(Map.of());

        assertThat(DeviceParallelism.threadsFor(local, 0)).isEqualTo(1);
        assertThat(DeviceParallelism.threadsFor(local, 1)).isEqualTo(1);
        assertThat(DeviceParallelism.threadsFor(local, 5)).isEqualTo(5);
    }

    @Test
    void cloudThreadsAreCappedByTheParallelSetting() {
        Config defaultCap = TestConfigs.cloud(Map.of());
        Config capOfFour = TestConfigs.cloud(Map.of("browserstack.parallel", "4"));

        assertThat(DeviceParallelism.threadsFor(defaultCap, 5)).isEqualTo(2);
        assertThat(DeviceParallelism.threadsFor(defaultCap, 1)).isEqualTo(1);
        assertThat(DeviceParallelism.threadsFor(capOfFour, 3)).isEqualTo(3);
        assertThat(DeviceParallelism.threadsFor(capOfFour, 9)).isEqualTo(4);
    }

    @Test
    void sessionListenerIsRegisteredAndSetsTheCucumberLimitsBeforeTests() {
        // dinleyici launcher oturumu açılırken ServiceLoader ile çalıştı; değerler hazır ve tutarlı
        String parallelism = System.getProperty(DeviceParallelism.PARALLELISM);

        assertThat(parallelism).isNotNull();
        assertThat(Integer.parseInt(parallelism)).isGreaterThanOrEqualTo(1);
        assertThat(System.getProperty(DeviceParallelism.MAX_POOL_SIZE)).isNotNull();
    }
}
