package com.kkkxia.gtmachinetips.line.lock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Server-side, in-memory edit lock: one editor per production line. */
public final class LineEditLockManager {

    public static final long TTL_MS = 30_000L;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private LineEditLockManager() {}

    public static boolean acquire(UUID lineId, UUID playerId, String playerName, long now) {
        if (lineId == null || playerId == null) return false;
        Session current = get(lineId, now);
        if (current != null && !current.playerId()
            .equals(playerId)) {
            return false;
        }
        SESSIONS.put(lineId, new Session(playerId, Objects.toString(playerName, ""), now));
        return true;
    }

    public static Session get(UUID lineId, long now) {
        if (lineId == null) return null;
        Session session = SESSIONS.get(lineId);
        if (session == null || now - session.lastHeartbeat() >= TTL_MS) return null;
        return session;
    }

    public static boolean heartbeat(UUID lineId, UUID playerId, long now) {
        Session current = get(lineId, now);
        if (current == null || !current.playerId()
            .equals(playerId)) {
            return false;
        }
        SESSIONS.put(lineId, new Session(current.playerId(), current.playerName(), now));
        return true;
    }

    public static boolean release(UUID lineId, UUID playerId) {
        Session current = SESSIONS.get(lineId);
        if (current == null || !current.playerId()
            .equals(playerId)) {
            return false;
        }
        SESSIONS.remove(lineId);
        return true;
    }

    public static boolean forceRelease(UUID lineId) {
        return lineId != null && SESSIONS.remove(lineId) != null;
    }

    public static List<UUID> releasePlayer(UUID playerId) {
        List<UUID> released = new ArrayList<>();
        Iterator<Map.Entry<UUID, Session>> iterator = SESSIONS.entrySet()
            .iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Session> entry = iterator.next();
            if (entry.getValue()
                .playerId()
                .equals(playerId)) {
                released.add(entry.getKey());
                iterator.remove();
            }
        }
        return released;
    }

    public static List<UUID> tick(long now) {
        List<UUID> expired = new ArrayList<>();
        Iterator<Map.Entry<UUID, Session>> iterator = SESSIONS.entrySet()
            .iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Session> entry = iterator.next();
            if (now - entry.getValue()
                .lastHeartbeat() >= TTL_MS) {
                expired.add(entry.getKey());
                iterator.remove();
            }
        }
        return expired;
    }

    public static Map<UUID, Session> snapshot(long now) {
        Map<UUID, Session> snapshot = new HashMap<>();
        for (Map.Entry<UUID, Session> entry : SESSIONS.entrySet()) {
            if (now - entry.getValue()
                .lastHeartbeat() < TTL_MS) {
                snapshot.put(entry.getKey(), entry.getValue());
            }
        }
        return snapshot;
    }

    public static boolean isHeldByOther(UUID lineId, UUID playerId, long now) {
        Session current = get(lineId, now);
        return current != null && !current.playerId()
            .equals(playerId);
    }

    public static void clear() {
        SESSIONS.clear();
    }

    public record Session(UUID playerId, String playerName, long lastHeartbeat) {}
}
