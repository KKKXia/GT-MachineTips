package com.kkkxia.gtmachinetips.line.store;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import com.kkkxia.gtmachinetips.line.domain.EnergySupply;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.VoltageTier;

/** NBT codec: malformed machines are skipped individually; malformed line identity is rejected. */
public final class LineNbt {

    private LineNbt() {}

    public static NBTTagList writeLines(List<ProductionLine> lines) {
        NBTTagList list = new NBTTagList();
        for (ProductionLine line : lines) {
            list.appendTag(writeLine(line));
        }
        return list;
    }

    public static List<ProductionLine> readLines(NBTTagList list, Consumer<String> warnings) {
        List<ProductionLine> result = new ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) {
            try {
                result.add(readLine(list.getCompoundTagAt(i), warnings));
            } catch (RuntimeException e) {
                warn(warnings, "Skipping malformed production line at index " + i + ": " + e.getMessage());
            }
        }
        return List.copyOf(result);
    }

    public static NBTTagCompound writeLine(ProductionLine line) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(
            "id",
            line.id()
                .toString());
        tag.setString("name", line.name());
        tag.setString("description", line.description());
        tag.setLong("created", line.createdAt());
        tag.setLong("updated", line.updatedAt());
        tag.setLong("rev", line.revision());
        NBTTagList machines = new NBTTagList();
        for (MachineEntry machine : line.machines()) {
            machines.appendTag(writeMachine(machine));
        }
        tag.setTag("machines", machines);
        return tag;
    }

    public static ProductionLine readLine(NBTTagCompound tag, Consumer<String> warnings) {
        UUID id;
        try {
            id = UUID.fromString(tag.getString("id"));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("invalid line id", e);
        }

        List<MachineEntry> machines = new ArrayList<>();
        NBTTagList machineTags = tag.getTagList("machines", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < machineTags.tagCount(); i++) {
            try {
                MachineEntry machine = readMachine(machineTags.getCompoundTagAt(i));
                if (machine != null) {
                    machines.add(machine);
                }
            } catch (RuntimeException e) {
                warn(warnings, "Skipping malformed machine at index " + i + " of line " + id + ": " + e.getMessage());
            }
        }

        return new ProductionLine(
            id,
            tag.getString("name"),
            tag.getString("description"),
            machines,
            tag.getLong("created"),
            tag.getLong("updated"),
            tag.getLong("rev"));
    }

    private static NBTTagCompound writeMachine(MachineEntry machine) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(
            "id",
            machine.id()
                .toString());
        tag.setInteger(
            "dim",
            machine.host()
                .dimension());
        tag.setInteger(
            "x",
            machine.host()
                .x());
        tag.setInteger(
            "y",
            machine.host()
                .y());
        tag.setInteger(
            "z",
            machine.host()
                .z());
        tag.setString("machineKey", machine.machineKey());
        tag.setString("machineName", machine.machineName());
        tag.setString("recipeMap", machine.recipeMapId());
        tag.setLong("created", machine.createdAt());
        tag.setLong("updated", machine.updatedAt());
        tag.setLong("rev", machine.revision());
        tag.setTag("recipe", writeRecipe(machine.recipe()));
        tag.setTag("energy", writeEnergy(machine.energy()));
        return tag;
    }

    private static MachineEntry readMachine(NBTTagCompound tag) {
        UUID id = UUID.fromString(tag.getString("id"));
        MachineHost host = new MachineHost(
            tag.getInteger("dim"),
            tag.getInteger("x"),
            tag.getInteger("y"),
            tag.getInteger("z"));
        RecipeCard recipe = readRecipe(tag.getCompoundTag("recipe"));
        EnergySupply energy = readEnergy(tag.getCompoundTag("energy"));
        return new MachineEntry(
            id,
            host,
            tag.getString("machineKey"),
            tag.getString("machineName"),
            tag.getString("recipeMap"),
            recipe,
            energy,
            tag.getLong("created"),
            tag.getLong("updated"),
            tag.getLong("rev"));
    }

    private static NBTTagCompound writeRecipe(RecipeCard recipe) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("name", recipe.name());
        tag.setLong("rawEut", recipe.rawEut());
        tag.setInteger("duration", recipe.durationTicks());
        tag.setString(
            "minTier",
            recipe.minVoltageTier()
                .name());
        tag.setString("note", recipe.note());
        return tag;
    }

    private static RecipeCard readRecipe(NBTTagCompound tag) {
        VoltageTier tier = VoltageTier.fromName(tag.getString("minTier"));
        if (tier == null) {
            throw new IllegalArgumentException("invalid recipe tier");
        }
        return new RecipeCard(
            tag.getString("name"),
            tag.getLong("rawEut"),
            tag.getInteger("duration"),
            tier,
            tag.getString("note"));
    }

    private static NBTTagCompound writeEnergy(EnergySupply energy) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("voltage", energy.voltage());
        tag.setDouble("amps", energy.amperage());
        return tag;
    }

    private static EnergySupply readEnergy(NBTTagCompound tag) {
        return new EnergySupply(tag.getLong("voltage"), tag.getDouble("amps"));
    }

    private static void warn(Consumer<String> warnings, String message) {
        if (warnings != null) {
            warnings.accept(message);
        }
    }
}
