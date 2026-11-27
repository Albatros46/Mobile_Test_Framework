package com.servet.mobile.core.device;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import com.servet.mobile.core.config.CloudDevice;
import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.config.Platform;

/** Senaryoların birer birer ödünç aldığı sabit cihaz kümesi; ödünç alınan cihaz ikinci kez verilmez. */
public final class DevicePool {

    public static final int BASE_SYSTEM_PORT = 8200;
    public static final int BASE_WDA_PORT = 8100;

    private static DevicePool shared;

    private final List<DeviceSlot> slots;
    private final BlockingQueue<DeviceSlot> free;
    private final Map<DeviceSlot, Thread> holders = new ConcurrentHashMap<>();
    private final Duration timeout;

    public DevicePool(List<DeviceSlot> slots, Duration timeout) {
        if (slots.isEmpty()) {
            throw new IllegalArgumentException("A device pool needs at least one device");
        }
        Set<String> udids = new HashSet<>();
        Set<Integer> systemPorts = new HashSet<>();
        Set<Integer> wdaPorts = new HashSet<>();
        for (DeviceSlot slot : slots) {
            if (!udids.add(slot.udid())) {
                throw new IllegalArgumentException("Duplicate udid: " + slot.udid());
            }
            // 0 "port yok" demek; yalnızca gerçek portlar çakışabilir
            if (slot.systemPort() != 0 && !systemPorts.add(slot.systemPort())) {
                throw new IllegalArgumentException("Duplicate systemPort: " + slot.systemPort());
            }
            if (slot.wdaLocalPort() != 0 && !wdaPorts.add(slot.wdaLocalPort())) {
                throw new IllegalArgumentException("Duplicate wdaLocalPort: " + slot.wdaLocalPort());
            }
        }
        this.slots = List.copyOf(slots);
        this.free = new ArrayBlockingQueue<>(slots.size(), true, slots);
        this.timeout = timeout;
    }

    /** Yerel Android slot i için systemPort 8200+i, yerel iOS için wdaLocalPort 8100+i; bulutta port yok. */
    public static List<DeviceSlot> slotsFor(Config config, List<String> ids) {
        List<DeviceSlot> result = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (config.isCloud()) {
                result.add(DeviceSlot.cloud(CloudDevice.parse(id).label()));
            } else if (config.platform() == Platform.ANDROID) {
                result.add(DeviceSlot.android(id, BASE_SYSTEM_PORT + i));
            } else {
                result.add(DeviceSlot.ios(id, BASE_WDA_PORT + i));
            }
        }
        return result;
    }

    public static DevicePool create(Config config, DeviceDiscovery.AdbSource adb) {
        List<String> ids;
        try {
            ids = DeviceDiscovery.ids(config, adb);
        } catch (IOException e) {
            throw new IllegalStateException("Could not list devices: " + e.getMessage(), e);
        }
        if (ids.isEmpty()) {
            throw new IllegalStateException(
                    "No device found: start an emulator or pass -Ddevices=id1,id2 (see adb devices)");
        }
        return new DevicePool(slotsFor(config, ids), Duration.ofSeconds(config.borrowTimeoutSeconds()));
    }

    /** Bu JVM'in havuzu; yapılandırmadan bir kez kurulur. */
    public static synchronized DevicePool shared() {
        if (shared == null) {
            shared = create(Config.current(), AdbDevices::list);
        }
        return shared;
    }

    /** Bir cihaz boşalana kadar bloklar; zamanında boşalmazsa açık mesajla başarısız olur. */
    public DeviceSlot borrow() {
        try {
            DeviceSlot slot = free.poll(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (slot == null) {
                throw new IllegalStateException("No free device after " + timeout.toSeconds() + "s; all "
                        + slots.size() + " device(s) are busy: " + udids()
                        + ". Add devices or raise -Ddevice.borrow.timeout.seconds");
            }
            holders.put(slot, Thread.currentThread());
            return slot;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for a free device", e);
        }
    }

    /** Yuvayı yalnızca onu ödünç alan iş parçacığı geri verebilir. */
    public void release(DeviceSlot slot) {
        if (!holders.remove(slot, Thread.currentThread())) {
            throw new IllegalStateException(slot.udid() + " is not held by thread " + Thread.currentThread().getName());
        }
        free.add(slot);
    }

    public int size() {
        return slots.size();
    }

    public int available() {
        return free.size();
    }

    private List<String> udids() {
        return slots.stream().map(DeviceSlot::udid).toList();
    }
}
