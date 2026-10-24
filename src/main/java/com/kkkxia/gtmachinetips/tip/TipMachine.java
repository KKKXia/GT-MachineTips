package com.kkkxia.gtmachinetips.tip;

import net.minecraft.nbt.NBTTagCompound;

public class TipMachine {

    public static final int MAX_MACHINES = 8;

    private final int dimension;
    private final int x;
    private final int y;
    private final int z;
    private final String nameKey;
    private final String nameFallback;

    public TipMachine(int dimension, int x, int y, int z, String nameKey, String nameFallback) {
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.nameKey = nullToEmpty(nameKey);
        this.nameFallback = nullToEmpty(nameFallback);
    }

    public int getDimension() {
        return dimension;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public String getNameKey() {
        return nameKey;
    }

    public String getNameFallback() {
        return nameFallback;
    }

    public boolean matches(int dimension, int x, int y, int z) {
        return this.dimension == dimension && this.x == x && this.y == y && this.z == z;
    }

    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        tag.setInteger("dim", dimension);
        tag.setInteger("x", x);
        tag.setInteger("y", y);
        tag.setInteger("z", z);
        tag.setString("key", nameKey);
        tag.setString("name", nameFallback);
        return tag;
    }

    public static TipMachine fromNBT(NBTTagCompound tag) {
        return new TipMachine(
            tag.getInteger("dim"),
            tag.getInteger("x"),
            tag.getInteger("y"),
            tag.getInteger("z"),
            tag.getString("key"),
            tag.getString("name"));
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TipMachine machine)) {
            return false;
        }
        return matches(machine.dimension, machine.x, machine.y, machine.z);
    }

    @Override
    public int hashCode() {
        int result = dimension;
        result = 31 * result + x;
        result = 31 * result + y;
        result = 31 * result + z;
        return result;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
