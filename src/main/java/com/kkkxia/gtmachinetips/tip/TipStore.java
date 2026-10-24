package com.kkkxia.gtmachinetips.tip;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.util.Constants;

public class TipStore extends WorldSavedData {

    public static final String DATA_NAME = "gtmachinetips_tips";
    public static final int MAX_TIPS_PER_RECIPIENT = 64;

    private final Map<String, List<MachineTip>> tips = new HashMap<>();

    public TipStore(String name) {
        super(name);
    }

    public static TipStore get() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.worldServers.length == 0) {
            return null;
        }
        MapStorage storage = server.worldServers[0].mapStorage;
        WorldSavedData data = storage.loadData(TipStore.class, DATA_NAME);
        if (data instanceof TipStore store) {
            return store;
        }
        TipStore store = new TipStore(DATA_NAME);
        storage.setData(DATA_NAME, store);
        return store;
    }

    public boolean isFull(String recipient) {
        List<MachineTip> list = tips.get(key(recipient));
        return list != null && list.size() >= MAX_TIPS_PER_RECIPIENT;
    }

    public boolean addTip(MachineTip tip) {
        if (isFull(tip.getRecipient())) {
            return false;
        }
        tips.computeIfAbsent(key(tip.getRecipient()), k -> new ArrayList<>())
            .add(tip);
        markDirty();
        return true;
    }

    public List<MachineTip> getTips(String recipient) {
        List<MachineTip> list = tips.get(key(recipient));
        if (list == null) {
            return new ArrayList<>();
        }
        List<MachineTip> copy = new ArrayList<>(list);
        copy.sort(
            Comparator.comparingLong(MachineTip::getCreatedAt)
                .reversed());
        return copy;
    }

    public List<MachineTip> getTipsForMachine(String recipient, int dimension, int x, int y, int z) {
        List<MachineTip> result = new ArrayList<>();
        for (MachineTip tip : getTips(recipient)) {
            for (TipMachine machine : tip.getMachines()) {
                if (machine.matches(dimension, x, y, z)) {
                    result.add(tip);
                    break;
                }
            }
        }
        return result;
    }

    public List<TipMachine> getMachinePositions(String recipient) {
        List<TipMachine> result = new ArrayList<>();
        for (MachineTip tip : getTips(recipient)) {
            for (TipMachine machine : tip.getMachines()) {
                if (!result.contains(machine)) {
                    result.add(machine);
                }
            }
        }
        return result;
    }

    public MachineTip findTip(UUID id, String recipient) {
        List<MachineTip> list = tips.get(key(recipient));
        if (list == null) {
            return null;
        }
        for (MachineTip tip : list) {
            if (tip.getId()
                .equals(id)) {
                return tip;
            }
        }
        return null;
    }

    public boolean deleteTip(UUID id, String recipient) {
        List<MachineTip> list = tips.get(key(recipient));
        if (list == null) {
            return false;
        }
        Iterator<MachineTip> iterator = list.iterator();
        while (iterator.hasNext()) {
            if (iterator.next()
                .getId()
                .equals(id)) {
                iterator.remove();
                markDirty();
                return true;
            }
        }
        return false;
    }

    public boolean markRead(UUID id, String recipient) {
        MachineTip tip = findTip(id, recipient);
        if (tip == null || tip.isRead()) {
            return false;
        }
        tip.markRead();
        markDirty();
        return true;
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        NBTTagList list = new NBTTagList();
        for (List<MachineTip> entries : tips.values()) {
            for (MachineTip tip : entries) {
                list.appendTag(tip.writeToNBT(new NBTTagCompound()));
            }
        }
        compound.setTag("tips", list);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        tips.clear();
        NBTTagList list = compound.getTagList("tips", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            MachineTip tip = MachineTip.fromNBT(list.getCompoundTagAt(i));
            if (tip == null) {
                continue;
            }
            tips.computeIfAbsent(key(tip.getRecipient()), k -> new ArrayList<>())
                .add(tip);
        }
    }

    private static String key(String recipient) {
        return recipient.toLowerCase(Locale.ROOT);
    }
}
