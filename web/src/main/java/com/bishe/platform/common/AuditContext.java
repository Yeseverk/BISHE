package com.bishe.platform.common;

public final class AuditContext {
    private static final ThreadLocal<String> ACTOR = new ThreadLocal<>();

    private AuditContext() {
    }

    public static void bind(String actor) {
        if (actor != null && !actor.isBlank()) {
            ACTOR.set(actor.trim());
        }
    }

    public static String currentActor() {
        String actor = ACTOR.get();
        return actor == null || actor.isBlank() ? "" : actor;
    }

    public static void clear() {
        ACTOR.remove();
    }
}
