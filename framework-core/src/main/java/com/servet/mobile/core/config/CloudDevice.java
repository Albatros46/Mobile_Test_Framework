package com.servet.mobile.core.config;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Bir BrowserStack cihazı ve üzerinde koşacağı işletim sistemi sürümü. */
public record CloudDevice(String name, String osVersion) {

    private static final Pattern VERSION = Pattern.compile("\\d+(\\.\\d+)*");

    public CloudDevice {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Device name must not be blank");
        }
        if (osVersion == null || !VERSION.matcher(osVersion).matches()) {
            throw new IllegalArgumentException("Bad OS version for " + name + ": " + osVersion);
        }
    }

    /** Her girdi "ad:sürüm" biçimindedir, örn. "Google Pixel 8:14.0". */
    public static List<CloudDevice> parseList(List<String> entries) {
        if (entries == null || entries.isEmpty()) {
            throw new IllegalArgumentException("Cloud device list is empty; use name:osVersion");
        }
        List<CloudDevice> devices = new ArrayList<>();
        for (String entry : entries) {
            devices.add(parse(entry));
        }
        return List.copyOf(devices);
    }

    /** Sürüm son iki noktadan sonra gelir; cihaz adında iki nokta olabilir. */
    public static CloudDevice parse(String token) {
        String entry = token == null ? "" : token.trim();
        int colon = entry.lastIndexOf(':');
        if (colon <= 0 || colon == entry.length() - 1) {
            throw new IllegalArgumentException("Bad device entry '" + entry + "'; expected name:osVersion");
        }
        return new CloudDevice(entry.substring(0, colon).trim(), entry.substring(colon + 1).trim());
    }

    /** Ayrıştırıcının kabul ettiği metin; havuz yuvası cihazı düz string olarak taşır. */
    public String label() {
        return name + ":" + osVersion;
    }
}
