package com.kkkxia.gtmachinetips.line.domain;

import static org.junit.Assert.assertEquals;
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
        MachineEntry machine = TestLines.machine(new MachineHost(0, 1, 64, 2), "Centrifuge");
        UUID id = machine.id();
        MachineEntry edited = machine.withRecipe(RecipeCard.derived("new recipe", 960L, 30, ""), 5_000L);

        assertEquals(id, edited.id());
        assertEquals(5_000L, edited.updatedAt());
        assertEquals(2L, edited.revision());
    }
}
