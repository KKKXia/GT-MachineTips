package com.kkkxia.gtmachinetips.line.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.Test;

import com.kkkxia.gtmachinetips.line.TestLines;

public class ProductionLineTest {

    @Test
    public void totalsAndMachineLookupAreDerivedFromMachines() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Centrifuge");
        MachineEntry second = TestLines.machine(new MachineHost(0, 3, 64, 4), "Centrifuge");
        ProductionLine line = TestLines.line("Platinum", first, second);

        assertEquals(2, line.machineCount());
        assertEquals(2048.0D, line.totalEut(), 0.0001D);
        assertTrue(
            line.findMachine(new MachineHost(0, 1, 64, 2))
                .isPresent());
        assertTrue(
            line.findMachine(new MachineHost(0, 9, 64, 9))
                .isEmpty());
        assertTrue(
            line.findMachine(first.id())
                .isPresent());
    }

    @Test
    public void updatesCreateNewRevisionsAndKeepMachineListStable() {
        MachineEntry machine = TestLines.machine(new MachineHost(0, 1, 64, 2), "Centrifuge");
        ProductionLine line = TestLines.line("Platinum", machine);

        ProductionLine renamed = line.withName("Platinum v2", 2_000L);
        assertEquals("Platinum v2", renamed.name());
        assertEquals(2L, renamed.revision());
        assertEquals(line.machines(), renamed.machines());

        ProductionLine withMachines = line.withMachines(List.of(machine), 3_000L);
        assertEquals(2L, withMachines.revision());
    }

    @Test
    public void machineIdsAreStableAcrossEdits() {
        MachineEntry machine = TestLines.machine(new MachineHost(0, 1, 64, 2), "Centrifuge", 10, 56);
        UUID id = machine.id();
        MachineEntry edited = machine.withRecipe(RecipeCard.derived("new recipe", 960L, 30, ""), 5_000L);

        assertEquals(id, edited.id());
        assertEquals(5_000L, edited.updatedAt());
        assertEquals(2L, edited.revision());
        assertEquals(10, edited.canvasX());
        assertEquals(56, edited.canvasY());
    }

    @Test
    public void canvasMoveChangesRevisionAndContent() {
        MachineEntry machine = TestLines.machine(new MachineHost(0, 1, 64, 2), "Centrifuge", 10, 56);
        MachineEntry moved = machine.withCanvasPosition(138, 4, 5_000L);

        assertEquals(machine.id(), moved.id());
        assertEquals(138, moved.canvasX());
        assertEquals(4, moved.canvasY());
        assertEquals(2L, moved.revision());
        assertFalse(machine.sameContent(moved));
    }

    @Test
    public void linksAreKeptAcrossLineEditsAndMachinesCanBeRemoved() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Grinder");
        MachineEntry second = TestLines.machine(new MachineHost(0, 2, 64, 3), "Centrifuge");
        MachineLink link = TestLines.link(first, second);
        ProductionLine line = TestLines.lineWithLinks("Platinum", List.of(link), first, second);

        assertEquals(1, line.linkCount());
        assertEquals(
            List.of(link),
            line.withName("Renamed", 2_000L)
                .links());
        assertEquals(
            List.of(link),
            line.withMachines(List.of(first, second), 2_000L)
                .links());

        ProductionLine withoutFirst = line.withoutMachine(first.id(), 3_000L);
        assertEquals(1, withoutFirst.machineCount());
        assertEquals(0, withoutFirst.linkCount());
        assertTrue(
            withoutFirst.findMachine(first.id())
                .isEmpty());
        assertTrue(
            withoutFirst.findMachine(second.id())
                .isPresent());
    }

    @Test
    public void linksCanBeReplacedWithANewRevision() {
        ProductionLine line = TestLines.line("Platinum");
        ProductionLine withLinks = line.withLinks(List.of(), 2_000L);

        assertEquals(0, withLinks.linkCount());
        assertEquals(2L, withLinks.revision());
        assertTrue(
            line.withMachinesAndLinks(List.of(), List.of(), 3_000L)
                .links()
                .isEmpty());
    }
}
