package com.kkkxia.gtmachinetips.tip;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

public class MachineTip {

    private final UUID id;
    private final String sender;
    private final String recipient;
    private final int dimension;
    private final int x;
    private final int y;
    private final int z;
    private final String machineNameKey;
    private final String machineNameFallback;
    private final String content;
    private final long createdAt;
    private boolean read;

    public MachineTip(UUID id, String sender, String recipient, int dimension, int x, int y, int z,
        String machineNameKey, String machineNameFallback, String content, long createdAt, boolean read) {
        this.id = id;
        this.sender = sender;
        this.recipient = recipient;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.machineNameKey = machineNameKey;
        this.machineNameFallback = machineNameFallback;
        this.content = content;
        this.createdAt = createdAt;
        this.read = read;
    }

    public static MachineTip create(String sender, String recipient, int dimension, int x, int y, int z,
        String machineNameKey, String machineNameFallback, String content) {
        return new MachineTip(
            UUID.randomUUID(),
            sender,
            recipient,
            dimension,
            x,
            y,
            z,
            machineNameKey,
            machineNameFallback,
            content,
            System.currentTimeMillis(),
            false);
    }

    public UUID getId() {
        return id;
    }

    public String getSender() {
        return sender;
    }

    public String getRecipient() {
        return recipient;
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

    public String getMachineNameKey() {
        return machineNameKey;
    }

    public String getMachineNameFallback() {
        return machineNameFallback;
    }

    public String getContent() {
        return content;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public boolean isRead() {
        return read;
    }

    public void markRead() {
        read = true;
    }

    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        tag.setString("id", id.toString());
        tag.setString("sender", nullToEmpty(sender));
        tag.setString("recipient", nullToEmpty(recipient));
        tag.setInteger("dim", dimension);
        tag.setInteger("x", x);
        tag.setInteger("y", y);
        tag.setInteger("z", z);
        tag.setString("machineKey", nullToEmpty(machineNameKey));
        tag.setString("machineName", nullToEmpty(machineNameFallback));
        tag.setString("content", nullToEmpty(content));
        tag.setLong("created", createdAt);
        tag.setBoolean("read", read);
        return tag;
    }

    public static MachineTip fromNBT(NBTTagCompound tag) {
        UUID id;
        try {
            id = UUID.fromString(tag.getString("id"));
        } catch (IllegalArgumentException e) {
            return null;
        }
        return new MachineTip(
            id,
            tag.getString("sender"),
            tag.getString("recipient"),
            tag.getInteger("dim"),
            tag.getInteger("x"),
            tag.getInteger("y"),
            tag.getInteger("z"),
            tag.getString("machineKey"),
            tag.getString("machineName"),
            tag.getString("content"),
            tag.getLong("created"),
            tag.getBoolean("read"));
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
