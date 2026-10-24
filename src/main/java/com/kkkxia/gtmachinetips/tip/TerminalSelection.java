package com.kkkxia.gtmachinetips.tip;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

public final class TerminalSelection {

    public static final String ROOT_TAG = "MachineTips";

    private static final String TAG_SELECTING = "selecting";
    private static final String TAG_MACHINES = "machines";
    private static final String FIELD_SEPARATOR = "\t";
    private static final String LINE_SEPARATOR = "\n";

    public enum ToggleResult {
        ADDED,
        REMOVED,
        FULL
    }

    private TerminalSelection() {}

    public static boolean isSelecting(ItemStack stack) {
        NBTTagCompound root = root(stack);
        return root != null && root.getBoolean(TAG_SELECTING);
    }

    public static void setSelecting(ItemStack stack, boolean selecting) {
        NBTTagCompound root = writableRoot(stack);
        if (root == null) {
            return;
        }
        root.setBoolean(TAG_SELECTING, selecting);
    }

    public static List<TipMachine> getMachines(ItemStack stack) {
        NBTTagCompound root = root(stack);
        if (root == null) {
            return new ArrayList<>();
        }

        NBTTagList list = root.getTagList(TAG_MACHINES, Constants.NBT.TAG_COMPOUND);
        int count = Math.min(list.tagCount(), TipMachine.MAX_MACHINES);
        List<TipMachine> machines = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            machines.add(TipMachine.fromNBT(list.getCompoundTagAt(i)));
        }
        return machines;
    }

    public static void clear(ItemStack stack) {
        NBTTagCompound root = writableRoot(stack);
        if (root == null) {
            return;
        }
        root.removeTag(TAG_SELECTING);
        root.removeTag(TAG_MACHINES);
    }

    public static ToggleResult toggleMachine(ItemStack stack, TipMachine machine) {
        List<TipMachine> machines = getMachines(stack);
        for (int i = 0; i < machines.size(); i++) {
            TipMachine existing = machines.get(i);
            if (existing.matches(machine.getDimension(), machine.getX(), machine.getY(), machine.getZ())) {
                machines.remove(i);
                writeMachines(stack, machines);
                return ToggleResult.REMOVED;
            }
        }

        if (machines.size() >= TipMachine.MAX_MACHINES) {
            return ToggleResult.FULL;
        }

        machines.add(machine);
        writeMachines(stack, machines);
        return ToggleResult.ADDED;
    }

    public static String encode(ItemStack stack) {
        List<TipMachine> machines = getMachines(stack);
        StringBuilder builder = new StringBuilder();
        for (TipMachine machine : machines) {
            if (builder.length() > 0) {
                builder.append(LINE_SEPARATOR);
            }
            builder.append(machine.getDimension())
                .append(FIELD_SEPARATOR)
                .append(machine.getX())
                .append(FIELD_SEPARATOR)
                .append(machine.getY())
                .append(FIELD_SEPARATOR)
                .append(machine.getZ())
                .append(FIELD_SEPARATOR)
                .append(sanitize(machine.getNameKey()))
                .append(FIELD_SEPARATOR)
                .append(sanitize(machine.getNameFallback()));
        }
        return builder.toString();
    }

    private static void writeMachines(ItemStack stack, List<TipMachine> machines) {
        NBTTagCompound root = writableRoot(stack);
        if (root == null) {
            return;
        }

        NBTTagList list = new NBTTagList();
        for (TipMachine machine : machines) {
            list.appendTag(machine.writeToNBT(new NBTTagCompound()));
        }
        root.setTag(TAG_MACHINES, list);
    }

    private static NBTTagCompound root(ItemStack stack) {
        if (stack == null || stack.getTagCompound() == null) {
            return null;
        }
        return stack.getTagCompound()
            .getCompoundTag(ROOT_TAG);
    }

    private static NBTTagCompound writableRoot(ItemStack stack) {
        if (stack == null) {
            return null;
        }

        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
        }
        NBTTagCompound root = tag.getCompoundTag(ROOT_TAG);
        tag.setTag(ROOT_TAG, root);
        stack.setTagCompound(tag);
        return root;
    }

    private static String sanitize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace('\t', ' ')
            .replace('\n', ' ')
            .replace('\r', ' ');
    }
}
