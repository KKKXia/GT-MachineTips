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
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;

public class LineNbtTest {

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
