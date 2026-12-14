package com.kkkxia.gtmachinetips.line.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagList;

import org.junit.Test;

import com.kkkxia.gtmachinetips.line.TestLines;
import com.kkkxia.gtmachinetips.line.domain.MachineCandidate;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.store.LineNbt;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class LineMessageTest {

    @Test
    public void snapshotRoundTripsLinesAndRevision() {
        ProductionLine line = TestLines.line("Platinum");
        LinesSnapshotMessage original = new LinesSnapshotMessage(LineNbt.writeLines(List.of(line)), 42L);
        ByteBuf buffer = Unpooled.buffer();
        original.toBytes(buffer);

        LinesSnapshotMessage decoded = new LinesSnapshotMessage();
        decoded.fromBytes(buffer);

        assertEquals(42L, decoded.revision());
        NBTTagList lines = decoded.lines();
        assertEquals(1, lines.tagCount());
        assertEquals(
            line.id(),
            LineNbt.readLines(lines, message -> {})
                .get(0)
                .id());
        buffer.release();
    }

    @Test
    public void saveLineRoundTripsTargetAndRequest() {
        ProductionLine line = TestLines.line("Platinum");
        SaveLineMessage original = new SaveLineMessage(line, 7L, 11);
        ByteBuf buffer = Unpooled.buffer();
        original.toBytes(buffer);

        SaveLineMessage decoded = new SaveLineMessage();
        decoded.fromBytes(buffer);

        assertEquals(7L, decoded.targetRevision());
        assertEquals(11, decoded.requestId());
        assertEquals(
            line.name(),
            LineNbt.readLine(decoded.line(), message -> {})
                .name());
        buffer.release();
    }

    @Test
    public void resultMessagesRoundTrip() {
        ProductionLine line = TestLines.line("Platinum");
        SaveLineResultMessage saveOriginal = new SaveLineResultMessage(
            9,
            false,
            LineMessages.STALE,
            LineNbt.writeLine(line),
            3L);
        ByteBuf saveBuffer = Unpooled.buffer();
        saveOriginal.toBytes(saveBuffer);
        SaveLineResultMessage saveDecoded = new SaveLineResultMessage();
        saveDecoded.fromBytes(saveBuffer);
        assertEquals(9, saveDecoded.requestId());
        assertFalse(saveDecoded.success());
        assertEquals(LineMessages.STALE, saveDecoded.messageKey());
        assertEquals(3L, saveDecoded.revision());
        assertEquals(
            line.name(),
            LineNbt.readLine(saveDecoded.line(), message -> {})
                .name());
        saveBuffer.release();

        String lineId = UUID.randomUUID()
            .toString();
        DeleteLineResultMessage deleteOriginal = new DeleteLineResultMessage(9, true, LineMessages.DELETED, lineId, 4L);
        ByteBuf deleteBuffer = Unpooled.buffer();
        deleteOriginal.toBytes(deleteBuffer);
        DeleteLineResultMessage deleteDecoded = new DeleteLineResultMessage();
        deleteDecoded.fromBytes(deleteBuffer);
        assertTrue(deleteDecoded.success());
        assertEquals(LineMessages.DELETED, deleteDecoded.messageKey());
        assertEquals(lineId, deleteDecoded.lineId());
        assertEquals(4L, deleteDecoded.revision());
        deleteBuffer.release();
    }

    @Test
    public void captureMessagesRoundTrip() {
        String lineId = UUID.randomUUID()
            .toString();
        BeginCaptureMessage begin = new BeginCaptureMessage(lineId);
        ByteBuf beginBuffer = Unpooled.buffer();
        begin.toBytes(beginBuffer);
        BeginCaptureMessage beginDecoded = new BeginCaptureMessage();
        beginDecoded.fromBytes(beginBuffer);
        assertEquals(lineId, beginDecoded.lineId());
        beginBuffer.release();

        BeginCaptureResultMessage beginResult = new BeginCaptureResultMessage(
            true,
            LineMessages.CAPTURE_STARTED,
            lineId);
        ByteBuf beginResultBuffer = Unpooled.buffer();
        beginResult.toBytes(beginResultBuffer);
        BeginCaptureResultMessage beginResultDecoded = new BeginCaptureResultMessage();
        beginResultDecoded.fromBytes(beginResultBuffer);
        assertTrue(beginResultDecoded.success());
        assertEquals(LineMessages.CAPTURE_STARTED, beginResultDecoded.messageKey());
        beginResultBuffer.release();

        MachineCandidate candidate = new MachineCandidate(
            new MachineHost(7, 12, 64, 30),
            "gt.blockmachines",
            "Centrifuge",
            "gt.recipe.centrifuge",
            null,
            MachineOverclockProfile.standardSingle(2, 128L, 1));
        CaptureResultMessage capture = new CaptureResultMessage(true, "", lineId, candidate);
        ByteBuf captureBuffer = Unpooled.buffer();
        capture.toBytes(captureBuffer);
        CaptureResultMessage captureDecoded = new CaptureResultMessage();
        captureDecoded.fromBytes(captureBuffer);
        assertEquals(lineId, captureDecoded.lineId());
        assertTrue(captureDecoded.success());
        MachineCandidate decoded = captureDecoded.candidate();
        assertEquals(candidate.host(), decoded.host());
        assertEquals(candidate.machineKey(), decoded.machineKey());
        assertEquals(candidate.machineName(), decoded.machineName());
        assertEquals(candidate.recipeMapId(), decoded.recipeMapId());
        assertEquals(candidate.overclockProfile(), decoded.overclockProfile());
        captureBuffer.release();
    }

    @Test
    public void lineEditMessagesRoundTrip() {
        String lineId = UUID.randomUUID()
            .toString();
        AcquireLineEditMessage acquire = new AcquireLineEditMessage(lineId);
        ByteBuf acquireBuffer = Unpooled.buffer();
        acquire.toBytes(acquireBuffer);
        AcquireLineEditMessage acquireDecoded = new AcquireLineEditMessage();
        acquireDecoded.fromBytes(acquireBuffer);
        assertEquals(lineId, acquireDecoded.lineId());
        acquireBuffer.release();

        ReleaseLineEditMessage release = new ReleaseLineEditMessage(lineId);
        ByteBuf releaseBuffer = Unpooled.buffer();
        release.toBytes(releaseBuffer);
        ReleaseLineEditMessage releaseDecoded = new ReleaseLineEditMessage();
        releaseDecoded.fromBytes(releaseBuffer);
        assertEquals(lineId, releaseDecoded.lineId());
        releaseBuffer.release();

        LineEditHeartbeatMessage heartbeat = new LineEditHeartbeatMessage(lineId);
        ByteBuf heartbeatBuffer = Unpooled.buffer();
        heartbeat.toBytes(heartbeatBuffer);
        LineEditHeartbeatMessage heartbeatDecoded = new LineEditHeartbeatMessage();
        heartbeatDecoded.fromBytes(heartbeatBuffer);
        assertEquals(lineId, heartbeatDecoded.lineId());
        heartbeatBuffer.release();

        LineEditLockStateMessage state = new LineEditLockStateMessage(lineId, "Steve", false, LineMessages.EDIT_LOCKED);
        ByteBuf stateBuffer = Unpooled.buffer();
        state.toBytes(stateBuffer);
        LineEditLockStateMessage stateDecoded = new LineEditLockStateMessage();
        stateDecoded.fromBytes(stateBuffer);
        assertEquals(lineId, stateDecoded.lineId());
        assertTrue(stateDecoded.locked());
        assertEquals("Steve", stateDecoded.ownerName());
        assertFalse(stateDecoded.self());
        assertEquals(LineMessages.EDIT_LOCKED, stateDecoded.messageKey());
        stateBuffer.release();
    }

    @Test
    public void mapsValidationCodesToKeys() {
        assertEquals(LineMessages.NAME_EMPTY, LineMessages.keyForCode("line.name.empty"));
        assertEquals(LineMessages.STALE, LineMessages.keyForCode("line.revision.stale"));
        assertEquals(LineMessages.LIMIT, LineMessages.keyForCode("line.limit.lines"));
        assertEquals(LineMessages.MACHINE_CANVAS_INVALID, LineMessages.keyForCode("line.machine.canvas.invalid"));
        assertEquals(LineMessages.LINKS_TOO_MANY, LineMessages.keyForCode("line.links.too_many"));
        assertEquals(LineMessages.LINK_INVALID, LineMessages.keyForCode("line.link.duplicate"));
        assertEquals(LineMessages.LINK_CYCLE, LineMessages.keyForCode("line.link.cycle"));
        assertEquals(LineMessages.EDIT_LOCKED, LineMessages.keyForCode("line.edit_locked"));
        assertEquals(LineMessages.ERROR, LineMessages.keyForCode("unexpected.code"));
    }
}
