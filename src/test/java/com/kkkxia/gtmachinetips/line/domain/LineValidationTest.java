package com.kkkxia.gtmachinetips.line.domain;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.Test;

import com.kkkxia.gtmachinetips.line.TestLines;

public class LineValidationTest {

    @Test
    public void acceptsValidLine() {
        assertTrue(
            LineValidation.validate(TestLines.line("Platinum"))
                .isEmpty());
    }

    @Test
    public void rejectsEmptyNameAndDuplicateHosts() {
        ProductionLine unnamed = new ProductionLine(
            UUID.randomUUID(),
            "  ",
            "",
            List.of(),
            TestLines.NOW,
            TestLines.NOW,
            1L);
        assertTrue(
            LineValidation.validate(unnamed)
                .contains("line.name.empty"));

        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Centrifuge");
        MachineEntry duplicate = TestLines.machine(new MachineHost(0, 1, 64, 2), "Centrifuge");
        ProductionLine duplicates = TestLines.line("Platinum", first, duplicate);
        assertTrue(
            LineValidation.validate(duplicates)
                .contains("line.machine.duplicate_host"));
    }

    @Test
    public void rejectsDuplicateMachineIds() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Centrifuge");
        MachineEntry duplicateId = new MachineEntry(
            first.id(),
            new MachineHost(0, 2, 64, 2),
            first.machineKey(),
            "Washer",
            "",
            first.recipe(),
            first.energy(),
            TestLines.NOW,
            TestLines.NOW,
            1L);
        ProductionLine line = TestLines.line("Platinum", first, duplicateId);
        assertTrue(
            LineValidation.validate(line)
                .contains("line.machine.duplicate_id"));
    }

    @Test
    public void rejectsInvalidRecipeFields() {
        RecipeCard bad = new RecipeCard("", -1L, 0, VoltageTier.ULV, "");
        MachineEntry machine = new MachineEntry(
            UUID.randomUUID(),
            new MachineHost(0, 1, 64, 2),
            "",
            "Centrifuge",
            "",
            bad,
            new EnergySupply(32L, 1.0D),
            TestLines.NOW,
            TestLines.NOW,
            1L);
        List<String> errors = LineValidation.validate(TestLines.line("Platinum", machine));
        assertTrue(errors.contains("line.recipe.name.empty"));
        assertTrue(errors.contains("line.recipe.raw_eut.invalid"));
        assertTrue(errors.contains("line.recipe.duration.invalid"));
    }

    @Test
    public void rejectsTooManyMachines() {
        List<MachineEntry> machines = new ArrayList<>();
        for (int i = 0; i <= LineValidation.MAX_MACHINES_PER_LINE; i++) {
            machines.add(TestLines.machine(new MachineHost(0, i, 64, 0), "Centrifuge"));
        }
        ProductionLine line = new ProductionLine(
            UUID.randomUUID(),
            "Large",
            "",
            machines,
            TestLines.NOW,
            TestLines.NOW,
            1L);
        assertTrue(
            LineValidation.validate(line)
                .contains("line.machines.too_many"));
        assertFalse(
            LineValidation.validate(line)
                .isEmpty());
    }
}
