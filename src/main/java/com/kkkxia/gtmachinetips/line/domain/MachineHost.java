package com.kkkxia.gtmachinetips.line.domain;

/**
 * The machine host position. For a multiblock this is the controller.
 */
public record MachineHost(int dimension, int x, int y, int z) {

    public String key() {
        return dimension + ":" + x + ":" + y + ":" + z;
    }

    @Override
    public String toString() {
        return "DIM " + dimension + " (" + x + ", " + y + ", " + z + ")";
    }
}
