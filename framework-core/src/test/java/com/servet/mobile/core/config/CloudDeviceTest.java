package com.servet.mobile.core.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CloudDeviceTest {

    @Test
    void parsesTheDefaultDeviceList() {
        List<String> entries = List.of(Config.DEFAULT_ANDROID_CLOUD_DEVICES.split(","));

        assertThat(CloudDevice.parseList(entries)).containsExactly(
                new CloudDevice("Samsung Galaxy S23", "13.0"), new CloudDevice("Google Pixel 8", "14.0"));
    }

    @Test
    void whitespaceAroundEntriesIsIgnored() {
        assertThat(CloudDevice.parseList(List.of(" Google Pixel 8 : 14.0 ", "OnePlus 9:11.0")))
                .extracting(CloudDevice::name).containsExactly("Google Pixel 8", "OnePlus 9");
    }

    @Test
    void emptyListIsRejected() {
        assertThatThrownBy(() -> CloudDevice.parseList(List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CloudDevice.parseList(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void malformedEntriesAreRejected() {
        for (String bad : new String[] {"Pixel 8", ":14.0", "Pixel 8:", "Pixel 8:abc", "", null}) {
            assertThatThrownBy(() -> CloudDevice.parse(bad)).as(String.valueOf(bad))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void labelRoundTripsThroughParse() {
        CloudDevice device = new CloudDevice("Samsung Galaxy S23", "13.0");

        assertThat(CloudDevice.parse(device.label())).isEqualTo(device);
    }
}
