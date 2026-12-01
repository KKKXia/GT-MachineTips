package com.kkkxia.gtmachinetips.notebook.ui;

import java.util.function.Supplier;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.kkkxia.gtmachinetips.line.domain.LineValidation;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import gregtech.api.modularui2.GTWidgetThemes;

/** Production-line list/detail shell for the engineering notebook. */
public class NotebookPanel {

    private final LineClientState state;
    private ModularPanel panel;

    public NotebookPanel(LineClientState state) {
        this.state = state;
    }

    public ModularPanel build() {
        TextFieldWidget nameField = new TextFieldWidget()
            .value(new StringValue.Dynamic(state::editName, state::setEditName))
            .setMaxLength(LineValidation.MAX_LINE_NAME)
            .setTextAlignment(Alignment.CenterLeft)
            .widthRel(1f)
            .height(16);
        TextFieldWidget descriptionField = new TextFieldWidget()
            .value(new StringValue.Dynamic(state::editDescription, state::setEditDescription))
            .setMaxLength(LineValidation.MAX_DESCRIPTION)
            .setTextAlignment(Alignment.CenterLeft)
            .widthRel(1f)
            .height(16);

        ModularPanel panel = ModularPanel.defaultPanel("engineering_notebook", 360, 240);
        this.panel = panel;
        Flow root = Flow.column()
            .sizeRel(1f, 1f)
            .padding(6)
            .childPadding(4);
        root.child(header())
            .child(body(nameField, descriptionField))
            .child(statusBar());
        panel.child(root);
        panel.onCloseAction(state::onScreenClosed);
        return panel.widgetTheme(GTWidgetThemes.BACKGROUND_TERMINAL);
    }

    private Flow header() {
        Flow header = Flow.row()
            .widthRel(1f)
            .height(16)
            .childPadding(4);
        header.child(
            new TextWidget<>(IKey.lang("gui.gtmachinetips.notebook.title")).expanded()
                .height(16)
                .textAlign(Alignment.CenterLeft));

        ButtonWidget<?> newButton = button("gui.gtmachinetips.line.new", 60, state::beginCreate);
        newButton.setEnabled(state.canCreate() && !state.isEditing() && !state.isMachineEditing() && !state.isBusy());
        newButton
            .setEnabledIf(w -> state.canCreate() && !state.isEditing() && !state.isMachineEditing() && !state.isBusy());
        header.child(newButton);
        return header;
    }

    private Flow body(TextFieldWidget nameField, TextFieldWidget descriptionField) {
        Flow body = Flow.row()
            .widthRel(1f)
            .height(190)
            .childPadding(4);
        body.child(lineList())
            .child(detailColumn(nameField, descriptionField));
        return body;
    }

    private ListWidget<IWidget, ?> lineList() {
        ListWidget<IWidget, ?> list = new ListWidget<>();
        list.width(120)
            .heightRel(1f);
        for (int index = 0; index < LineValidation.MAX_LINES; index++) {
            final int slot = index;
            ButtonWidget<?> lineButton = new ButtonWidget<>();
            lineButton.widthRel(1f)
                .height(16);
            lineButton.child(
                new TextWidget<>(IKey.dynamic(() -> state.lineButtonLabel(slot))).textAlign(Alignment.CenterLeft)
                    .full());
            lineButton.onMousePressed(mouseButton -> {
                if (mouseButton == 0) {
                    state.selectLineAt(slot);
                    return true;
                }
                return false;
            });
            lineButton.setEnabled(index < state.lineCount());
            lineButton.setEnabledIf(
                w -> slot < state.lineCount() && !state.isEditing()
                    && !state.isMachineEditing()
                    && !state.isBusy()
                    && !state.isCapturing());
            list.child(lineButton);
        }
        return list;
    }

    private Flow detailColumn(TextFieldWidget nameField, TextFieldWidget descriptionField) {
        Flow column = Flow.column()
            .heightRel(1f)
            .expanded()
            .childPadding(2)
            .collapseDisabledChild();

        TextWidget<?> emptyHint = new TextWidget<>(
            IKey.dynamic(
                () -> StatCollector.translateToLocal(
                    state.lineCount() == 0 ? "gui.gtmachinetips.line.empty" : "gui.gtmachinetips.line.select")))
                        .widthRel(1f)
                        .height(28)
                        .textAlign(Alignment.CenterLeft);
        emptyHint.setEnabled(!state.hasSelection() && !state.isEditing() && !state.isMachineEditing());
        emptyHint.setEnabledIf(w -> !state.hasSelection() && !state.isEditing() && !state.isMachineEditing());

        Flow details = Flow.column()
            .full()
            .childPadding(2)
            .collapseDisabledChild();
        details.setEnabled(state.hasSelection() && !state.isEditing() && !state.isMachineEditing());
        details.setEnabledIf(w -> state.hasSelection() && !state.isEditing() && !state.isMachineEditing());
        details.child(
            new TextWidget<>(IKey.dynamic(state::selectedTitle)).widthRel(1f)
                .height(16)
                .textAlign(Alignment.CenterLeft))
            .child(
                new TextWidget<>(IKey.dynamic(state::selectedDescription)).widthRel(1f)
                    .height(24)
                    .textAlign(Alignment.CenterLeft))
            .child(
                new TextWidget<>(IKey.dynamic(state::selectedSummary)).widthRel(1f)
                    .height(12)
                    .textAlign(Alignment.CenterLeft))
            .child(machineList())
            .child(
                new TextWidget<>(IKey.lang("gui.gtmachinetips.machine.empty")).widthRel(1f)
                    .height(10)
                    .textAlign(Alignment.CenterLeft)
                    .setEnabledIf(w -> state.machineCount() == 0))
            .child(actionRow())
            .child(deleteConfirmRow());

        Flow editor = editorColumn(nameField, descriptionField);
        editor.setEnabled(state.isEditing());
        editor.setEnabledIf(w -> state.isEditing());

        ListWidget<IWidget, ?> machineEditor = machineEditorList();
        machineEditor.setEnabled(state.isMachineEditing());
        machineEditor.setEnabledIf(w -> state.isMachineEditing());

        column.child(emptyHint)
            .child(details)
            .child(editor)
            .child(machineEditor);
        return column;
    }

    private ListWidget<IWidget, ?> machineList() {
        ListWidget<IWidget, ?> list = new ListWidget<>();
        list.widthRel(1f)
            .height(58);
        for (int index = 0; index < LineValidation.MAX_MACHINES_PER_LINE; index++) {
            final int slot = index;
            ButtonWidget<?> machineButton = new ButtonWidget<>();
            machineButton.widthRel(1f)
                .height(14);
            machineButton.child(
                new TextWidget<>(IKey.dynamic(() -> state.machineLabel(slot))).textAlign(Alignment.CenterLeft)
                    .full());
            machineButton.onMousePressed(mouseButton -> {
                if (mouseButton == 0) {
                    state.beginMachineEditAt(slot);
                    return true;
                }
                return false;
            });
            machineButton.setEnabled(index < state.machineCount());
            machineButton.setEnabledIf(w -> slot < state.machineCount() && !state.isBusy() && !state.isDeleteConfirm());
            list.child(machineButton);
        }
        return list;
    }

    private ListWidget<IWidget, ?> machineEditorList() {
        ListWidget<IWidget, ?> list = new ListWidget<>();
        list.full();

        TextFieldWidget recipeName = new TextFieldWidget()
            .value(new StringValue.Dynamic(state::machineRecipeName, state::setMachineRecipeName))
            .setMaxLength(LineValidation.MAX_RECIPE_NAME)
            .autoUpdateOnChange(true)
            .widthRel(1f)
            .height(16);
        TextFieldWidget rawEut = new TextFieldWidget()
            .value(new StringValue.Dynamic(state::machineRawEutText, state::setMachineRawEutText))
            .setMaxLength(10)
            .autoUpdateOnChange(true)
            .widthRel(1f)
            .height(16);
        TextFieldWidget duration = new TextFieldWidget()
            .value(new StringValue.Dynamic(state::machineDurationText, state::setMachineDurationText))
            .setMaxLength(7)
            .autoUpdateOnChange(true)
            .widthRel(1f)
            .height(16);
        TextFieldWidget note = new TextFieldWidget()
            .value(new StringValue.Dynamic(state::machineRecipeNote, state::setMachineRecipeNote))
            .setMaxLength(LineValidation.MAX_RECIPE_NOTE)
            .autoUpdateOnChange(true)
            .widthRel(1f)
            .height(16);
        TextFieldWidget voltage = new TextFieldWidget()
            .value(new StringValue.Dynamic(state::machineVoltageText, state::setMachineVoltageText))
            .setMaxLength(10)
            .autoUpdateOnChange(true)
            .widthRel(1f)
            .height(16);
        TextFieldWidget amperage = new TextFieldWidget()
            .value(new StringValue.Dynamic(state::machineAmperageText, state::setMachineAmperageText))
            .setMaxLength(20)
            .autoUpdateOnChange(true)
            .widthRel(1f)
            .height(16);

        ButtonWidget<?> addRecipe = dynamicButton(
            () -> StatCollector.translateToLocal("gui.gtmachinetips.machine.add_recipe"),
            140,
            state::beginRecipePick);
        addRecipe.setEnabledIf(w -> state.canPickRecipe());
        ButtonWidget<?> cancelRecipePick = button(
            "gui.gtmachinetips.machine.cancel_recipe_pick",
            140,
            state::cancelRecipePick);
        cancelRecipePick.setEnabledIf(w -> state.isRecipePickActive());

        Flow actions = Flow.row()
            .widthRel(1f)
            .height(16)
            .childPadding(3);
        ButtonWidget<?> saveButton = button("gui.gtmachinetips.machine.save", 44, () -> {
            state.setMachineRecipeName(recipeName.getText());
            state.setMachineRawEutText(rawEut.getText());
            state.setMachineDurationText(duration.getText());
            state.setMachineRecipeNote(note.getText());
            state.setMachineVoltageText(voltage.getText());
            state.setMachineAmperageText(amperage.getText());
            state.saveMachine();
        });
        saveButton.setEnabledIf(w -> !state.isSaving() && !state.isMachineDeleteConfirm());
        ButtonWidget<?> cancelButton = button("gui.gtmachinetips.machine.cancel", 44, state::cancelMachineEdit);
        cancelButton.setEnabledIf(w -> !state.isSaving());
        ButtonWidget<?> deleteButton = button("gui.gtmachinetips.machine.delete", 52, state::beginMachineDelete);
        deleteButton.setEnabledIf(w -> !state.isMachineNew() && !state.isMachineDeleteConfirm() && !state.isBusy());
        actions.child(saveButton)
            .child(cancelButton)
            .child(deleteButton);

        Flow deleteConfirm = Flow.row()
            .widthRel(1f)
            .height(16)
            .childPadding(3);
        deleteConfirm.setEnabled(state.isMachineDeleteConfirm());
        deleteConfirm.setEnabledIf(w -> state.isMachineDeleteConfirm() && !state.isBusy());
        deleteConfirm.child(
            new TextWidget<>(IKey.lang("gui.gtmachinetips.machine.delete_confirm")).width(100)
                .height(12)
                .textAlign(Alignment.CenterLeft))
            .child(button("gui.gtmachinetips.line.confirm", 44, state::confirmMachineDelete))
            .child(button("gui.gtmachinetips.line.cancel", 44, state::cancelMachineDelete));

        list.child(
            new TextWidget<>(IKey.dynamic(state::machineEditorTitle)).widthRel(1f)
                .height(16)
                .textAlign(Alignment.CenterLeft))
            .child(
                new TextWidget<>(IKey.dynamic(state::machineHostText)).widthRel(1f)
                    .height(12)
                    .textAlign(Alignment.CenterLeft))
            .child(
                new TextWidget<>(IKey.dynamic(state::machineRecipePoolText)).widthRel(1f)
                    .height(10)
                    .textAlign(Alignment.CenterLeft))
            .child(label("gui.gtmachinetips.machine.recipe_name"))
            .child(recipeName)
            .child(label("gui.gtmachinetips.machine.raw_eut"))
            .child(rawEut)
            .child(label("gui.gtmachinetips.machine.duration"))
            .child(duration)
            .child(dynamicButton(state::machineRecipeTierText, 110, state::cycleMachineRecipeTier))
            .child(label("gui.gtmachinetips.machine.recipe_note"))
            .child(note)
            .child(addRecipe)
            .child(cancelRecipePick)
            .child(label("gui.gtmachinetips.machine.voltage"))
            .child(voltage)
            .child(dynamicButton(state::machineVoltageTierText, 110, state::cycleMachineVoltageTier))
            .child(label("gui.gtmachinetips.machine.amperage"))
            .child(amperage)
            .child(
                new TextWidget<>(IKey.dynamic(state::machineEnergySummary)).widthRel(1f)
                    .height(12)
                    .textAlign(Alignment.CenterLeft))
            .child(actions)
            .child(deleteConfirm);
        return list;
    }

    private static TextWidget<?> label(String key) {
        return new TextWidget<>(IKey.lang(key)).widthRel(1f)
            .height(10)
            .textAlign(Alignment.CenterLeft);
    }

    private Flow actionRow() {
        Flow row = Flow.row()
            .widthRel(1f)
            .height(16)
            .childPadding(3);
        ButtonWidget<?> editButton = button("gui.gtmachinetips.line.edit", 48, state::beginEdit);
        editButton.setEnabledIf(w -> !state.isDeleteConfirm() && !state.isBusy());
        ButtonWidget<?> deleteButton = button("gui.gtmachinetips.line.delete", 52, state::beginDelete);
        deleteButton.setEnabledIf(w -> !state.isDeleteConfirm() && !state.isBusy());
        ButtonWidget<?> addMachineButton = button("gui.gtmachinetips.machine.add", 74, () -> {
            state.beginCapture();
            if (panel != null && state.isCapturing()) panel.closeIfOpen();
        });
        addMachineButton.setEnabledIf(w -> state.canAddMachine() && !state.isDeleteConfirm() && !state.isBusy());
        row.child(editButton)
            .child(deleteButton)
            .child(addMachineButton);
        return row;
    }

    private Flow deleteConfirmRow() {
        Flow row = Flow.row()
            .widthRel(1f)
            .height(16)
            .childPadding(3);
        row.setEnabled(state.isDeleteConfirm());
        row.setEnabledIf(w -> state.isDeleteConfirm() && !state.isBusy());
        row.child(
            new TextWidget<>(IKey.lang("gui.gtmachinetips.line.delete_confirm")).width(100)
                .height(12)
                .textAlign(Alignment.CenterLeft))
            .child(button("gui.gtmachinetips.line.confirm", 44, state::confirmDelete))
            .child(button("gui.gtmachinetips.line.cancel", 44, state::cancelDelete));
        return row;
    }

    private Flow editorColumn(TextFieldWidget nameField, TextFieldWidget descriptionField) {
        Flow column = Flow.column()
            .sizeRel(1f, 1f)
            .childPadding(2)
            .collapseDisabledChild();
        column.child(
            new TextWidget<>(IKey.dynamic(state::editorTitle)).widthRel(1f)
                .height(16)
                .textAlign(Alignment.CenterLeft))
            .child(
                new TextWidget<>(IKey.lang("gui.gtmachinetips.line.name")).widthRel(1f)
                    .height(10)
                    .textAlign(Alignment.CenterLeft))
            .child(nameField)
            .child(
                new TextWidget<>(IKey.lang("gui.gtmachinetips.line.description")).widthRel(1f)
                    .height(10)
                    .textAlign(Alignment.CenterLeft))
            .child(descriptionField)
            .child(editorActions(nameField, descriptionField));
        return column;
    }

    private Flow editorActions(TextFieldWidget nameField, TextFieldWidget descriptionField) {
        Flow row = Flow.row()
            .widthRel(1f)
            .height(16)
            .childPadding(3);
        ButtonWidget<?> saveButton = button("gui.gtmachinetips.line.save", 48, () -> {
            state.setEditName(nameField.getText());
            state.setEditDescription(descriptionField.getText());
            state.saveEditor();
        });
        saveButton.setEnabledIf(w -> !state.isSaving());
        ButtonWidget<?> cancelButton = button("gui.gtmachinetips.line.cancel", 52, state::cancelEdit);
        cancelButton.setEnabledIf(w -> !state.isSaving());
        row.child(saveButton)
            .child(cancelButton);
        return row;
    }

    private TextWidget<?> statusBar() {
        return new TextWidget<>(IKey.dynamic(state::statusText)).widthRel(1f)
            .height(12)
            .textAlign(Alignment.CenterLeft);
    }

    private static ButtonWidget<?> dynamicButton(Supplier<String> text, int width, Runnable action) {
        ButtonWidget<?> button = new ButtonWidget<>();
        button.width(width)
            .height(16);
        button.child(
            new TextWidget<>(IKey.dynamic(text)).textAlign(Alignment.Center)
                .full());
        button.onMousePressed(mouseButton -> {
            if (mouseButton == 0) {
                action.run();
                return true;
            }
            return false;
        });
        return button;
    }

    private static ButtonWidget<?> button(String key, int width, Runnable action) {
        ButtonWidget<?> button = new ButtonWidget<>();
        button.width(width)
            .height(16);
        button.child(
            new TextWidget<>(IKey.lang(key)).textAlign(Alignment.Center)
                .full());
        button.onMousePressed(mouseButton -> {
            if (mouseButton == 0) {
                action.run();
                return true;
            }
            return false;
        });
        return button;
    }
}
