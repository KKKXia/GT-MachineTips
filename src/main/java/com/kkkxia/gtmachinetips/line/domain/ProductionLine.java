package com.kkkxia.gtmachinetips.line.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

/**
 * Top-level production line container. It deliberately stores only machines, their fixed recipe, and recorded supply.
 */
public record ProductionLine(UUID id, String name, @Nullable String description, @Nullable List<MachineEntry> machines,
    long createdAt, long updatedAt, long revision) {

    public ProductionLine {
        Objects.requireNonNull(id, "");
        Objects.requireNonNull(name, "");
        description = Objects.toString(description, "");
        machines = machines == null ? List.of() : List.copyOf(machines);
    }

    public static ProductionLine create(String name, String description, long now) {
        return new ProductionLine(UUID.randomUUID(), name, description, List.of(), now, now, 1L);
    }

    public int machineCount() {
        return machines == null ? 0 : machines.size();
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

    public ProductionLine withName(String newName, long now) {
        return new ProductionLine(id, newName, description, machines, createdAt, now, revision + 1L);
    }

    public ProductionLine withDescription(String newDescription, long now) {
        return new ProductionLine(id, name, newDescription, machines, createdAt, now, revision + 1L);
    }

    public ProductionLine withMachines(List<MachineEntry> newMachines, long now) {
        return new ProductionLine(id, name, description, newMachines, createdAt, now, revision + 1L);
    }

    public ProductionLine withTimestampsAndRevision(long newCreatedAt, long newUpdatedAt, long newRevision) {
        return new ProductionLine(id, name, description, machines, newCreatedAt, newUpdatedAt, newRevision);
    }
}
