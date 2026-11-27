package com.servet.mobile.core.device;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.TestConfigs;

@Tag("unit")
class DevicePoolTest {

    private static final Duration LONG_ENOUGH = Duration.ofSeconds(30);
    private static final Config ANDROID = TestConfigs.local(Map.of());
    private static final Config IOS = TestConfigs.local(Map.of("platform", "ios", "devices", "iPhone 15,iPhone 14"));

    private static DevicePool poolOf(String... ids) {
        return new DevicePool(DevicePool.slotsFor(ANDROID, List.of(ids)), LONG_ENOUGH);
    }

    @Test
    void androidSlotsGetSystemPortsStartingAt8200() {
        List<DeviceSlot> slots = DevicePool.slotsFor(ANDROID, List.of("a", "b", "c"));

        assertThat(slots).extracting(DeviceSlot::systemPort).containsExactly(8200, 8201, 8202);
        assertThat(slots).extracting(DeviceSlot::wdaLocalPort).containsOnly(0);
    }

    @Test
    void iosSlotsGetWdaPortsStartingAt8100() {
        List<DeviceSlot> slots = DevicePool.slotsFor(IOS, List.of("iPhone 15", "iPhone 14"));

        assertThat(slots).extracting(DeviceSlot::wdaLocalPort).containsExactly(8100, 8101);
        assertThat(slots).extracting(DeviceSlot::systemPort).containsOnly(0);
    }

    @Test
    void cloudSlotsCarryTheLabelAndNoLocalPorts() {
        Config cloud = TestConfigs.cloud(Map.of());

        List<DeviceSlot> slots = DevicePool.slotsFor(cloud, cloud.devices());

        assertThat(slots).extracting(DeviceSlot::udid).containsExactlyElementsOf(cloud.devices());
        assertThat(slots).allMatch(s -> s.systemPort() == 0 && s.wdaLocalPort() == 0);
        // portsuz yuvalar çakışma sayılmaz
        assertThat(new DevicePool(slots, LONG_ENOUGH).size()).isEqualTo(2);
    }

    @Test
    void duplicateUdidsAndPortsAreRejected() {
        assertThatThrownBy(() -> new DevicePool(
                List.of(DeviceSlot.android("a", 8200), DeviceSlot.android("a", 8201)), LONG_ENOUGH))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Duplicate udid");
        assertThatThrownBy(() -> new DevicePool(
                List.of(DeviceSlot.android("a", 8200), DeviceSlot.android("b", 8200)), LONG_ENOUGH))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Duplicate systemPort");
        assertThatThrownBy(() -> new DevicePool(
                List.of(DeviceSlot.ios("a", 8100), DeviceSlot.ios("b", 8100)), LONG_ENOUGH))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Duplicate wdaLocalPort");
    }

    @Test
    void emptyPoolIsRejected() {
        assertThatThrownBy(() -> new DevicePool(List.of(), LONG_ENOUGH)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void localAndroidPoolIsBuiltFromAdbWhenNoDevicesAreConfigured() {
        DevicePool pool = DevicePool.create(ANDROID, () -> List.of("emulator-5554", "emulator-5556"));

        assertThat(pool.size()).isEqualTo(2);
    }

    @Test
    void configuredDevicesWinOverAdb() {
        Config configured = TestConfigs.local(Map.of("devices", "R58M1234ABC"));

        DevicePool pool = DevicePool.create(configured, () -> {
            throw new IOException("adb must not be called");
        });

        assertThat(pool.size()).isEqualTo(1);
        assertThat(pool.borrow().udid()).isEqualTo("R58M1234ABC");
    }

    @Test
    void noDevicesAtAllFailsWithAHint() {
        assertThatThrownBy(() -> DevicePool.create(ANDROID, List::of))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("No device found");
        assertThatThrownBy(() -> DevicePool.create(ANDROID, () -> {
            throw new IOException("cannot run adb");
        })).isInstanceOf(IllegalStateException.class).hasMessageContaining("cannot run adb");
    }

    @Test
    void borrowTimeoutNamesTheBusyDevices() {
        DevicePool pool = new DevicePool(DevicePool.slotsFor(ANDROID, List.of("emulator-5554")),
                Duration.ofMillis(100));
        DeviceSlot held = pool.borrow();

        assertThatThrownBy(pool::borrow)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No free device")
                .hasMessageContaining("emulator-5554")
                .hasMessageContaining("-Ddevice.borrow.timeout.seconds");

        pool.release(held);
        assertThat(pool.available()).isEqualTo(1);
    }

    @Test
    void onlyTheHolderCanRelease() throws Exception {
        DevicePool pool = poolOf("a");
        DeviceSlot slot = pool.borrow();

        ExecutorService other = Executors.newSingleThreadExecutor();
        try {
            Future<?> attempt = other.submit(() -> pool.release(slot));
            assertThatThrownBy(attempt::get).hasCauseInstanceOf(IllegalStateException.class);
        } finally {
            other.shutdownNow();
        }
        assertThat(pool.available()).isZero();

        pool.release(slot);
        assertThat(pool.available()).isEqualTo(1);
        assertThatThrownBy(() -> pool.release(slot)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void eightThreadsOnThreeDevicesNeverShareADevice() throws Exception {
        int threads = 8;
        DevicePool pool = poolOf("a", "b", "c");
        Map<String, AtomicInteger> holders = new ConcurrentHashMap<>();
        Map<String, AtomicInteger> maxHolders = new ConcurrentHashMap<>();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        List<Future<?>> results = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    for (int round = 0; round < 5; round++) {
                        DeviceSlot slot = pool.borrow();
                        try {
                            int now = holders.computeIfAbsent(slot.udid(), k -> new AtomicInteger()).incrementAndGet();
                            maxHolders.computeIfAbsent(slot.udid(), k -> new AtomicInteger())
                                    .accumulateAndGet(now, Math::max);
                            Thread.sleep(5);
                        } finally {
                            holders.get(slot.udid()).decrementAndGet();
                            pool.release(slot);
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> result : results) {
                result.get(30, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(maxHolders).isNotEmpty();
        assertThat(maxHolders.values()).allMatch(max -> max.get() == 1);
        assertThat(pool.available()).isEqualTo(pool.size()).isEqualTo(3);
    }
}
