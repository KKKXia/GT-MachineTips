package com.kkkxia.gtmachinetips.notebook.ui;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.kkkxia.gtmachinetips.line.domain.LineValidation;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Center card for editing the selected machine. */
@SideOnly(Side.CLIENT)
public final class MachineEditorOverlay {

    private MachineEditorOverlay() {}

    public static Flow build(LineClientState state) {
        Flow root = Flow.column()
            .sizeRel(1f)
            .mainAxisAlignment(Alignment.MainAxis.CENTER)
            .crossAxisAlignment(Alignment.CrossAxis.CENTER)
            .background(new Rectangle().color(0xC0000000));
        root.setEnabled(false);
        root.setEnabledIf(w -> state.isMachineEditing());
        root.child(new NotebookModalBackdrop());

        Flow card = Flow.column()
            .width(350)
            .height(304)
            .padding(10)
            .childPadding(3)
            .background(
                new Rectangle().color(NotebookDraw.SURFACE)
                    .cornerRadius(6));

        Flow titleRow = Flow.row()
            .widthRel(1f)
            .height(16)
            .childPadding(4);
        titleRow.child(
            new TextWidget<>(IKey.dynamic(state::machineEditorTitle)).color(NotebookDraw.TEXT)
                .scale(0.9f)
                .expanded()
                .height(16));
        titleRow.child(button("x", 16, () -> state.cancelMachineEdit(), NotebookDraw.SURFACE_ALT));
        card.child(titleRow);

        card.child(dynamicText(state::machineHostText, 9));
        card.child(dynamicText(state::machineRecipePoolText, 9));
        card.child(
            fieldRow(
                "gui.gtmachinetips.machine.recipe_name",
                state::machineRecipeName,
                state::setMachineRecipeName,
                LineValidation.MAX_RECIPE_NAME));
        card.child(
            fieldRow("gui.gtmachinetips.machine.raw_eut", state::machineRawEutText, state::setMachineRawEutText, 20));
        card.child(
            fieldRow(
                "gui.gtmachinetips.machine.duration",
                state::machineDurationText,
                state::setMachineDurationText,
                12));
        card.child(
            fieldRow(
                "gui.gtmachinetips.machine.recipe_note",
                state::machineRecipeNote,
                state::setMachineRecipeNote,
                LineValidation.MAX_RECIPE_NOTE));
        card.child(
            fieldRow("gui.gtmachinetips.machine.voltage", state::machineVoltageText, state::setMachineVoltageText, 18));
        card.child(
            fieldRow(
                "gui.gtmachinetips.machine.amperage",
                state::machineAmperageText,
                state::setMachineAmperageText,
                8));

        Flow tierRow = Flow.row()
            .widthRel(1f)
            .height(18)
            .childPadding(4);
        tierRow.child(label("gui.gtmachinetips.machine.voltage_tier", 72));
        tierRow.child(
            button(
                IKey.dynamic(state::machineRecipeTierLabel),
                80,
                state::cycleMachineRecipeTier,
                NotebookDraw.SURFACE_ALT));
        tierRow.child(
            new TextWidget<>(IKey.dynamic(state::machineEnergySummary)).color(NotebookDraw.MUTED)
                .scale(0.58f)
                .expanded()
                .height(18)
                .textAlign(Alignment.CenterRight));
        card.child(tierRow);
        card.child(
            productRow(
                state,
                "gui.gtmachinetips.notebook.product_primary",
                state::machinePrimaryProductLabel,
                state::cycleMachinePrimaryProduct));
        card.child(
            productRow(
                state,
                "gui.gtmachinetips.notebook.product_secondary",
                state::machineSecondaryProductLabel,
                state::cycleMachineSecondaryProduct));

        card.child(
            new TextWidget<>(
                IKey.dynamic(
                    () -> state.isMachineDeleteConfirm()
                        ? StatCollector.translateToLocal("gui.gtmachinetips.machine.delete_confirm")
                        : "")).color(NotebookDraw.RED)
                            .scale(0.58f)
                            .height(8));
        card.child(
            new TextWidget<>(
                IKey.dynamic(
                    () -> {
                        String status = state.statusText();
                        return status == null || status.isEmpty() ? state.machineOverclockSummary() : status;
                    })).color(NotebookDraw.MUTED)
                        .scale(0.52f)
                        .height(18)
                        .expanded());

        Flow actions = Flow.row()
            .widthRel(1f)
            .height(18)
            .childPadding(4);
        ButtonWidget<?> nei = button(
            IKey.dynamic(
                () -> state.isRecipePickActive()
                    ? StatCollector.translateToLocal("gui.gtmachinetips.machine.cancel_recipe_pick")
                    : StatCollector.translateToLocal("gui.gtmachinetips.machine.add_recipe")),
            118,
            () -> {
                if (state.isRecipePickActive()) state.cancelRecipePick();
                else state.beginRecipePick();
            },
            NotebookDraw.SURFACE_ALT);
        nei.setEnabledIf(w -> state.canPickRecipe() || state.isRecipePickActive());
        actions.child(nei);

        ButtonWidget<?> remove = button(
            IKey.dynamic(
                () -> state.isMachineDeleteConfirm() ? StatCollector.translateToLocal("gui.gtmachinetips.line.confirm")
                    : StatCollector.translateToLocal("gui.gtmachinetips.machine.delete")),
            54,
            () -> {
                if (state.isMachineDeleteConfirm()) state.confirmMachineDelete();
                else state.beginMachineDelete();
            },
            NotebookDraw.RED);
        remove.setEnabledIf(w -> !state.isBusy());
        actions.child(remove);

        ButtonWidget<?> cancel = button(IKey.lang("gui.gtmachinetips.machine.cancel"), 48, () -> {
            if (state.isMachineDeleteConfirm()) state.cancelMachineDelete();
            else state.cancelMachineEdit();
        }, NotebookDraw.SURFACE_ALT);
        cancel.setEnabledIf(w -> !state.isBusy());
        actions.child(cancel);

        ButtonWidget<?> save = button(
            IKey.lang("gui.gtmachinetips.machine.save"),
            52,
            state::saveMachine,
            NotebookDraw.BLUE);
        save.setEnabledIf(w -> !state.isBusy());
        actions.child(save);
        card.child(actions);

        Flow frame = Flow.column()
            .width(352)
            .height(306)
            .padding(1)
            .background(
                new Rectangle().color(NotebookDraw.BORDER)
                    .cornerRadius(6));
        frame.child(card);
        root.child(frame);
        return root;
    }

    private static IWidget dynamicText(java.util.function.Supplier<String> supplier, int height) {
        return new TextWidget<>(IKey.dynamic(supplier)).color(NotebookDraw.MUTED)
            .scale(0.58f)
            .height(height);
    }

    private static IWidget label(String key, int width) {
        return new TextWidget<>(IKey.lang(key)).color(NotebookDraw.MUTED)
            .scale(0.58f)
            .width(width)
            .height(16);
    }

    private static Flow productRow(LineClientState state, String key, java.util.function.Supplier<String> getter,
        Runnable action) {
        Flow row = Flow.row()
            .widthRel(1f)
            .height(18)
            .childPadding(4);
        row.child(label(key, 50));
        ButtonWidget<?> button = new ButtonWidget<>();
        button.height(16)
            .expanded()
            .background(
                new Rectangle().color(NotebookDraw.SURFACE_ALT)
                    .cornerRadius(3));
        button.child(
            new TextWidget<>(IKey.dynamic(() -> NotebookDraw.trim(getter.get(), 260, 0.56f))).color(NotebookDraw.TEXT)
                .scale(0.56f)
                .textAlign(Alignment.CenterLeft)
                .full());
        button.onMousePressed(mouseButton -> {
            if (mouseButton != 0) return false;
            action.run();
            return true;
        });
        button.setEnabledIf(
            w -> !state.machineRecipeOutputs()
                .isEmpty());
        row.child(button);
        return row;
    }

    private static Flow fieldRow(String key, java.util.function.Supplier<String> getter,
        java.util.function.Consumer<String> setter, int maxLength) {
        Flow row = Flow.row()
            .widthRel(1f)
            .height(17)
            .childPadding(4);
        row.child(label(key, 82));
        TextFieldWidget field = new TextFieldWidget().value(new StringValue.Dynamic(getter, setter))
            .setMaxLength(maxLength)
            .setTextAlignment(Alignment.CenterLeft)
            .setTextColor(NotebookDraw.TEXT)
            .background(new Rectangle().color(0xFF0D1117))
            .height(15)
            .expanded();
        row.child(field);
        return row;
    }

    private static ButtonWidget<?> button(IKey label, int width, Runnable action, int color) {
        ButtonWidget<?> button = new ButtonWidget<>();
        button.width(width)
            .height(16)
            .background(
                new Rectangle().color(color)
                    .cornerRadius(3));
        button.child(
            new TextWidget<>(label).color(0xFFFFFFFF)
                .scale(0.58f)
                .textAlign(Alignment.Center)
                .full());
        button.onMousePressed(mouseButton -> {
            if (mouseButton != 0) return false;
            action.run();
            return true;
        });
        return button;
    }

    private static ButtonWidget<?> button(String text, int width, Runnable action, int color) {
        return button(IKey.str(text), width, action, color);
    }

}
