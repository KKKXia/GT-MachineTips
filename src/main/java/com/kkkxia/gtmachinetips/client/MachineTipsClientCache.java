package com.kkkxia.gtmachinetips.client;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.kkkxia.gtmachinetips.tip.TipMachine;

/**
 * Client side cache of the machine positions which have tips for the current player. Only used for the red dot on the
 * machine tips cover tab.
 */
public final class MachineTipsClientCache {

    private static volatile Set<String> machines = Collections.emptySet();

    private MachineTipsClientCache() {}

    public static void setMachines(List<TipMachine> positions) {
        if (positions == null || positions.isEmpty()) {
            machines = Collections.emptySet();
            return;
        }
        Set<String> copy = new HashSet<>(positions.size());
        for (TipMachine machine : positions) {
            copy.add(key(machine.getDimension(), machine.getX(), machine.getY(), machine.getZ()));
        }
        machines = Collections.unmodifiableSet(copy);
    }

    public static boolean hasTips(int dimension, int x, int y, int z) {
        return machines.contains(key(dimension, x, y, z));
    }

    private static String key(int dimension, int x, int y, int z) {
        return dimension + ":" + x + ":" + y + ":" + z;
    }
}
