package com.kkkxia.gtmachinetips.line.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

/**
 * Top-level production line container. It stores machines, their fixed recipe, recorded supply, and the authored
 * upstream/downstream links.
 */
public record ProductionLine(UUID id, String name, @Nullable String description, @Nullable List<MachineEntry> machines,
    @Nullable List<MachineLink> links, long createdAt, long updatedAt, long revision) {

    public ProductionLine {
        Objects.requireNonNull(id, "");
        Objects.requireNonNull(name, "");
        description = Objects.toString(description, "");
        machines = machines == null ? List.of() : List.copyOf(machines);
        links = links == null ? List.of() : List.copyOf(links);
    }

    public static ProductionLine create(String name, String description, long now) {
        return new ProductionLine(UUID.randomUUID(), name, description, List.of(), List.of(), now, now, 1L);
    }

    public int machineCount() {
        return machines == null ? 0 : machines.size();
    }

    public int linkCount() {
        return links == null ? 0 : links.size();
    }

    // TODO : There is a risk of numerical overflow
    public double totalEut() {
        if (machines == null) {
            return 0.0D;
        }

        double total = 0.0D;
        for (MachineEntry machine : machines) {
            total += machine.energy()
                .eut();
        }
        return total;
    }

    public Optional<MachineEntry> findMachine(MachineHost host) {
        if (machines == null) {
            return Optional.empty();
        }

        for (MachineEntry machine : machines) {
            if (machine.host()
                .equals(host)) {
                return Optional.of(machine);
            }
        }
        return Optional.empty();
    }

    public Optional<MachineEntry> findMachine(UUID machineId) {
        if (machines == null) {
            return Optional.empty();
        }

        for (MachineEntry machine : machines) {
            if (machine.id()
                .equals(machineId)) {
                return Optional.of(machine);
            }
        }
        return Optional.empty();
    }

    public ProductionLine withName(String newName, long now) {
        return new ProductionLine(id, newName, description, machines, links, createdAt, now, revision + 1L);
    }

    public ProductionLine withDescription(String newDescription, long now) {
        return new ProductionLine(id, name, newDescription, machines, links, createdAt, now, revision + 1L);
    }

    public ProductionLine withMachines(List<MachineEntry> newMachines, long now) {
        return new ProductionLine(id, name, description, newMachines, links, createdAt, now, revision + 1L);
    }

    public ProductionLine withLinks(List<MachineLink> newLinks, long now) {
        return new ProductionLine(id, name, description, machines, newLinks, createdAt, now, revision + 1L);
    }

    public ProductionLine withMachinesAndLinks(List<MachineEntry> newMachines, List<MachineLink> newLinks, long now) {
        return new ProductionLine(id, name, description, newMachines, newLinks, createdAt, now, revision + 1L);
    }

    public ProductionLine withoutMachine(UUID machineId, long now) {
        List<MachineEntry> newMachines = new ArrayList<>();
        for (MachineEntry machine : machines) {
            if (!machine.id()
                .equals(machineId)) {
                newMachines.add(machine);
            }
        }
        List<MachineLink> newLinks = new ArrayList<>();
        for (MachineLink link : links) {
            if (!link.involves(machineId)) {
                newLinks.add(link);
            }
        }
        return new ProductionLine(id, name, description, newMachines, newLinks, createdAt, now, revision + 1L);
    }

    public ProductionLine withTimestampsAndRevision(long newCreatedAt, long newUpdatedAt, long newRevision) {
        return new ProductionLine(id, name, description, machines, links, newCreatedAt, newUpdatedAt, newRevision);
    }
}
