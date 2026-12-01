package com.kkkxia.gtmachinetips.line.capture;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.UUID;

import org.junit.Test;

public class LineCaptureManagerTest {

    @Test
    public void keepsAndConsumesASession() {
        UUID player = UUID.randomUUID();
        UUID line = UUID.randomUUID();

        LineCaptureManager.begin(player, line);
        LineCaptureManager.Session session = LineCaptureManager.get(player);
        assertNotNull(session);
        assertEquals(line, session.lineId());

        assertEquals(session, LineCaptureManager.consume(player));
        assertNull(LineCaptureManager.get(player));
    }

    @Test
    public void cancelsASession() {
        UUID player = UUID.randomUUID();
        LineCaptureManager.begin(player, UUID.randomUUID());
        LineCaptureManager.cancel(player);
        assertNull(LineCaptureManager.get(player));
    }
}
