package com.servet.mobile.tests.support;

import java.util.function.Function;

import com.servet.mobile.core.config.Config;
import com.servet.mobile.core.device.DeviceSlot;

import io.appium.java_client.AppiumDriver;

/**
 * Bir senaryonun yapılandırması, ödünç alınan cihazı ve Appium oturumu; PicoContainer senaryo başına bir
 * tane üretir ve kurucudan enjekte eder. Sürücü dışarı verilmez: adımlar yalnızca {@link #page(Function)} ile
 * sayfa nesnesi alır, böylece sürücüye doğrudan dokunamaz.
 */
public final class World {

    private final Config config;
    private DeviceSlot slot;
    private AppiumDriver driver;

    public World() {
        this.config = Config.current();
    }

    public Config config() {
        return config;
    }

    /** Geçerli oturumun sürücüsüyle bir sayfa nesnesi kurar, örneğin {@code world.page(CatalogPage::new)}. */
    public <T> T page(Function<AppiumDriver, T> factory) {
        return factory.apply(requireDriver());
    }

    void start(DeviceSlot slot, AppiumDriver driver) {
        this.slot = slot;
        this.driver = driver;
    }

    boolean hasDriver() {
        return driver != null;
    }

    DeviceSlot slot() {
        return slot;
    }

    /** Hook'ların kanıt ve bulut durumu için; adım sınıfları bu paketin dışındadır ve erişemez. */
    AppiumDriver requireDriver() {
        if (driver == null) {
            throw new IllegalStateException("No Appium session in this scenario");
        }
        return driver;
    }

    /** Oturumu kapatır ve sürücüyü bırakır; ikinci çağrı bir şey yapmaz. */
    void quit() {
        AppiumDriver current = driver;
        driver = null;
        if (current != null) {
            current.quit();
        }
    }
}
