package com.kkkxia.gtmachinetips.notebook;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.kkkxia.gtmachinetips.line.domain.LineValidation;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.network.DeleteLineResultMessage;
import com.kkkxia.gtmachinetips.line.network.LineMessages;
import com.kkkxia.gtmachinetips.line.network.LineNetwork;
import com.kkkxia.gtmachinetips.line.network.LinesSnapshotMessage;
import com.kkkxia.gtmachinetips.line.network.SaveLineResultMessage;
import com.kkkxia.gtmachinetips.line.store.LineNbt;

/** Client-side line view cache and notebook editor state. All mutations happen on the client thread. */
public final class LineClientState {

    private static final Logger LOG = LogManager.getLogger("gtmachinetips");
    private static final LineClientState CLIENT = new LineClientState(true);

    private final boolean clientSide;
    private List<ProductionLine> lines = List.of();
    private long storeRevision;
    private UUID selectedLineId;
    private int nextRequestId = 1;
    private int pendingSaveRequestId = -1;
    private int pendingDeleteRequestId = -1;
    private boolean editing;
    private boolean editingNew;
    private UUID editingLineId;
    private String editName = "";
    private String editDescription = "";
    private boolean deleteConfirm;
    private boolean snapshotPending;
    private String statusKey;
    private Object[] statusArgs = new Object[0];
    private boolean statusError;

    private LineClientState(boolean clientSide) {
        this.clientSide = clientSide;
    }

    public static LineClientState get() {
        return CLIENT;
    }

    public static LineClientState empty() {
        return new LineClientState(false);
    }

    public void onScreenOpened() {
        if (!clientSide) return;
        editing = false;
        deleteConfirm = false;
        snapshotPending = false;
        pendingSaveRequestId = -1;
        pendingDeleteRequestId = -1;
        clearStatus();
        requestSnapshot();
    }

    public void onScreenClosed() {
        if (!clientSide) return;
        editing = false;
        deleteConfirm = false;
        clearStatus();
    }

    public void onDisconnected() {
        if (!clientSide) return;
        lines = List.of();
        storeRevision = 0L;
        selectedLineId = null;
        editing = false;
        deleteConfirm = false;
        snapshotPending = false;
        pendingSaveRequestId = -1;
        pendingDeleteRequestId = -1;
        clearStatus();
    }

    public void requestSnapshot() {
        if (!clientSide || snapshotPending) return;
        snapshotPending = true;
        setStatus(LineMessages.LOADING, false);
        LineNetwork.requestLines();
    }

    public void applySnapshot(LinesSnapshotMessage message) {
        if (!clientSide) return;
        List<ProductionLine> parsed;
        try {
            parsed = LineNbt.readLines(message.lines(), LOG::warn);
        } catch (RuntimeException e) {
            LOG.warn("Could not parse line snapshot", e);
            snapshotPending = false;
            setStatus(LineMessages.INVALID, true);
            return;
        }
        lines = List.copyOf(parsed);
        storeRevision = message.revision();
        snapshotPending = false;
        if (selectedLineId == null || findLine(selectedLineId) == null) {
            selectedLineId = lines.isEmpty() ? null
                : lines.get(0)
                    .id();
        }
        if (editing && !editingNew && editingLineId != null && findLine(editingLineId) == null) {
            editing = false;
            setStatus(LineMessages.NOT_FOUND, true);
        }
        if (LineMessages.LOADING.equals(statusKey)) {
            clearStatus();
        }
    }

    public void applySaveResult(SaveLineResultMessage message) {
        if (!clientSide || message.requestId() != pendingSaveRequestId) return;
        pendingSaveRequestId = -1;
        storeRevision = message.revision();
        ProductionLine latest = readLine(message.line());
        if (latest != null) {
            replaceLine(latest);
        }
        if (message.success()) {
            editing = false;
            deleteConfirm = false;
            setStatus(LineMessages.SAVED, false);
            return;
        }
        setStatus(message.messageKey(), true);
        if (LineMessages.STALE.equals(message.messageKey()) || LineMessages.NOT_FOUND.equals(message.messageKey())) {
            editing = false;
            deleteConfirm = false;
            requestSnapshot();
        }
    }

    public void applyDeleteResult(DeleteLineResultMessage message) {
        if (!clientSide || message.requestId() != pendingDeleteRequestId) return;
        pendingDeleteRequestId = -1;
        storeRevision = message.revision();
        if (message.success()) {
            UUID id;
            try {
                id = UUID.fromString(message.lineId());
            } catch (IllegalArgumentException e) {
                setStatus(LineMessages.INVALID, true);
                return;
            }
            removeLine(id);
            setStatus(LineMessages.DELETED, false);
            return;
        }
        setStatus(message.messageKey(), true);
        if (LineMessages.STALE.equals(message.messageKey()) || LineMessages.NOT_FOUND.equals(message.messageKey())) {
            requestSnapshot();
        }
    }

    public void selectLineAt(int index) {
        if (!clientSide || editing || isBusy() || index < 0 || index >= lines.size()) return;
        selectedLineId = lines.get(index)
            .id();
        deleteConfirm = false;
        clearStatus();
    }

    public void beginCreate() {
        if (!clientSide || editing || isBusy()) return;
        if (lines.size() >= LineValidation.MAX_LINES) {
            setStatus(LineMessages.LIMIT, true);
            return;
        }
        editing = true;
        editingNew = true;
        editingLineId = null;
        editName = "";
        editDescription = "";
        deleteConfirm = false;
        clearStatus();
    }

    public void beginEdit() {
        if (!clientSide || editing || isBusy()) return;
        ProductionLine line = selectedLine().orElse(null);
        if (line == null) return;
        editing = true;
        editingNew = false;
        editingLineId = line.id();
        editName = line.name();
        editDescription = line.description();
        deleteConfirm = false;
        clearStatus();
    }

    public void cancelEdit() {
        if (!clientSide || !editing || pendingSaveRequestId != -1) return;
        editing = false;
        editingNew = false;
        editingLineId = null;
        clearStatus();
    }

    public void setEditName(String name) {
        editName = name == null ? "" : name;
    }

    public void setEditDescription(String description) {
        editDescription = description == null ? "" : description;
    }

    public String editName() {
        return editName;
    }

    public String editDescription() {
        return editDescription;
    }

    public void saveEditor() {
        if (!clientSide || !editing || pendingSaveRequestId != -1) return;
        String name = editName == null ? "" : editName.trim();
        String description = editDescription == null ? "" : editDescription;
        if (name.isEmpty()) {
            setStatus(LineMessages.NAME_EMPTY, true);
            return;
        }
        if (name.length() > LineValidation.MAX_LINE_NAME) {
            setStatus(LineMessages.NAME_TOO_LONG, true);
            return;
        }
        if (description.length() > LineValidation.MAX_DESCRIPTION) {
            setStatus(LineMessages.DESCRIPTION_TOO_LONG, true);
            return;
        }

        ProductionLine base = editingNew ? null : findLine(editingLineId);
        if (!editingNew && base == null) {
            editing = false;
            setStatus(LineMessages.NOT_FOUND, true);
            requestSnapshot();
            return;
        }

        long now = System.currentTimeMillis();
        ProductionLine draft = new ProductionLine(
            editingNew ? UUID.randomUUID() : base.id(),
            name,
            description,
            editingNew ? List.of() : base.machines(),
            editingNew ? now : base.createdAt(),
            now,
            editingNew ? 1L : base.revision() + 1L);
        int requestId = nextRequestId++;
        pendingSaveRequestId = requestId;
        setStatus(LineMessages.SAVING, false);
        LineNetwork.saveLine(draft, editingNew ? 0L : base.revision(), requestId);
    }

    public void beginDelete() {
        if (!clientSide || !hasSelection() || editing || isBusy()) return;
        deleteConfirm = true;
        clearStatus();
    }

    public void cancelDelete() {
        deleteConfirm = false;
    }

    public void confirmDelete() {
        if (!clientSide || !deleteConfirm || editing || isBusy()) return;
        ProductionLine line = selectedLine().orElse(null);
        if (line == null) return;
        int requestId = nextRequestId++;
        pendingDeleteRequestId = requestId;
        deleteConfirm = false;
        setStatus(LineMessages.DELETING, false);
        LineNetwork.deleteLine(line.id(), line.revision(), requestId);
    }

    public int lineCount() {
        return lines.size();
    }

    public ProductionLine lineAt(int index) {
        return index >= 0 && index < lines.size() ? lines.get(index) : null;
    }

    public String lineButtonLabel(int index) {
        ProductionLine line = lineAt(index);
        if (line == null) return "";
        String name = line.name();
        if (name.length() > 12) {
            name = name.substring(0, 11) + "...";
        }
        String selected = line.id()
            .equals(selectedLineId) ? "> " : "";
        return selected + name + " (" + line.machineCount() + ")";
    }

    public boolean hasSelection() {
        return findLine(selectedLineId) != null;
    }

    public Optional<ProductionLine> selectedLine() {
        return Optional.ofNullable(findLine(selectedLineId));
    }

    public String selectedTitle() {
        return selectedLine().map(ProductionLine::name)
            .orElse("");
    }

    public String selectedDescription() {
        ProductionLine line = selectedLine().orElse(null);
        if (line == null) return "";
        return line.description()
            .isEmpty() ? StatCollector.translateToLocal("gui.gtmachinetips.line.no_description") : line.description();
    }

    public String selectedSummary() {
        ProductionLine line = selectedLine().orElse(null);
        if (line == null) return "";
        return StatCollector.translateToLocalFormatted(
            "gui.gtmachinetips.line.summary",
            line.machineCount(),
            String.format(Locale.ROOT, "%.2f", line.totalEut()));
    }

    public String editorTitle() {
        return StatCollector
            .translateToLocal(editingNew ? "gui.gtmachinetips.line.new_title" : "gui.gtmachinetips.line.edit_title");
    }

    public String statusText() {
        if (statusKey == null || statusKey.isEmpty()) return "";
        String text = StatCollector.translateToLocalFormatted(statusKey, statusArgs);
        return (statusError ? EnumChatFormatting.RED : EnumChatFormatting.GRAY) + text;
    }

    public boolean isEditing() {
        return editing;
    }

    public boolean isEditingNew() {
        return editingNew;
    }

    public boolean isDeleteConfirm() {
        return deleteConfirm;
    }

    public boolean isSaving() {
        return pendingSaveRequestId != -1;
    }

    public boolean isDeleting() {
        return pendingDeleteRequestId != -1;
    }

    public boolean isBusy() {
        return isSaving() || isDeleting();
    }

    public boolean canCreate() {
        return lines.size() < LineValidation.MAX_LINES;
    }

    public long storeRevision() {
        return storeRevision;
    }

    private ProductionLine findLine(UUID id) {
        if (id == null) return null;
        for (ProductionLine line : lines) {
            if (line.id()
                .equals(id)) {
                return line;
            }
        }
        return null;
    }

    private void replaceLine(ProductionLine line) {
        List<ProductionLine> updated = new ArrayList<>(lines);
        boolean replaced = false;
        for (int i = 0; i < updated.size(); i++) {
            if (updated.get(i)
                .id()
                .equals(line.id())) {
                updated.set(i, line);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            updated.add(line);
        }
        lines = List.copyOf(updated);
        selectedLineId = line.id();
    }

    private void removeLine(UUID id) {
        List<ProductionLine> updated = new ArrayList<>(lines);
        updated.removeIf(
            line -> line.id()
                .equals(id));
        lines = List.copyOf(updated);
        if (id.equals(selectedLineId)) {
            selectedLineId = lines.isEmpty() ? null
                : lines.get(0)
                    .id();
        }
    }

    private ProductionLine readLine(NBTTagCompound tag) {
        if (tag == null || tag.hasNoTags()) return null;
        try {
            return LineNbt.readLine(tag, LOG::warn);
        } catch (RuntimeException e) {
            LOG.warn("Could not parse line from server", e);
            return null;
        }
    }

    private void setStatus(String key, boolean error, Object... args) {
        statusKey = key == null || key.isEmpty() ? LineMessages.ERROR : key;
        statusArgs = args == null ? new Object[0] : args;
        statusError = error;
    }

    private void clearStatus() {
        statusKey = null;
        statusArgs = new Object[0];
        statusError = false;
    }
}
