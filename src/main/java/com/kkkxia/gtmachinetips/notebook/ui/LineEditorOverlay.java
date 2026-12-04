package com.kkkxia.gtmachinetips.notebook.ui;

import com.cleanroommc.modularui.api.drawable.IKey;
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

/** Line create/rename and delete confirmation overlays. */
@SideOnly(Side.CLIENT)
public final class LineEditorOverlay {

    private LineEditorOverlay() {}

    public static Flow buildEditor(LineClientState state) {
        Flow root = Flow.column()
            .sizeRel(1f)
            .mainAxisAlignment(Alignment.MainAxis.CENTER)
            .crossAxisAlignment(Alignment.CrossAxis.CENTER)
            .background(new Rectangle().color(0xC0000000));
        root.setEnabled(false);
        root.setEnabledIf(w -> state.isEditing());
        root.child(new NotebookModalBackdrop());

        Flow card = Flow.column()
            .width(318)
            .height(136)
            .padding(10)
            .childPadding(4)
            .background(
                new Rectangle().color(NotebookDraw.SURFACE)
                    .cornerRadius(6));

        card.child(
            new TextWidget<>(IKey.dynamic(state::editorTitle)).color(NotebookDraw.TEXT)
                .scale(0.85f)
                .height(14));

        card.child(
            fieldRow("gui.gtmachinetips.line.name", state::editName, state::setEditName, LineValidation.MAX_LINE_NAME));
        card.child(
            fieldRow(
                "gui.gtmachinetips.line.description",
                state::editDescription,
                state::setEditDescription,
                LineValidation.MAX_DESCRIPTION));

        Flow actions = Flow.row()
            .widthRel(1f)
            .height(16)
            .childPadding(4);
        actions
            .child(button(IKey.lang("gui.gtmachinetips.line.cancel"), 60, state::cancelEdit, NotebookDraw.SURFACE_ALT));
        actions.child(button(IKey.lang("gui.gtmachinetips.line.save"), 60, state::saveEditor, NotebookDraw.BLUE));
        actions.child(
            new TextWidget<>(IKey.dynamic(state::statusText)).color(NotebookDraw.MUTED)
                .scale(0.55f)
                .expanded()
                .height(16));
        card.child(actions);

        Flow frame = Flow.column()
            .width(320)
            .height(138)
            .padding(1)
            .background(
                new Rectangle().color(NotebookDraw.BORDER)
                    .cornerRadius(6));
        frame.child(card);
        root.child(frame);
        return root;
    }

    public static Flow buildDelete(LineClientState state) {
        Flow root = Flow.column()
            .sizeRel(1f)
            .mainAxisAlignment(Alignment.MainAxis.CENTER)
            .crossAxisAlignment(Alignment.CrossAxis.CENTER)
            .background(new Rectangle().color(0xC0000000));
        root.setEnabled(false);
        root.setEnabledIf(w -> state.isDeleteConfirm());
        root.child(new NotebookModalBackdrop());

        Flow card = Flow.column()
            .width(280)
            .height(82)
            .padding(10)
            .childPadding(5)
            .background(
                new Rectangle().color(NotebookDraw.SURFACE)
                    .cornerRadius(6));
        card.child(
            new TextWidget<>(IKey.lang("gui.gtmachinetips.line.delete_confirm")).color(NotebookDraw.TEXT)
                .scale(0.75f)
                .height(14));
        card.child(
            new TextWidget<>(IKey.dynamic(state::selectedTitle)).color(NotebookDraw.MUTED)
                .scale(0.6f)
                .height(12));
        Flow actions = Flow.row()
            .widthRel(1f)
            .height(16)
            .childPadding(4);
        actions.child(
            button(IKey.lang("gui.gtmachinetips.line.cancel"), 60, state::cancelDelete, NotebookDraw.SURFACE_ALT));
        actions.child(button(IKey.lang("gui.gtmachinetips.line.confirm"), 60, state::confirmDelete, NotebookDraw.RED));
        card.child(actions);
        Flow frame = Flow.column()
            .width(282)
            .height(84)
            .padding(1)
            .background(
                new Rectangle().color(NotebookDraw.BORDER)
                    .cornerRadius(6));
        frame.child(card);
        root.child(frame);
        return root;
    }

    private static Flow fieldRow(String key, java.util.function.Supplier<String> getter,
        java.util.function.Consumer<String> setter, int maxLength) {
        Flow row = Flow.row()
            .widthRel(1f)
            .height(18)
            .childPadding(4);
        row.child(
            new TextWidget<>(IKey.lang(key)).color(NotebookDraw.MUTED)
                .scale(0.58f)
                .width(58)
                .height(16));
        TextFieldWidget field = new TextFieldWidget().value(new StringValue.Dynamic(getter, setter))
            .setMaxLength(maxLength)
            .setTextAlignment(Alignment.CenterLeft)
            .setTextColor(NotebookDraw.TEXT)
            .background(new Rectangle().color(0xFF0D1117))
            .height(16)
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
}
