package com.kkkxia.gtmachinetips.tip;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

public class MachineTip {

    private final UUID id;
    private final String sender;
    private final String recipient;
    private final List<TipMachine> machines;
    private final String content;
    private final long createdAt;
    private boolean read;

    public MachineTip(UUID id, String sender, String recipient, List<TipMachine> machines, String content,
        long createdAt, boolean read) {
        this.id = id;
        this.sender = sender;
        this.recipient = recipient;
        List<TipMachine> copy = machines == null ? Collections.emptyList() : machines;
        this.machines = Collections.unmodifiableList(new ArrayList<>(copy));
        this.content = content;
        this.createdAt = createdAt;
        this.read = read;
    }

    public static MachineTip create(String sender, String recipient, List<TipMachine> machines, String content) {
        return new MachineTip(
            UUID.randomUUID(),
            sender,
            recipient,
            machines,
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

    public List<TipMachine> getMachines() {
        return machines;
    }

    public TipMachine getFirstMachine() {
        return machines.isEmpty() ? null : machines.get(0);
    }

    public int getDimension() {
        TipMachine first = getFirstMachine();
        return first == null ? 0 : first.getDimension();
    }

    public int getX() {
        TipMachine first = getFirstMachine();
        return first == null ? 0 : first.getX();
    }

    public int getY() {
        TipMachine first = getFirstMachine();
        return first == null ? 0 : first.getY();
    }

    public int getZ() {
        TipMachine first = getFirstMachine();
        return first == null ? 0 : first.getZ();
    }

    public String getMachineNameKey() {
        TipMachine first = getFirstMachine();
        return first == null ? "" : first.getNameKey();
    }

    public String getMachineNameFallback() {
        TipMachine first = getFirstMachine();
        return first == null ? "" : first.getNameFallback();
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
        NBTTagList list = new NBTTagList();
        for (TipMachine machine : machines) {
            list.appendTag(machine.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("machines", list);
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

        List<TipMachine> machines;
        if (tag.hasKey("machines", Constants.NBT.TAG_LIST)) {
            NBTTagList list = tag.getTagList("machines", Constants.NBT.TAG_COMPOUND);
            int count = Math.min(list.tagCount(), TipMachine.MAX_MACHINES);
            machines = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                machines.add(TipMachine.fromNBT(list.getCompoundTagAt(i)));
            }
        } else {
            machines = Collections.singletonList(
                new TipMachine(
                    tag.getInteger("dim"),
                    tag.getInteger("x"),
                    tag.getInteger("y"),
                    tag.getInteger("z"),
                    tag.getString("machineKey"),
                    tag.getString("machineName")));
        }

        return new MachineTip(
            id,
            tag.getString("sender"),
            tag.getString("recipient"),
            machines,
            tag.getString("content"),
            tag.getLong("created"),
            tag.getBoolean("read"));
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
