package com.kkkxia.gtmachinetips.line.domain;

import java.util.Objects;

/** Captured machine snapshot; it is a draft until the notebook saves it as a MachineEntry. */
public record MachineCandidate(MachineHost host, String machineKey, String machineName, String recipeMapId) {

    public MachineCandidate {
        Objects.requireNonNull(host, "host");
        machineKey = Objects.toString(machineKey, "");
        machineName = Objects.toString(machineName, "");
        recipeMapId = Objects.toString(recipeMapId, "");
    }
}
