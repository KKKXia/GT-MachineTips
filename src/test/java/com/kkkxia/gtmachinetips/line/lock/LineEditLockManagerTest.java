package com.kkkxia.gtmachinetips.line.lock;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class LineEditLockManagerTest {

    private final UUID lineId = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Before
    public void clearBefore() {
        LineEditLockManager.clear();
    }

    @After
    public void clearAfter() {
        LineEditLockManager.clear();
    }

    @Test
    public void acquiresOnlyOneEditor() {
        assertTrue(LineEditLockManager.acquire(lineId, alice, "Alice", 0L));
        assertFalse(LineEditLockManager.acquire(lineId, bob, "Bob", 10L));
        assertTrue(LineEditLockManager.acquire(lineId, alice, "Alice", 20L));

        LineEditLockManager.Session session = LineEditLockManager.get(lineId, 20L);
        assertNotNull(session);
        assertEquals(alice, session.playerId());
        assertEquals("Alice", session.playerName());
        assertTrue(LineEditLockManager.isHeldByOther(lineId, bob, 20L));
        assertFalse(LineEditLockManager.isHeldByOther(lineId, alice, 20L));
    }

    @Test
    public void heartbeatKeepsAliveUntilTtl() {
        assertTrue(LineEditLockManager.acquire(lineId, alice, "Alice", 0L));
        assertTrue(LineEditLockManager.heartbeat(lineId, alice, 20_000L));
        assertNotNull(LineEditLockManager.get(lineId, 49_999L));
        assertNull(LineEditLockManager.get(lineId, 50_000L));
        assertFalse(LineEditLockManager.heartbeat(lineId, alice, 50_000L));
    }

    @Test
    public void onlyOwnerCanRelease() {
        assertTrue(LineEditLockManager.acquire(lineId, alice, "Alice", 0L));
        assertFalse(LineEditLockManager.release(lineId, bob));
        assertNotNull(LineEditLockManager.get(lineId, 1L));
        assertTrue(LineEditLockManager.release(lineId, alice));
        assertNull(LineEditLockManager.get(lineId, 1L));
        assertFalse(LineEditLockManager.forceRelease(lineId));
    }

    @Test
    public void releasesAllLocksOfLeavingPlayer() {
        UUID otherLine = UUID.randomUUID();
        UUID thirdLine = UUID.randomUUID();
        assertTrue(LineEditLockManager.acquire(lineId, alice, "Alice", 0L));
        assertTrue(LineEditLockManager.acquire(otherLine, alice, "Alice", 0L));
        assertTrue(LineEditLockManager.acquire(thirdLine, bob, "Bob", 0L));

        List<UUID> released = LineEditLockManager.releasePlayer(alice);
        assertEquals(2, released.size());
        assertTrue(released.contains(lineId));
        assertTrue(released.contains(otherLine));
        assertNotNull(LineEditLockManager.get(thirdLine, 0L));
    }

    @Test
    public void tickAndSnapshotRemoveExpiredSessions() {
        UUID secondLine = UUID.randomUUID();
        assertTrue(LineEditLockManager.acquire(lineId, alice, "Alice", 0L));
        assertTrue(LineEditLockManager.acquire(secondLine, bob, "Bob", 20_000L));

        List<UUID> expired = LineEditLockManager.tick(30_000L);
        assertEquals(List.of(lineId), expired);
        assertEquals(
            1,
            LineEditLockManager.snapshot(30_000L)
                .size());
        assertEquals(
            0,
            LineEditLockManager.snapshot(50_000L)
                .size());
    }
}
