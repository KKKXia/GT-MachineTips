package com.kkkxia.gtmachinetips.network.packet;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public class S2CSendResult implements IMessage {

    private boolean success;
    private String messageKey;
    private String arg;

    public S2CSendResult() {}

    public S2CSendResult(boolean success, String messageKey, String arg) {
        this.success = success;
        this.messageKey = messageKey;
        this.arg = arg;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getArg() {
        return arg;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.success = buf.readBoolean();
        this.messageKey = ByteBufUtils.readUTF8String(buf);
        this.arg = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(this.success);
        ByteBufUtils.writeUTF8String(buf, this.messageKey == null ? "" : this.messageKey);
        ByteBufUtils.writeUTF8String(buf, this.arg == null ? "" : this.arg);
    }
}
