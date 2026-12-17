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
            null,
            MachineOverclockProfile.unknown(),
            first.recipe(),
            first.energy(),
            0,
            0,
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
            null,
            MachineOverclockProfile.unknown(),
            bad,
            new EnergySupply(32L, 1.0D),
            0,
            0,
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
            List.of(),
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

    @Test
    public void rejectsCanvasPositionOutsideBounds() {
        MachineEntry tooFar = TestLines
            .machine(new MachineHost(0, 1, 64, 2), "Centrifuge", LineValidation.MAX_CANVAS_COORD + 1, 0);
        assertTrue(
            LineValidation.validate(TestLines.line("Platinum", tooFar))
                .contains("line.machine.canvas.invalid"));
    }

    @Test
    public void acceptsValidLinkGraph() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Grinder");
        MachineEntry second = TestLines.machine(new MachineHost(0, 2, 64, 2), "Centrifuge");
        MachineEntry third = TestLines.machine(new MachineHost(0, 3, 64, 2), "Washer");
        ProductionLine line = TestLines.lineWithLinks(
            "Platinum",
            List.of(TestLines.link(first, second), TestLines.link(first, third), TestLines.link(second, third)),
            first,
            second,
            third);
        assertTrue(
            LineValidation.validate(line)
                .isEmpty());
    }

    @Test
    public void rejectsSelfLinks() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Grinder");
        ProductionLine line = TestLines.lineWithLinks("Platinum", List.of(TestLines.link(first, first)), first);
        assertTrue(
            LineValidation.validate(line)
                .contains("line.link.self"));
    }

    @Test
    public void rejectsDuplicateLinks() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Grinder");
        MachineEntry second = TestLines.machine(new MachineHost(0, 2, 64, 2), "Centrifuge");
        ProductionLine line = TestLines.lineWithLinks(
            "Platinum",
            List.of(TestLines.link(first, second), TestLines.link(first, second)),
            first,
            second);
        assertTrue(
            LineValidation.validate(line)
                .contains("line.link.duplicate"));
    }

    @Test
    public void rejectsLinksToMissingMachines() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Grinder");
        MachineLink missing = new MachineLink(first.id(), UUID.randomUUID());
        ProductionLine line = TestLines.lineWithLinks("Platinum", List.of(missing), first);
        assertTrue(
            LineValidation.validate(line)
                .contains("line.link.machine_missing"));
    }

    @Test
    public void rejectsCyclicLinks() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 1, 64, 2), "Grinder");
        MachineEntry second = TestLines.machine(new MachineHost(0, 2, 64, 2), "Centrifuge");
        ProductionLine line = TestLines.lineWithLinks(
            "Platinum",
            List.of(TestLines.link(first, second), TestLines.link(second, first)),
            first,
            second);
        assertTrue(
            LineValidation.validate(line)
                .contains("line.link.cycle"));
    }

    @Test
    public void rejectsTooManyLinks() {
        List<MachineEntry> machines = new ArrayList<>();
        for (int i = 0; i < 46; i++) {
            machines.add(TestLines.machine(new MachineHost(0, i, 64, 0), "Machine " + i));
        }
        List<MachineLink> links = new ArrayList<>();
        for (int from = 0; from < machines.size(); from++) {
            for (int to = from + 1; to < machines.size(); to++) {
                links.add(TestLines.link(machines.get(from), machines.get(to)));
            }
        }
        ProductionLine line = TestLines.lineWithLinks("Large", links, machines.toArray(new MachineEntry[0]));
        assertTrue(
            LineValidation.validate(line)
                .contains("line.links.too_many"));
    }
}
