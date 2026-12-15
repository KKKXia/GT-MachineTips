package com.kkkxia.gtmachinetips.line.store;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import com.kkkxia.gtmachinetips.line.domain.EnergySupply;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.MachineLink;
import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.RecipeProduct;
import com.kkkxia.gtmachinetips.line.domain.VoltageTier;

/** NBT codec: malformed machines are skipped individually; malformed line identity is rejected. */
public final class LineNbt {

    static final int DEFAULT_CANVAS_X = 10;
    static final int DEFAULT_CANVAS_Y = 4;
    static final int DEFAULT_CANVAS_COLUMNS = 3;
    static final int DEFAULT_CANVAS_X_STEP = 128;
    static final int DEFAULT_CANVAS_Y_STEP = 52;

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

        NBTTagList links = new NBTTagList();
        for (MachineLink link : line.links()) {
            links.appendTag(writeLink(link));
        }
        tag.setTag("links", links);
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
                MachineEntry machine = readMachine(machineTags.getCompoundTagAt(i), i);
                if (machine != null) {
                    machines.add(machine);
                }
            } catch (RuntimeException e) {
                warn(warnings, "Skipping malformed machine at index " + i + " of line " + id + ": " + e.getMessage());
            }
        }

        List<MachineLink> links = readLinks(tag, warnings);
        return new ProductionLine(
            id,
            tag.getString("name"),
            tag.getString("description"),
            machines,
            links,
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
        if (machine.machineIcon() != null) {
            NBTTagCompound iconTag = new NBTTagCompound();
            machine.machineIcon()
                .writeToNBT(iconTag);
            tag.setTag("machineIcon", iconTag);
        }
        tag.setTag(
            "overclock",
            machine.overclockProfile()
                .writeToNbt());
        tag.setInteger("canvasX", machine.canvasX());
        tag.setInteger("canvasY", machine.canvasY());
        tag.setLong("created", machine.createdAt());
        tag.setLong("updated", machine.updatedAt());
        tag.setLong("rev", machine.revision());
        tag.setTag("recipe", writeRecipe(machine.recipe()));
        tag.setTag("energy", writeEnergy(machine.energy()));
        return tag;
    }

    private static MachineEntry readMachine(NBTTagCompound tag, int index) {
        UUID id = UUID.fromString(tag.getString("id"));
        MachineHost host = new MachineHost(
            tag.getInteger("dim"),
            tag.getInteger("x"),
            tag.getInteger("y"),
            tag.getInteger("z"));
        ItemStack machineIcon = tag.hasKey("machineIcon", 10)
            ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("machineIcon"))
            : null;
        MachineOverclockProfile overclockProfile = tag.hasKey("overclock", 10)
            ? MachineOverclockProfile.readFromNbt(tag.getCompoundTag("overclock"))
            : MachineOverclockProfile.unknown();
        RecipeCard recipe = readRecipe(tag.getCompoundTag("recipe"));
        EnergySupply energy = readEnergy(tag.getCompoundTag("energy"));
        int canvasX = tag.hasKey("canvasX") ? tag.getInteger("canvasX") : defaultCanvasX(index);
        int canvasY = tag.hasKey("canvasY") ? tag.getInteger("canvasY") : defaultCanvasY(index);
        return new MachineEntry(
            id,
            host,
            tag.getString("machineKey"),
            tag.getString("machineName"),
            tag.getString("recipeMap"),
            machineIcon,
            overclockProfile == null ? MachineOverclockProfile.unknown() : overclockProfile,
            recipe,
            energy,
            canvasX,
            canvasY,
            tag.getLong("created"),
            tag.getLong("updated"),
            tag.getLong("rev"));
    }

    private static int defaultCanvasX(int index) {
        return DEFAULT_CANVAS_X + (index % DEFAULT_CANVAS_COLUMNS) * DEFAULT_CANVAS_X_STEP;
    }

    private static int defaultCanvasY(int index) {
        return DEFAULT_CANVAS_Y + (index / DEFAULT_CANVAS_COLUMNS) * DEFAULT_CANVAS_Y_STEP;
    }

    private static NBTTagCompound writeLink(MachineLink link) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(
            "from",
            link.fromMachineId()
                .toString());
        tag.setString(
            "to",
            link.toMachineId()
                .toString());
        return tag;
    }

    private static List<MachineLink> readLinks(NBTTagCompound tag, Consumer<String> warnings) {
        List<MachineLink> links = new ArrayList<>();
        NBTTagList linkTags = tag.getTagList("links", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < linkTags.tagCount(); i++) {
            try {
                NBTTagCompound linkTag = linkTags.getCompoundTagAt(i);
                links.add(
                    new MachineLink(
                        UUID.fromString(linkTag.getString("from")),
                        UUID.fromString(linkTag.getString("to"))));
            } catch (RuntimeException e) {
                warn(warnings, "Skipping malformed machine link at index " + i + ": " + e.getMessage());
            }
        }
        return links;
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
        tag.setTag("inputs", writeProducts(recipe.inputs()));
        tag.setTag("outputs", writeProducts(recipe.outputs()));
        tag.setIntArray("primaryProducts", toIntArray(recipe.primaryProductIndices()));
        tag.setIntArray("secondaryProducts", toIntArray(recipe.secondaryProductIndices()));
        tag.setString("neiHandler", recipe.neiHandlerId());
        tag.setInteger("neiIndex", recipe.neiRecipeIndex());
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
            tag.getString("note"),
            readProducts(tag.getTagList("inputs", Constants.NBT.TAG_COMPOUND)),
            readProducts(tag.getTagList("outputs", Constants.NBT.TAG_COMPOUND)),
            readProductIndices(tag, "primaryProducts", "primary"),
            readProductIndices(tag, "secondaryProducts", "secondary"),
            tag.getString("neiHandler"),
            tag.hasKey("neiIndex") ? tag.getInteger("neiIndex") : -1);
    }

    private static int[] toIntArray(List<Integer> values) {
        int[] result = new int[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i);
        }
        return result;
    }

    private static List<Integer> readProductIndices(NBTTagCompound tag, String listKey, String legacyKey) {
        if (tag.hasKey(listKey)) {
            int[] values = tag.getIntArray(listKey);
            List<Integer> result = new ArrayList<>(values.length);
            for (int value : values) {
                if (value >= 0 && !result.contains(value)) result.add(value);
            }
            return result;
        }
        if (tag.hasKey(legacyKey)) {
            int value = tag.getInteger(legacyKey);
            return value >= 0 ? List.of(value) : List.of();
        }
        return List.of();
    }

    private static NBTTagList writeProducts(List<RecipeProduct> products) {
        NBTTagList list = new NBTTagList();
        for (RecipeProduct product : products) {
            if (product != null) {
                list.appendTag(product.writeToNbt());
            }
        }
        return list;
    }

    private static List<RecipeProduct> readProducts(NBTTagList list) {
        List<RecipeProduct> result = new ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) {
            RecipeProduct product = RecipeProduct.readFromNbt(list.getCompoundTagAt(i));
            if (product != null) result.add(product);
        }
        return List.copyOf(result);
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
