package com.kkkxia.gtmachinetips.tip;

import java.util.UUID;

public class TipSummary {

    private final UUID id;
    private final String sender;
    private final String machineNameKey;
    private final String machineNameFallback;
    private final int dimension;
    private final int x;
    private final int y;
    private final int z;
    private final String preview;
    private boolean read;

    public TipSummary(UUID id, String sender, String machineNameKey, String machineNameFallback, int dimension, int x,
        int y, int z, String preview, boolean read) {
        this.id = id;
        this.sender = sender;
        this.machineNameKey = machineNameKey;
        this.machineNameFallback = machineNameFallback;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.preview = preview;
        this.read = read;
    }

    public UUID getId() {
        return id;
    }

    public String getSender() {
        return sender;
    }

    public String getMachineNameKey() {
        return machineNameKey;
    }

    public String getMachineNameFallback() {
        return machineNameFallback;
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

    public String getPreview() {
        return preview;
    }

    public boolean isRead() {
        return read;
    }

    public void markRead() {
        this.read = true;
    }
}
