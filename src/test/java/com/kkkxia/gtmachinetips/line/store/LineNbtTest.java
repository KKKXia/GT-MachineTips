package com.kkkxia.gtmachinetips.line.store;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import org.junit.Test;

import com.kkkxia.gtmachinetips.line.TestLines;
import com.kkkxia.gtmachinetips.line.domain.EnergySupply;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.MachineLink;
import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.VoltageTier;

public class LineNbtTest {

    @Test
    public void roundTripsNeiRecipeIdentity() {
        RecipeCard card = new RecipeCard(
            "Nei recipe",
            32L,
            20,
            VoltageTier.LV,
            "",
            List.of(),
            List.of(),
            -1,
            -1,
            "gregtech.nei.GTNEIDefaultHandler@test",
            7);
        MachineEntry machine = MachineEntry.create(
            new MachineHost(0, 1, 64, 1),
            "gt.machine",
            "Machine",
            "gt.recipe.test",
            card,
            new EnergySupply(32L, 1.0D),
            null,
            MachineOverclockProfile.standardMulti(2, 128L, 1),
            0,
            0,
            1L);
        ProductionLine line = TestLines.line("NEI", machine);

        ProductionLine decoded = LineNbt.readLine(LineNbt.writeLine(line), message -> {});
        RecipeCard result = decoded.machines()
            .get(0)
            .recipe();
        assertEquals("gregtech.nei.GTNEIDefaultHandler@test", result.neiHandlerId());
        assertEquals(7, result.neiRecipeIndex());
        assertEquals(
            MachineOverclockProfile.standardMulti(2, 128L, 1),
            decoded.machines()
                .get(0)
                .overclockProfile());
    }

    @Test
    public void roundTripsLineAndMachines() {
        MachineEntry machine = TestLines.machine(new MachineHost(0, 12, 64, 30), "离心机");
        ProductionLine line = TestLines.line("铂处理线", machine);

        NBTTagCompound tag = LineNbt.writeLine(line);
        List<String> warnings = new ArrayList<>();
        ProductionLine decoded = LineNbt.readLine(tag, warnings::add);

        assertEquals(line.id(), decoded.id());
        assertEquals(line.name(), decoded.name());
        assertEquals(1, decoded.machineCount());
        assertEquals(
            "离心机",
            decoded.machines()
                .get(0)
                .machineName());
        assertEquals(
            480L,
            decoded.machines()
                .get(0)
                .recipe()
                .rawEut());
        assertEquals(
            "gt.recipe.centrifuge",
            decoded.machines()
                .get(0)
                .recipeMapId());
        assertTrue(warnings.isEmpty());
    }

    @Test
    public void roundTripsCanvasPositionsAndLinks() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 12, 64, 30), "离心机", 10, 56);
        MachineEntry second = TestLines.machine(new MachineHost(0, 14, 64, 32), "电解槽", 138, 4);
        MachineLink link = TestLines.link(first, second);
        ProductionLine line = TestLines.lineWithLinks("铂处理线", List.of(link), first, second);

        ProductionLine decoded = LineNbt.readLine(LineNbt.writeLine(line), message -> {});

        assertEquals(
            10,
            decoded.machines()
                .get(0)
                .canvasX());
        assertEquals(
            56,
            decoded.machines()
                .get(0)
                .canvasY());
        assertEquals(
            138,
            decoded.machines()
                .get(1)
                .canvasX());
        assertEquals(1, decoded.linkCount());
        assertEquals(
            link,
            decoded.links()
                .get(0));
    }

    @Test
    public void usesDefaultCanvasLayoutForLegacyMachines() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 12, 64, 30), "离心机", 10, 56);
        MachineEntry second = TestLines.machine(new MachineHost(0, 14, 64, 32), "电解槽", 138, 4);
        NBTTagCompound tag = LineNbt.writeLine(TestLines.line("铂处理线", first, second));
        NBTTagList machines = tag.getTagList("machines", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < machines.tagCount(); i++) {
            machines.getCompoundTagAt(i)
                .removeTag("canvasX");
            machines.getCompoundTagAt(i)
                .removeTag("canvasY");
        }
        tag.removeTag("links");

        List<String> warnings = new ArrayList<>();
        ProductionLine decoded = LineNbt.readLine(tag, warnings::add);

        assertEquals(
            LineNbt.DEFAULT_CANVAS_X,
            decoded.machines()
                .get(0)
                .canvasX());
        assertEquals(
            LineNbt.DEFAULT_CANVAS_Y,
            decoded.machines()
                .get(0)
                .canvasY());
        assertEquals(
            LineNbt.DEFAULT_CANVAS_X + LineNbt.DEFAULT_CANVAS_X_STEP,
            decoded.machines()
                .get(1)
                .canvasX());
        assertEquals(
            LineNbt.DEFAULT_CANVAS_Y,
            decoded.machines()
                .get(1)
                .canvasY());
        assertEquals(0, decoded.linkCount());
        assertTrue(warnings.isEmpty());
    }

    @Test
    public void skipsMalformedLinksAndKeepsValidOnes() {
        MachineEntry first = TestLines.machine(new MachineHost(0, 12, 64, 30), "离心机", 10, 56);
        MachineEntry second = TestLines.machine(new MachineHost(0, 14, 64, 32), "电解槽", 138, 4);
        NBTTagCompound tag = LineNbt
            .writeLine(TestLines.lineWithLinks("铂处理线", List.of(TestLines.link(first, second)), first, second));
        NBTTagList links = tag.getTagList("links", Constants.NBT.TAG_COMPOUND);
        NBTTagCompound broken = new NBTTagCompound();
        broken.setString("from", "not-a-uuid");
        broken.setString(
            "to",
            second.id()
                .toString());
        links.appendTag(broken);
        tag.setTag("links", links);

        List<String> warnings = new ArrayList<>();
        ProductionLine decoded = LineNbt.readLine(tag, warnings::add);

        assertEquals(1, decoded.linkCount());
        assertEquals(1, warnings.size());
    }

    @Test
    public void skipsMalformedMachineButKeepsValidOnes() {
        MachineEntry machine = TestLines.machine(new MachineHost(0, 12, 64, 30), "离心机");
        NBTTagCompound tag = LineNbt.writeLine(TestLines.line("铂处理线", machine));
        NBTTagList machines = tag.getTagList("machines", Constants.NBT.TAG_COMPOUND);
        NBTTagList withBroken = new NBTTagList();
        for (int i = 0; i < machines.tagCount(); i++) {
            withBroken.appendTag(machines.getCompoundTagAt(i));
        }
        withBroken.appendTag(new NBTTagCompound());
        tag.setTag("machines", withBroken);

        List<String> warnings = new ArrayList<>();
        ProductionLine decoded = LineNbt.readLine(tag, warnings::add);

        assertEquals(1, decoded.machineCount());
        assertEquals(1, warnings.size());
    }

    @Test
    public void skipsMachineWithUnknownRecipeTier() {
        MachineEntry machine = TestLines.machine(new MachineHost(0, 12, 64, 30), "离心机");
        NBTTagCompound tag = LineNbt.writeLine(TestLines.line("铂处理线", machine));
        NBTTagList machines = tag.getTagList("machines", Constants.NBT.TAG_COMPOUND);
        NBTTagCompound machineTag = machines.getCompoundTagAt(0);
        NBTTagCompound recipe = machineTag.getCompoundTag("recipe");
        recipe.setString("minTier", "NOPE");
        machineTag.setTag("recipe", recipe);
        NBTTagList broken = new NBTTagList();
        broken.appendTag(machineTag);
        tag.setTag("machines", broken);

        List<String> warnings = new ArrayList<>();
        ProductionLine decoded = LineNbt.readLine(tag, warnings::add);

        assertEquals(0, decoded.machineCount());
        assertEquals(1, warnings.size());
    }
}
