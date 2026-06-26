package com.bishe.platform.service;

import java.util.Locale;
import java.util.UUID;

public final class IdGenerator {
    private IdGenerator() {
    }

    public static String next(String prefix) {
        String normalizedPrefix = prefix == null || prefix.isBlank() ? "ID" : prefix.trim().toUpperCase(Locale.ROOT);
        String timestamp = Long.toString(System.currentTimeMillis(), 36).toUpperCase(Locale.ROOT);
        String random = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        return normalizedPrefix + "-" + timestamp + "-" + random;
    }
}
