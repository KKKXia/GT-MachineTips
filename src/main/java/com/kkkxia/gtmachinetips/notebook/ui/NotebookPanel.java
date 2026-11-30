package com.kkkxia.gtmachinetips.notebook.ui;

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
        newButton.setEnabled(state.canCreate() && !state.isEditing() && !state.isBusy());
        newButton.setEnabledIf(w -> state.canCreate() && !state.isEditing() && !state.isBusy());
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
            lineButton.setEnabledIf(w -> slot < state.lineCount() && !state.isEditing() && !state.isBusy());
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
        emptyHint.setEnabled(!state.hasSelection() && !state.isEditing());
        emptyHint.setEnabledIf(w -> !state.hasSelection() && !state.isEditing());

        Flow details = Flow.column()
            .full()
            .childPadding(2)
            .collapseDisabledChild();
        details.setEnabled(state.hasSelection() && !state.isEditing());
        details.setEnabledIf(w -> state.hasSelection() && !state.isEditing());
        details.child(
            new TextWidget<>(IKey.dynamic(state::selectedTitle)).widthRel(1f)
                .height(16)
                .textAlign(Alignment.CenterLeft))
            .child(
                new TextWidget<>(IKey.dynamic(state::selectedDescription)).widthRel(1f)
                    .height(28)
                    .textAlign(Alignment.CenterLeft))
            .child(
                new TextWidget<>(IKey.dynamic(state::selectedSummary)).widthRel(1f)
                    .height(12)
                    .textAlign(Alignment.CenterLeft))
            .child(actionRow())
            .child(deleteConfirmRow());

        Flow editor = editorColumn(nameField, descriptionField);
        editor.setEnabled(state.isEditing());
        editor.setEnabledIf(w -> state.isEditing());

        column.child(emptyHint)
            .child(details)
            .child(editor);
        return column;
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
        row.child(editButton)
            .child(deleteButton);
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
