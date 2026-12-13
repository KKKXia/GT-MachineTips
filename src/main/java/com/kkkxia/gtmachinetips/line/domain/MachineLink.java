package com.kkkxia.gtmachinetips.line.domain;

import java.util.Objects;
import java.util.UUID;

/** Directed upstream/downstream relation between two machines in the same line. */
public record MachineLink(UUID fromMachineId, UUID toMachineId) {

    public MachineLink {
        Objects.requireNonNull(fromMachineId, "");
        Objects.requireNonNull(toMachineId, "");
    }

    public boolean involves(UUID machineId) {
        return fromMachineId.equals(machineId) || toMachineId.equals(machineId);
    }
}
