package com.kkkxia.gtmachinetips.line;

import java.util.List;
import java.util.UUID;

import com.kkkxia.gtmachinetips.line.domain.EnergySupply;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.MachineLink;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;

public final class TestLines {

    public static final long NOW = 1_000L;

    private TestLines() {}

    public static RecipeCard recipe(String name, long rawEut, int durationTicks) {
        return RecipeCard.derived(name, rawEut, durationTicks, "");
    }

    public static MachineEntry machine(MachineHost host, String name) {
        return machine(host, name, 0, 0);
    }

    public static MachineEntry machine(MachineHost host, String name, int canvasX, int canvasY) {
        return MachineEntry.create(
            host,
            "",
            name,
            "gt.recipe.centrifuge",
            recipe("test recipe", 480L, 60),
            new EnergySupply(512L, 2.0D),
            canvasX,
            canvasY,
            NOW);
    }

    public static MachineLink link(MachineEntry from, MachineEntry to) {
        return new MachineLink(from.id(), to.id());
    }

    public static ProductionLine line(String name, MachineEntry... machines) {
        return new ProductionLine(UUID.randomUUID(), name, "", List.of(machines), List.of(), NOW, NOW, 1L);
    }

    public static ProductionLine lineWithLinks(String name, List<MachineLink> links, MachineEntry... machines) {
        return new ProductionLine(UUID.randomUUID(), name, "", List.of(machines), links, NOW, NOW, 1L);
    }
}
