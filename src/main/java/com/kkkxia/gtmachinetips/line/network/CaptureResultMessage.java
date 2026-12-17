package com.kkkxia.gtmachinetips.line.network;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.kkkxia.gtmachinetips.line.domain.MachineCandidate;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public final class CaptureResultMessage implements IMessage {

    private boolean success;
    private String messageKey = "";
    private String lineId = "";
    private String machineKey = "";
    private String machineName = "";
    private String recipeMapId = "";
    private NBTTagCompound machineIcon;
    private NBTTagCompound overclock;
    private int dimension;
    private int x;
    private int y;
    private int z;

    public CaptureResultMessage() {}

    public CaptureResultMessage(boolean success, String messageKey, String lineId, MachineCandidate candidate) {
        this.success = success;
        this.messageKey = messageKey == null ? "" : messageKey;
        this.lineId = lineId == null ? "" : lineId;
        if (candidate != null) {
            this.machineKey = candidate.machineKey();
            this.machineName = candidate.machineName();
            this.recipeMapId = candidate.recipeMapId();
            if (candidate.machineIcon() != null) {
                this.machineIcon = new NBTTagCompound();
                candidate.machineIcon()
                    .writeToNBT(this.machineIcon);
            }
            this.overclock = candidate.overclockProfile()
                .writeToNbt();
            this.dimension = candidate.host()
                .dimension();
            this.x = candidate.host()
                .x();
            this.y = candidate.host()
                .y();
            this.z = candidate.host()
                .z();
        }
    }

    public boolean success() {
        return success;
    }

    public String messageKey() {
        return messageKey;
    }

    public String lineId() {
        return lineId;
    }

    public MachineCandidate candidate() {
        if (!success) return null;
        ItemStack icon = machineIcon == null ? null : ItemStack.loadItemStackFromNBT(machineIcon);
        MachineOverclockProfile profile = MachineOverclockProfile.readFromNbt(overclock);
        return new MachineCandidate(
            new MachineHost(dimension, x, y, z),
            machineKey,
            machineName,
            recipeMapId,
            icon,
            profile == null ? MachineOverclockProfile.unknown() : profile);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        NBTTagCompound tag = ByteBufUtils.readTag(buf);
        if (tag != null) {
            success = tag.getBoolean("success");
            messageKey = tag.getString("message");
            lineId = tag.getString("line");
            machineKey = tag.getString("machineKey");
            machineName = tag.getString("machineName");
            recipeMapId = tag.getString("recipeMap");
            machineIcon = tag.hasKey("icon", 10) ? tag.getCompoundTag("icon") : null;
            overclock = tag.hasKey("overclock", 10) ? tag.getCompoundTag("overclock") : null;
            dimension = tag.getInteger("dim");
            x = tag.getInteger("x");
            y = tag.getInteger("y");
            z = tag.getInteger("z");
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("success", success);
        tag.setString("message", messageKey);
        tag.setString("line", lineId);
        tag.setString("machineKey", machineKey);
        tag.setString("machineName", machineName);
        tag.setString("recipeMap", recipeMapId);
        if (machineIcon != null) tag.setTag("icon", machineIcon);
        if (overclock != null) tag.setTag("overclock", overclock);
        tag.setInteger("dim", dimension);
        tag.setInteger("x", x);
        tag.setInteger("y", y);
        tag.setInteger("z", z);
        ByteBufUtils.writeTag(buf, tag);
    }
}
