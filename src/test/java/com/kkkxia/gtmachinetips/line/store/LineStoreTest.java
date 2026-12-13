package com.kkkxia.gtmachinetips.line.store;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import org.junit.Test;

import com.kkkxia.gtmachinetips.line.TestLines;
import com.kkkxia.gtmachinetips.line.domain.LineValidation;
import com.kkkxia.gtmachinetips.line.domain.LineValidationException;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.MachineLink;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;

public class LineStoreTest {

    @Test
    public void savesAndIndexesNewLine() {
        AtomicLong clock = new AtomicLong(2_000L);
        LineStore store = new LineStore("test", clock::get);
        MachineHost host = new MachineHost(0, 12, 64, 30);
        ProductionLine line = TestLines.line("铂处理线", TestLines.machine(host, "离心机"));

        ProductionLine saved = store.saveLine(line, 0L);

        assertEquals(1L, saved.revision());
        assertEquals(1L, store.getStoreRevision());
        assertEquals(2_000L, saved.updatedAt());
        assertEquals(
            line.id(),
            store.getLine(line.id())
                .id());
        assertNotNull(store.getLineByHost(host));
        assertEquals(
            1024.0D,
            store.getLine(line.id())
                .totalEut(),
            0.0001D);
    }

    @Test
    public void incrementsLineRevisionAndRejectsStaleWrites() {
        LineStore store = new LineStore("test", () -> 2_000L);
        ProductionLine line = TestLines.line("A");
        ProductionLine saved = store.saveLine(line, 0L);

        ProductionLine renamed = saved.withName("B", 3_000L);
        ProductionLine updated = store.saveLine(renamed, saved.revision());
        assertEquals(2L, updated.revision());
        assertEquals(2L, store.getStoreRevision());
        assertEquals("B", updated.name());

        LineValidationException stale = assertThrows(
            LineValidationException.class,
            () -> store.saveLine(renamed, saved.revision()));
        assertEquals("line.revision.stale", stale.code());
    }

    @Test
    public void rejectsHostOwnedByAnotherLine() {
        LineStore store = new LineStore("test", () -> 2_000L);
        MachineHost host = new MachineHost(0, 1, 64, 2);
        store.saveLine(TestLines.line("A", TestLines.machine(host, "Centrifuge")), 0L);
        ProductionLine other = TestLines.line("B", TestLines.machine(host, "Centrifuge"));

        LineValidationException conflict = assertThrows(LineValidationException.class, () -> store.saveLine(other, 0L));
        assertEquals("line.machine.host_in_other_line", conflict.code());
    }

    @Test
    public void deletesOnlyWithMatchingRevision() {
        LineStore store = new LineStore("test", () -> 2_000L);
        MachineHost host = new MachineHost(0, 1, 64, 2);
        ProductionLine saved = store.saveLine(TestLines.line("A", TestLines.machine(host, "Centrifuge")), 0L);

        LineValidationException stale = assertThrows(
            LineValidationException.class,
            () -> store.deleteLine(saved.id(), saved.revision() + 1L));
        assertEquals("line.revision.stale", stale.code());

        ProductionLine removed = store.deleteLine(saved.id(), saved.revision());
        assertEquals(saved.id(), removed.id());
        assertEquals(2L, store.getStoreRevision());
        assertNull(store.getLine(saved.id()));
        assertNull(store.getLineByHost(host));
    }

    @Test
    public void updatesMachineRevisionWhenContentChanges() {
        AtomicLong clock = new AtomicLong(2_000L);
        LineStore store = new LineStore("test", clock::get);
        MachineHost host = new MachineHost(0, 1, 64, 2);
        MachineEntry machine = TestLines.machine(host, "Centrifuge");
        ProductionLine saved = store.saveLine(TestLines.line("A", machine), 0L);

        clock.set(4_000L);
        MachineEntry changed = machine.withRecipe(RecipeCard.derived("new recipe", 960L, 30, ""), 4_000L);
        ProductionLine submitted = saved.withMachines(List.of(changed), 4_000L);
        ProductionLine updated = store.saveLine(submitted, saved.revision());

        MachineEntry storedMachine = updated.findMachine(host)
            .orElseThrow(AssertionError::new);
        assertEquals(2L, storedMachine.revision());
        assertEquals(4_000L, storedMachine.updatedAt());
        assertEquals(
            960L,
            storedMachine.recipe()
                .rawEut());
    }

    @Test
    public void persistsCanvasPositionsAndLinks() {
        LineStore store = new LineStore("test", () -> 2_000L);
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Grinder", 10, 56);
        MachineEntry second = TestLines.machine(new MachineHost(0, 2, 64, 3), "Centrifuge", 138, 4);
        MachineLink link = TestLines.link(first, second);
        ProductionLine saved = store.saveLine(TestLines.lineWithLinks("A", List.of(link), first, second), 0L);

        assertEquals(
            10,
            saved.findMachine(first.id())
                .orElseThrow(AssertionError::new)
                .canvasX());
        assertEquals(1, saved.linkCount());
        assertEquals(
            link,
            saved.links()
                .get(0));

        NBTTagCompound tag = new NBTTagCompound();
        store.writeToNBT(tag);
        LineStore loaded = new LineStore("test", () -> 9_000L);
        loaded.readFromNBT(tag);
        ProductionLine decoded = loaded.getLine(saved.id());
        assertNotNull(decoded);
        assertEquals(
            56,
            decoded.findMachine(first.id())
                .orElseThrow(AssertionError::new)
                .canvasY());
        assertEquals(1, decoded.linkCount());
        assertEquals(
            link,
            decoded.links()
                .get(0));
    }

    @Test
    public void layoutChangeBumpsMachineRevision() {
        AtomicLong clock = new AtomicLong(2_000L);
        LineStore store = new LineStore("test", clock::get);
        MachineEntry machine = TestLines.machine(new MachineHost(0, 1, 64, 2), "Centrifuge", 10, 56);
        ProductionLine saved = store.saveLine(TestLines.line("A", machine), 0L);

        clock.set(4_000L);
        MachineEntry moved = machine.withCanvasPosition(138, 4, 4_000L);
        ProductionLine updated = store.saveLine(saved.withMachines(List.of(moved), 4_000L), saved.revision());

        MachineEntry stored = updated.findMachine(machine.id())
            .orElseThrow(AssertionError::new);
        assertEquals(138, stored.canvasX());
        assertEquals(4, stored.canvasY());
        assertEquals(2L, stored.revision());
        assertEquals(4_000L, stored.updatedAt());
    }

    @Test
    public void rejectsCyclicLinksOnSave() {
        LineStore store = new LineStore("test", () -> 2_000L);
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Grinder");
        MachineEntry second = TestLines.machine(new MachineHost(0, 2, 64, 3), "Centrifuge");
        ProductionLine line = TestLines
            .lineWithLinks("A", List.of(TestLines.link(first, second), TestLines.link(second, first)), first, second);

        LineValidationException error = assertThrows(LineValidationException.class, () -> store.saveLine(line, 0L));
        assertEquals("line.link.cycle", error.code());
    }

    @Test
    public void rejectsDanglingLinksOnSave() {
        LineStore store = new LineStore("test", () -> 2_000L);
        MachineEntry machine = TestLines.machine(new MachineHost(0, 1, 64, 2), "Grinder");
        ProductionLine line = TestLines
            .lineWithLinks("A", List.of(new MachineLink(machine.id(), UUID.randomUUID())), machine);

        LineValidationException error = assertThrows(LineValidationException.class, () -> store.saveLine(line, 0L));
        assertEquals("line.link.machine_missing", error.code());
    }

    @Test
    public void nbtRoundTripsAndSkipsMalformedLines() {
        LineStore store = new LineStore("test", () -> 2_000L);
        ProductionLine saved = store
            .saveLine(TestLines.line("铂处理线", TestLines.machine(new MachineHost(0, 1, 64, 2), "离心机")), 0L);

        NBTTagCompound tag = new NBTTagCompound();
        store.writeToNBT(tag);
        NBTTagList lineTags = tag.getTagList("lines", Constants.NBT.TAG_COMPOUND);
        NBTTagList withBroken = new NBTTagList();
        for (int i = 0; i < lineTags.tagCount(); i++) {
            withBroken.appendTag(lineTags.getCompoundTagAt(i));
        }
        withBroken.appendTag(new NBTTagCompound());
        tag.setTag("lines", withBroken);

        LineStore loaded = new LineStore("test", () -> 9_000L);
        loaded.readFromNBT(tag);

        assertEquals(1, loaded.getLineCount());
        assertEquals(store.getStoreRevision(), loaded.getStoreRevision());
        ProductionLine decoded = loaded.getLine(saved.id());
        assertNotNull(decoded);
        assertEquals("铂处理线", decoded.name());
        assertEquals(1, decoded.machineCount());
        assertEquals(saved.revision(), decoded.revision());
    }

    @Test
    public void enforcesMaximumLineCount() {
        LineStore store = new LineStore("test", () -> 2_000L);
        for (int i = 0; i < LineValidation.MAX_LINES; i++) {
            store.saveLine(TestLines.line("Line " + i), 0L);
        }

        LineValidationException limit = assertThrows(
            LineValidationException.class,
            () -> store.saveLine(TestLines.line("Overflow"), 0L));
        assertEquals("line.limit.lines", limit.code());
    }

    @Test
    public void doesNotLoadUnsupportedSchemaVersion() {
        LineStore store = new LineStore("test", () -> 2_000L);
        store.saveLine(TestLines.line("A"), 0L);

        NBTTagCompound tag = new NBTTagCompound();
        store.writeToNBT(tag);
        tag.setInteger("version", LineStore.SCHEMA_VERSION + 1);

        LineStore loaded = new LineStore("test", () -> 9_000L);
        loaded.readFromNBT(tag);
        assertEquals(0, loaded.getLineCount());
    }
}
