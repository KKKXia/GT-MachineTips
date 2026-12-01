package com.kkkxia.gtmachinetips.line.capture;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side, in-memory machine capture sessions; they expire after one minute. */
public final class LineCaptureManager {

    public static final long TIMEOUT_MS = 60_000L;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private LineCaptureManager() {}

    public static void begin(UUID playerId, UUID lineId) {
        if (playerId == null || lineId == null) return;
        cleanup();
        SESSIONS.put(playerId, new Session(lineId, System.currentTimeMillis() + TIMEOUT_MS));
    }

    public static Session get(UUID playerId) {
        if (playerId == null) return null;
        cleanup();
        return SESSIONS.get(playerId);
    }

    public static Session consume(UUID playerId) {
        if (playerId == null) return null;
        cleanup();
        return SESSIONS.remove(playerId);
    }

    public static void cancel(UUID playerId) {
        if (playerId != null) SESSIONS.remove(playerId);
    }

    private static void cleanup() {
        long now = System.currentTimeMillis();
        SESSIONS.entrySet()
            .removeIf(
                entry -> entry.getValue()
                    .expiresAt() <= now);
    }

    public record Session(UUID lineId, long expiresAt) {}
}
