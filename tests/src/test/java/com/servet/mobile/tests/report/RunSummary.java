package com.servet.mobile.tests.report;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Koşu özeti: durum başına senaryo sayısı, etiket başına ve toplam. Paralel senaryolar aynı anda
 * bitebilir, bu yüzden kayıt senkronizedir. Yalnızca etiket, durum, platform ve hedef tutar; gizli bilgi yok.
 */
public final class RunSummary {

    private final Map<String, Map<String, Integer>> byTag = new TreeMap<>();
    private final Map<String, Integer> total = new TreeMap<>();

    public synchronized void record(Collection<String> tags, String status) {
        total.merge(status, 1, Integer::sum);
        for (String tag : tags) {
            byTag.computeIfAbsent(tag, key -> new TreeMap<>()).merge(status, 1, Integer::sum);
        }
    }

    /** JSON'a yazılacak kök nesne: platform, hedef, toplam ve etiket başına sayılar. */
    public synchronized Map<String, Object> toMap(String platform, String target) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("platform", platform);
        root.put("target", target);
        root.put("scenarios", sum(total));
        root.put("byStatus", new TreeMap<>(total));
        Map<String, Object> tags = new TreeMap<>();
        byTag.forEach((tag, counts) -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("scenarios", sum(counts));
            entry.put("byStatus", new TreeMap<>(counts));
            tags.put(tag, entry);
        });
        root.put("byTag", tags);
        return root;
    }

    private static int sum(Map<String, Integer> counts) {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }
}
