package com.kkkxia.gtmachinetips.notebook;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.kkkxia.gtmachinetips.GTMachineTips;
import com.kkkxia.gtmachinetips.line.capture.LineCaptureManager;
import com.kkkxia.gtmachinetips.line.domain.EnergySupply;
import com.kkkxia.gtmachinetips.line.domain.LineValidation;
import com.kkkxia.gtmachinetips.line.domain.MachineCandidate;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.MachineLink;
import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.RecipeProduct;
import com.kkkxia.gtmachinetips.line.domain.VoltageTier;
import com.kkkxia.gtmachinetips.line.network.BeginCaptureResultMessage;
import com.kkkxia.gtmachinetips.line.network.CaptureResultMessage;
import com.kkkxia.gtmachinetips.line.network.DeleteLineResultMessage;
import com.kkkxia.gtmachinetips.line.network.LineEditLockStateMessage;
import com.kkkxia.gtmachinetips.line.network.LineMessages;
import com.kkkxia.gtmachinetips.line.network.LineNetwork;
import com.kkkxia.gtmachinetips.line.network.LinesSnapshotMessage;
import com.kkkxia.gtmachinetips.line.network.SaveLineResultMessage;
import com.kkkxia.gtmachinetips.line.overclock.OverclockMath;
import com.kkkxia.gtmachinetips.line.overclock.OverclockResult;
import com.kkkxia.gtmachinetips.line.store.LineNbt;

import gregtech.api.recipe.RecipeMap;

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
    private boolean pendingSaveIsMachine;
    private boolean pendingSaveIsGraph;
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

    private boolean capturePending;
    private long captureStartedAt;
    private UUID captureLineId;

    private final Map<UUID, EditLockInfo> editLocks = new HashMap<>();
    private UUID activeEditLockLineId;
    private boolean activeEditLockSelf;
    private String editLockMessageKey = "";
    private long lastEditLockHeartbeat;

    private boolean machineEditing;
    private boolean machineNew;
    private UUID machineLineId;
    private UUID machineId;
    private MachineHost machineHost;
    private String machineKey = "";
    private String machineName = "";
    private String machineRecipeMapId = "";
    private ItemStack machineIcon;
    private MachineOverclockProfile machineOverclockProfile = MachineOverclockProfile.unknown();
    private List<RecipeProduct> machineRecipeInputs = List.of();
    private List<RecipeProduct> machineRecipeOutputs = List.of();
    private List<Integer> machinePrimaryProductIndices = List.of();
    private List<Integer> machineSecondaryProductIndices = List.of();
    private boolean productSelectionOpen;
    private String machineNeiHandlerId = "";
    private int machineNeiRecipeIndex = -1;
    private int machineCanvasX;
    private int machineCanvasY;
    private int pendingNewMachineX;
    private int pendingNewMachineY;
    private long machineCreatedAt;
    private long machineRevision;
    private String machineRecipeName = "";
    private String machineRawEutText = "";
    private String machineDurationText = "";
    private String machineRecipeNote = "";
    private VoltageTier machineRecipeTier = VoltageTier.ULV;
    private boolean machineRecipeTierManual;
    private String machineVoltageText = "";
    private String machineAmperageText = "";
    private boolean machineDeleteConfirm;
    private boolean recipePickActive;
    private String recipePickMapId = "";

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
        machineEditing = false;
        deleteConfirm = false;
        machineDeleteConfirm = false;
        recipePickActive = false;
        snapshotPending = false;
        pendingSaveRequestId = -1;
        pendingDeleteRequestId = -1;
        pendingSaveIsMachine = false;
        pendingSaveIsGraph = false;
        clearStatus();
        requestSnapshot();
    }

    public void onScreenClosed() {
        if (!clientSide) return;
        if (recipePickActive || capturePending) return;
        editing = false;
        machineEditing = false;
        deleteConfirm = false;
        machineDeleteConfirm = false;
        recipePickActive = false;
        clearStatus();
    }

    public void onDisconnected() {
        if (!clientSide) return;
        lines = List.of();
        storeRevision = 0L;
        selectedLineId = null;
        editing = false;
        machineEditing = false;
        deleteConfirm = false;
        machineDeleteConfirm = false;
        recipePickActive = false;
        capturePending = false;
        snapshotPending = false;
        pendingSaveRequestId = -1;
        pendingDeleteRequestId = -1;
        pendingSaveIsMachine = false;
        pendingSaveIsGraph = false;
        pendingNewMachineX = 0;
        pendingNewMachineY = 0;
        editLocks.clear();
        activeEditLockLineId = null;
        activeEditLockSelf = false;
        editLockMessageKey = "";
        lastEditLockHeartbeat = 0L;
        clearStatus();
    }

    public void beginEditLock(UUID lineId) {
        if (!clientSide || lineId == null || activeEditLockLineId != null) return;
        activeEditLockLineId = lineId;
        activeEditLockSelf = false;
        editLockMessageKey = "";
        clearStatus();
        lastEditLockHeartbeat = System.currentTimeMillis();
        LineNetwork.acquireEditLock(lineId);
    }

    public void endEditLock() {
        if (!clientSide) return;
        if (activeEditLockLineId != null) {
            LineNetwork.releaseEditLock(activeEditLockLineId);
        }
        activeEditLockLineId = null;
        activeEditLockSelf = false;
        editLockMessageKey = "";
        clearStatus();
    }

    public void tickEditLock() {
        if (!clientSide || activeEditLockLineId == null || !activeEditLockSelf) return;
        long now = System.currentTimeMillis();
        if (now - lastEditLockHeartbeat < 5_000L) return;
        lastEditLockHeartbeat = now;
        LineNetwork.heartbeatEditLock(activeEditLockLineId);
    }

    public void applyEditLockState(LineEditLockStateMessage message) {
        if (!clientSide || message == null) return;
        UUID lineId;
        try {
            lineId = UUID.fromString(message.lineId());
        } catch (RuntimeException e) {
            editLockMessageKey = message.messageKey();
            return;
        }
        if (message.locked()) {
            editLocks.put(lineId, new EditLockInfo(message.ownerName(), message.self(), true));
        } else {
            editLocks.remove(lineId);
        }
        if (lineId.equals(activeEditLockLineId)) {
            activeEditLockSelf = message.self() && message.locked();
            editLockMessageKey = message.messageKey();
            if (!editLockMessageKey.isEmpty()) {
                setStatus(editLockMessageKey, true);
            }
            if (activeEditLockSelf) {
                lastEditLockHeartbeat = System.currentTimeMillis();
            }
        }
    }

    public EditLockInfo editLockInfo(UUID lineId) {
        return lineId == null ? null : editLocks.get(lineId);
    }

    public boolean isEditLockHeldBySelf(UUID lineId) {
        EditLockInfo info = editLockInfo(lineId);
        return info != null && info.self();
    }

    public boolean isEditLockedByOther(UUID lineId) {
        EditLockInfo info = editLockInfo(lineId);
        return info != null && info.locked() && !info.self();
    }

    public UUID activeEditLockLineId() {
        return activeEditLockLineId;
    }

    public boolean isActiveEditLockSelf() {
        return activeEditLockSelf;
    }

    public String editLockMessageKey() {
        return editLockMessageKey;
    }

    public record EditLockInfo(String ownerName, boolean self, boolean locked) {}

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
        if (machineEditing) {
            ProductionLine line = findLine(machineLineId);
            if (line == null || (!machineNew && findMachine(line, machineId) == null)) {
                machineEditing = false;
                setStatus(LineMessages.MACHINE_NOT_FOUND, true);
            }
        }
        if (LineMessages.LOADING.equals(statusKey)) {
            clearStatus();
        }
        if (activeEditLockLineId != null && findLine(activeEditLockLineId) == null) {
            activeEditLockLineId = null;
            activeEditLockSelf = false;
            editLockMessageKey = LineMessages.NOT_FOUND;
        }
    }

    public void applySaveResult(SaveLineResultMessage message) {
        if (!clientSide || message.requestId() != pendingSaveRequestId) return;
        boolean wasMachineSave = pendingSaveIsMachine;
        boolean wasGraphSave = pendingSaveIsGraph;
        pendingSaveRequestId = -1;
        pendingSaveIsMachine = false;
        pendingSaveIsGraph = false;
        storeRevision = message.revision();
        ProductionLine latest = readLine(message.line());
        if (latest != null) {
            replaceLine(latest);
        }
        if (message.success()) {
            if (wasMachineSave) {
                machineEditing = false;
                machineDeleteConfirm = false;
                recipePickActive = false;
            } else if (!wasGraphSave) {
                editing = false;
                deleteConfirm = false;
            }
            setStatus(LineMessages.SAVED, false);
            return;
        }
        setStatus(message.messageKey(), true);
        if (LineMessages.STALE.equals(message.messageKey()) || LineMessages.NOT_FOUND.equals(message.messageKey())) {
            editing = false;
            machineEditing = false;
            deleteConfirm = false;
            machineDeleteConfirm = false;
            recipePickActive = false;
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
            if (id.equals(activeEditLockLineId)) {
                activeEditLockLineId = null;
                activeEditLockSelf = false;
                editLockMessageKey = "";
            }
            setStatus(LineMessages.DELETED, false);
            return;
        }
        setStatus(message.messageKey(), true);
        if (LineMessages.STALE.equals(message.messageKey()) || LineMessages.NOT_FOUND.equals(message.messageKey())) {
            requestSnapshot();
        }
    }

    public void applyBeginCaptureResult(BeginCaptureResultMessage message) {
        if (!clientSide) return;
        if (!message.success()) {
            capturePending = false;
            captureLineId = null;
            setStatus(message.messageKey(), true);
        }
    }

    public void applyCaptureResult(CaptureResultMessage message) {
        if (!clientSide) return;
        capturePending = false;
        captureLineId = null;
        if (!message.success()) {
            pendingNewMachineX = 0;
            pendingNewMachineY = 0;
            setStatus(message.messageKey(), true);
            return;
        }
        MachineCandidate candidate = message.candidate();
        UUID lineId;
        try {
            lineId = UUID.fromString(message.lineId());
        } catch (IllegalArgumentException e) {
            setStatus(LineMessages.INVALID, true);
            return;
        }
        ProductionLine line = findLine(lineId);
        if (line == null || candidate == null) {
            setStatus(LineMessages.CAPTURE_LINE_MISSING, true);
            requestSnapshot();
            return;
        }
        selectedLineId = lineId;
        beginMachineDraft(lineId, candidate);
        setStatus(LineMessages.CAPTURE_DONE, false);
    }

    public void beginCapture() {
        beginCaptureAt(0, 0);
    }

    public void beginCaptureAt(int canvasX, int canvasY) {
        if (!clientSide || !hasSelection() || editing || machineEditing || isBusy() || isCapturing()) return;
        ProductionLine line = selectedLine().orElse(null);
        if (line == null) return;
        pendingNewMachineX = canvasX;
        pendingNewMachineY = canvasY;
        capturePending = true;
        captureStartedAt = System.currentTimeMillis();
        captureLineId = line.id();
        setStatus(LineMessages.CAPTURE_STARTED, false);
        LineNetwork.beginCapture(line.id());
    }

    public void cancelCapture() {
        if (!clientSide) return;
        if (capturePending) LineNetwork.cancelCapture();
        capturePending = false;
        captureLineId = null;
        pendingNewMachineX = 0;
        pendingNewMachineY = 0;
    }

    public boolean isCapturing() {
        if (!capturePending) return false;
        if (System.currentTimeMillis() - captureStartedAt > LineCaptureManager.TIMEOUT_MS) {
            capturePending = false;
            captureLineId = null;
            return false;
        }
        return true;
    }

    public void selectLineAt(int index) {
        if (!clientSide || editing
            || machineEditing
            || isBusy()
            || isCapturing()
            || index < 0
            || index >= lines.size()) {
            return;
        }
        selectedLineId = lines.get(index)
            .id();
        deleteConfirm = false;
        clearStatus();
    }

    public void beginCreate() {
        if (!clientSide || editing || machineEditing || isBusy() || isCapturing()) return;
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
        if (!clientSide || editing || machineEditing || isBusy() || isCapturing()) return;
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
            editingNew ? List.of() : base.links(),
            editingNew ? now : base.createdAt(),
            now,
            editingNew ? 1L : base.revision() + 1L);
        int requestId = nextRequestId++;
        pendingSaveRequestId = requestId;
        pendingSaveIsMachine = false;
        pendingSaveIsGraph = false;
        setStatus(LineMessages.SAVING, false);
        LineNetwork.saveLine(draft, editingNew ? 0L : base.revision(), requestId);
    }

    public void beginDelete() {
        if (!clientSide || !hasSelection() || editing || machineEditing || isBusy() || isCapturing()) return;
        deleteConfirm = true;
        clearStatus();
    }

    public void cancelDelete() {
        deleteConfirm = false;
    }

    public void confirmDelete() {
        if (!clientSide || !deleteConfirm || editing || machineEditing || isBusy()) return;
        ProductionLine line = selectedLine().orElse(null);
        if (line == null) return;
        int requestId = nextRequestId++;
        pendingDeleteRequestId = requestId;
        deleteConfirm = false;
        setStatus(LineMessages.DELETING, false);
        LineNetwork.deleteLine(line.id(), line.revision(), requestId);
    }

    public void beginMachineEditAt(int index) {
        if (!clientSide || editing || machineEditing || isBusy() || isCapturing()) return;
        productSelectionOpen = false;
        ProductionLine line = selectedLine().orElse(null);
        if (line == null || index < 0 || index >= line.machineCount()) return;
        MachineEntry machine = line.machines()
            .get(index);
        machineEditing = true;
        machineNew = false;
        machineLineId = line.id();
        machineId = machine.id();
        machineHost = machine.host();
        machineKey = machine.machineKey();
        machineName = machine.machineName();
        machineRecipeMapId = machine.recipeMapId();
        machineIcon = machine.machineIcon() == null ? null
            : machine.machineIcon()
                .copy();
        machineOverclockProfile = machine.overclockProfile();
        machineRecipeInputs = machine.recipe()
            .inputs();
        machineRecipeOutputs = machine.recipe()
            .outputs();
        machinePrimaryProductIndices = machine.recipe()
            .primaryProductIndices();
        machineSecondaryProductIndices = machine.recipe()
            .secondaryProductIndices();
        machineNeiHandlerId = machine.recipe()
            .neiHandlerId();
        machineNeiRecipeIndex = machine.recipe()
            .neiRecipeIndex();
        machineCanvasX = machine.canvasX();
        machineCanvasY = machine.canvasY();
        machineCreatedAt = machine.createdAt();
        machineRevision = machine.revision();
        RecipeCard recipe = machine.recipe();
        machineRecipeName = recipe.name();
        machineRawEutText = Long.toString(recipe.rawEut());
        machineDurationText = Integer.toString(recipe.durationTicks());
        machineRecipeTier = recipe.minVoltageTier();
        machineRecipeTierManual = true;
        machineRecipeNote = recipe.note();
        machineVoltageText = Long.toString(
            machine.energy()
                .voltage());
        machineAmperageText = Double.toString(
            machine.energy()
                .amperage());
        machineDeleteConfirm = false;
        recipePickActive = false;
        clearStatus();
    }

    private void beginMachineDraft(UUID lineId, MachineCandidate candidate) {
        machineEditing = true;
        machineNew = true;
        machineLineId = lineId;
        machineId = null;
        machineHost = candidate.host();
        machineKey = candidate.machineKey();
        machineName = candidate.machineName();
        machineRecipeMapId = candidate.recipeMapId();
        machineIcon = candidate.machineIcon() == null ? null
            : candidate.machineIcon()
                .copy();
        machineOverclockProfile = candidate.overclockProfile();
        machineCanvasX = pendingNewMachineX;
        machineCanvasY = pendingNewMachineY;
        pendingNewMachineX = 0;
        pendingNewMachineY = 0;
        machineCreatedAt = System.currentTimeMillis();
        machineRevision = 1L;
        machineRecipeName = "";
        machineRawEutText = "";
        machineDurationText = "";
        machineRecipeTier = VoltageTier.ULV;
        machineRecipeInputs = List.of();
        machineRecipeOutputs = List.of();
        machinePrimaryProductIndices = List.of();
        machineSecondaryProductIndices = List.of();
        productSelectionOpen = false;
        machineNeiHandlerId = "";
        machineNeiRecipeIndex = -1;
        machineRecipeTierManual = false;
        machineRecipeNote = "";
        machineVoltageText = machineOverclockProfile.ratedVoltage() > 0L
            ? Long.toString(machineOverclockProfile.ratedVoltage())
            : "";
        machineAmperageText = machineOverclockProfile.ratedAmperage() > 0
            ? Integer.toString(machineOverclockProfile.ratedAmperage())
            : "";
        machineDeleteConfirm = false;
        recipePickActive = false;
    }

    public void cancelMachineEdit() {
        if (!clientSide || !machineEditing || pendingSaveRequestId != -1) return;
        machineEditing = false;
        productSelectionOpen = false;
        machineDeleteConfirm = false;
        recipePickActive = false;
        clearStatus();
    }

    public String machineRecipeName() {
        return machineRecipeName;
    }

    public String machineRawEutText() {
        return machineRawEutText;
    }

    public String machineDurationText() {
        return machineDurationText;
    }

    public String machineRecipeNote() {
        return machineRecipeNote;
    }

    public String machineVoltageText() {
        return machineVoltageText;
    }

    public String machineAmperageText() {
        return machineAmperageText;
    }

    public void setMachineRecipeName(String value) {
        machineRecipeName = value == null ? "" : value;
    }

    public void setMachineRawEutText(String value) {
        machineRawEutText = value == null ? "" : value;
    }

    public void setMachineDurationText(String value) {
        machineDurationText = value == null ? "" : value;
    }

    public void setMachineRecipeNote(String value) {
        machineRecipeNote = value == null ? "" : value;
    }

    public void setMachineVoltageText(String value) {
        machineVoltageText = value == null ? "" : value;
    }

    public void setMachineAmperageText(String value) {
        machineAmperageText = value == null ? "" : value;
    }

    public String machineEditorTitle() {
        return StatCollector.translateToLocal(
            machineNew ? "gui.gtmachinetips.machine.new_title" : "gui.gtmachinetips.machine.edit_title");
    }

    public String machineHostText() {
        if (machineHost == null) return "";
        return StatCollector.translateToLocalFormatted(
            "gui.gtmachinetips.machine.host",
            machineHost.dimension(),
            machineHost.x(),
            machineHost.y(),
            machineHost.z());
    }

    public String machineRecipePoolText() {
        return StatCollector.translateToLocalFormatted(
            "gui.gtmachinetips.machine.recipe_pool",
            machineRecipeMapId.isEmpty() ? StatCollector.translateToLocal("gui.gtmachinetips.machine.recipe_pool_none")
                : machineRecipeMapId);
    }

    public MachineOverclockProfile machineOverclockProfile() {
        return machineOverclockProfile;
    }

    public List<RecipeProduct> machineRecipeInputs() {
        return machineRecipeInputs;
    }

    public List<RecipeProduct> machineRecipeOutputs() {
        return machineRecipeOutputs;
    }

    public List<Integer> machinePrimaryProductIndices() {
        return machinePrimaryProductIndices;
    }

    public List<Integer> machineSecondaryProductIndices() {
        return machineSecondaryProductIndices;
    }

    public String machinePrimaryProductLabel() {
        return productListLabel(machinePrimaryProductIndices);
    }

    public String machineSecondaryProductLabel() {
        return productListLabel(machineSecondaryProductIndices);
    }

    public String machineProductName(int index) {
        if (index < 0 || index >= machineRecipeOutputs.size()) return "";
        return machineRecipeOutputs.get(index)
            .displayName();
    }

    public boolean isMachineProductSelected(int index, boolean secondary) {
        return (secondary ? machineSecondaryProductIndices : machinePrimaryProductIndices).contains(index);
    }

    public void openProductSelection() {
        if (!machineEditing || machineRecipeOutputs.isEmpty()) return;
        productSelectionOpen = true;
    }

    public void closeProductSelection() {
        productSelectionOpen = false;
    }

    public boolean isProductSelectionOpen() {
        return productSelectionOpen;
    }

    public void toggleMachineProduct(int index, boolean secondary) {
        if (index < 0 || index >= machineRecipeOutputs.size()) return;
        List<Integer> primary = new ArrayList<>(machinePrimaryProductIndices);
        List<Integer> byproducts = new ArrayList<>(machineSecondaryProductIndices);
        toggleIndex(primary, byproducts, index, secondary);
        machinePrimaryProductIndices = List.copyOf(primary);
        machineSecondaryProductIndices = List.copyOf(byproducts);
    }

    /** Selects a hovered recipe output directly from the canvas. */
    public boolean selectRecipeProduct(UUID machineId, int outputIndex, boolean secondary) {
        if (!clientSide || isBusy() || machineId == null) return false;
        ProductionLine line = selectedLine().orElse(null);
        if (line == null) return false;
        MachineEntry machine = findMachine(line, machineId);
        if (machine == null) return false;
        RecipeCard card = machine.recipe();
        if (outputIndex < 0 || outputIndex >= card.outputs()
            .size()) {
            return false;
        }
        List<Integer> primary = new ArrayList<>(card.primaryProductIndices());
        List<Integer> byproducts = new ArrayList<>(card.secondaryProductIndices());
        toggleIndex(primary, byproducts, outputIndex, secondary);
        long now = System.currentTimeMillis();
        RecipeCard updatedCard = card.withSelection(primary, byproducts);
        List<MachineEntry> machines = new ArrayList<>(line.machines());
        for (int i = 0; i < machines.size(); i++) {
            if (machines.get(i)
                .id()
                .equals(machineId)) {
                machines.set(i, machine.withRecipe(updatedCard, now));
                break;
            }
        }
        saveGraph(machines, line.links());
        return true;
    }

    private static void toggleIndex(List<Integer> primary, List<Integer> secondary, int index, boolean wantSecondary) {
        List<Integer> target = wantSecondary ? secondary : primary;
        List<Integer> opposite = wantSecondary ? primary : secondary;
        if (target.contains(index)) {
            target.remove(Integer.valueOf(index));
        } else {
            target.add(index);
            opposite.remove(Integer.valueOf(index));
            Collections.sort(target);
        }
    }

    private String productListLabel(List<Integer> indices) {
        if (indices.isEmpty()) {
            return StatCollector.translateToLocal("gui.gtmachinetips.notebook.product_none");
        }
        StringBuilder result = new StringBuilder();
        for (int index : indices) {
            if (index < 0 || index >= machineRecipeOutputs.size()) continue;
            if (result.length() > 0) result.append(", ");
            result.append(
                machineRecipeOutputs.get(index)
                    .displayName());
        }
        return result.length() == 0 ? StatCollector.translateToLocal("gui.gtmachinetips.notebook.product_none")
            : result.toString();
    }

    public String machineRecipeTierLabel() {
        return currentRecipeTier().name();
    }

    public String machineRecipeTierText() {
        return StatCollector
            .translateToLocalFormatted("gui.gtmachinetips.machine.recipe_tier", machineRecipeTierLabel());
    }

    public void cycleMachineRecipeTier() {
        VoltageTier[] tiers = VoltageTier.values();
        machineRecipeTier = tiers[(currentRecipeTier().ordinal() + 1) % tiers.length];
        machineRecipeTierManual = true;
    }

    public String machineVoltageTierLabel() {
        Long voltage = parseLong(machineVoltageText);
        return voltage == null || voltage <= 0L ? "?"
            : VoltageTier.tierForVoltage(voltage)
                .name();
    }

    public String machineVoltageTierText() {
        return StatCollector
            .translateToLocalFormatted("gui.gtmachinetips.machine.voltage_tier", machineVoltageTierLabel());
    }

    public boolean canPickRecipe() {
        return machineEditing && !machineRecipeMapId.isEmpty() && !recipePickActive && !isBusy();
    }

    public void cycleMachineVoltageTier() {
        Long parsed = parseLong(machineVoltageText);
        long current = parsed == null ? 0L : parsed;
        VoltageTier[] tiers = VoltageTier.values();
        VoltageTier next = VoltageTier.ULV;
        for (VoltageTier tier : tiers) {
            if (tier.standardVoltage() > current) {
                next = tier;
                break;
            }
        }
        machineVoltageText = Long.toString(next.standardVoltage());
    }

    public String machineEnergySummary() {
        Long voltage = parseLong(machineVoltageText);
        Double amperage = parseDouble(machineAmperageText);
        if (voltage == null || voltage <= 0L || amperage == null || !Double.isFinite(amperage) || amperage <= 0.0D) {
            return "";
        }
        return StatCollector.translateToLocalFormatted(
            "gui.gtmachinetips.machine.supply_summary",
            formatDouble(amperage),
            voltage,
            formatDouble(voltage * amperage));
    }

    public OverclockResult machineOverclockResult() {
        if (machineOverclockProfile.family() == MachineOverclockProfile.OverclockFamily.UNKNOWN) {
            return OverclockResult.unknownProfile();
        }
        if (machineOverclockProfile.family() == MachineOverclockProfile.OverclockFamily.UNSUPPORTED_SPECIAL) {
            return OverclockResult.unsupported();
        }
        Long voltage = parseLong(machineVoltageText);
        Double amperage = parseDouble(machineAmperageText);
        Long rawEut = parseLong(machineRawEutText);
        Long duration = parseLong(machineDurationText);
        if (voltage == null || voltage <= 0L
            || amperage == null
            || !Double.isFinite(amperage)
            || amperage <= 0.0D
            || rawEut == null
            || rawEut <= 0L
            || duration == null
            || duration < 1L
            || duration > Integer.MAX_VALUE) {
            return OverclockResult.invalidRecipe();
        }
        EnergySupply energy;
        try {
            energy = new EnergySupply(voltage, amperage);
        } catch (IllegalArgumentException e) {
            return OverclockResult.invalidRecipe();
        }
        RecipeCard recipe = new RecipeCard(
            machineRecipeName == null ? "" : machineRecipeName,
            rawEut,
            duration.intValue(),
            currentRecipeTier(),
            machineRecipeNote,
            machineRecipeInputs,
            machineRecipeOutputs,
            machinePrimaryProductIndices,
            machineSecondaryProductIndices,
            machineNeiHandlerId,
            machineNeiRecipeIndex);
        return OverclockMath.calculate(machineOverclockProfile, recipe, energy);
    }

    public String machineOverclockSummary() {
        OverclockResult result = machineOverclockResult();
        return switch (result.status()) {
            case OK -> {
                String summary = StatCollector.translateToLocalFormatted(
                    "gui.gtmachinetips.machine.overclock_summary",
                    result.overclocks(),
                    result.calculatedEut(),
                    result.calculatedDuration());
                if (result.clippedVoltage()) {
                    summary += " "
                        + StatCollector.translateToLocal("gui.gtmachinetips.machine.overclock_clipped_voltage");
                }
                if (result.clippedAmperage()) {
                    summary += " "
                        + StatCollector.translateToLocal("gui.gtmachinetips.machine.overclock_clipped_amperage");
                }
                if (result.fractionalAmperage()) {
                    summary += " "
                        + StatCollector.translateToLocal("gui.gtmachinetips.machine.overclock_fractional_amperage");
                }
                yield summary;
            }
            case INSUFFICIENT_POWER -> StatCollector
                .translateToLocalFormatted("gui.gtmachinetips.machine.overclock_insufficient", result.calculatedEut());
            case INVALID_RECIPE -> StatCollector.translateToLocal("gui.gtmachinetips.machine.overclock_invalid");
            case UNSUPPORTED -> StatCollector.translateToLocal("gui.gtmachinetips.machine.overclock_unsupported");
            case UNKNOWN_PROFILE -> StatCollector.translateToLocal("gui.gtmachinetips.machine.overclock_unknown");
        };
    }

    public void beginRecipePick() {
        if (!clientSide || !machineEditing || recipePickActive) return;
        if (machineRecipeMapId.isEmpty()) {
            setStatus(LineMessages.RECIPE_POOL_UNAVAILABLE, true);
            return;
        }
        recipePickActive = true;
        recipePickMapId = machineRecipeMapId;
        if (!GTMachineTips.proxy.openRecipePool(recipePickMapId)) {
            cancelRecipePick();
            setStatus(LineMessages.RECIPE_POOL_UNAVAILABLE, true);
        }
    }

    public void cancelRecipePick() {
        recipePickActive = false;
        recipePickMapId = "";
    }

    public boolean canAcceptNeiRecipe() {
        return clientSide && machineEditing && recipePickActive && !recipePickMapId.isEmpty();
    }

    public String recipePickMapId() {
        return recipePickMapId;
    }

    public void acceptNeiRecipe(RecipeCard card) {
        if (!canAcceptNeiRecipe() || card == null) return;
        machineRecipeName = card.name();
        machineRawEutText = Long.toString(card.rawEut());
        machineDurationText = Integer.toString(card.durationTicks());
        machineRecipeTier = card.minVoltageTier();
        machineRecipeTierManual = true;
        machineRecipeNote = card.note();
        machineRecipeInputs = card.inputs();
        machineRecipeOutputs = card.outputs();
        machinePrimaryProductIndices = card.primaryProductIndices();
        machineSecondaryProductIndices = card.secondaryProductIndices();
        machineNeiHandlerId = card.neiHandlerId();
        machineNeiRecipeIndex = card.neiRecipeIndex();
        productSelectionOpen = false;
        recipePickActive = false;
        recipePickMapId = "";
        setStatus(LineMessages.RECIPE_ADDED, false);
    }

    public void beginMachineDelete() {
        if (!clientSide || !machineEditing || isBusy()) return;
        if (machineNew) {
            cancelMachineEdit();
            return;
        }
        machineDeleteConfirm = true;
    }

    public void cancelMachineDelete() {
        machineDeleteConfirm = false;
    }

    public void confirmMachineDelete() {
        if (!clientSide || !machineEditing || !machineDeleteConfirm || isBusy()) return;
        ProductionLine line = findLine(machineLineId);
        if (line == null) {
            machineEditing = false;
            setStatus(LineMessages.MACHINE_NOT_FOUND, true);
            return;
        }
        long now = System.currentTimeMillis();
        ProductionLine updated = line.withoutMachine(machineId, now);
        machineDeleteConfirm = false;
        submitMachineSave(updated, line.revision());
    }

    public void saveMachine() {
        if (!clientSide || !machineEditing || pendingSaveRequestId != -1) return;
        productSelectionOpen = false;
        ProductionLine line = findLine(machineLineId);
        if (line == null || machineHost == null) {
            machineEditing = false;
            setStatus(LineMessages.MACHINE_NOT_FOUND, true);
            return;
        }
        String recipeName = machineRecipeName == null ? "" : machineRecipeName.trim();
        if (recipeName.isEmpty()) {
            setStatus(LineMessages.RECIPE_NAME_EMPTY, true);
            return;
        }
        if (recipeName.length() > LineValidation.MAX_RECIPE_NAME) {
            setStatus(LineMessages.RECIPE_NAME_TOO_LONG, true);
            return;
        }
        Long rawEut = parseLong(machineRawEutText);
        if (rawEut == null || rawEut < 0L || rawEut > LineValidation.MAX_RAW_EUT) {
            setStatus(LineMessages.RECIPE_RAW_INVALID, true);
            return;
        }
        Integer duration = parseInteger(machineDurationText);
        if (duration == null || duration < 1 || duration > LineValidation.MAX_DURATION_TICKS) {
            setStatus(LineMessages.RECIPE_DURATION_INVALID, true);
            return;
        }
        String note = machineRecipeNote == null ? "" : machineRecipeNote;
        if (note.length() > LineValidation.MAX_RECIPE_NOTE) {
            setStatus(LineMessages.RECIPE_NOTE_TOO_LONG, true);
            return;
        }
        VoltageTier tier = currentRecipeTier();
        RecipeCard card = new RecipeCard(
            recipeName,
            rawEut,
            duration,
            tier,
            note,
            machineRecipeInputs,
            machineRecipeOutputs,
            machinePrimaryProductIndices,
            machineSecondaryProductIndices,
            machineNeiHandlerId,
            machineNeiRecipeIndex);

        Long voltage = parseLong(machineVoltageText);
        Double amperage = parseDouble(machineAmperageText);
        if (voltage == null || voltage <= 0L || voltage > VoltageTier.MAX.standardVoltage()) {
            setStatus(LineMessages.ENERGY_VOLTAGE_INVALID, true);
            return;
        }
        if (amperage == null || !Double.isFinite(amperage)
            || amperage <= 0.0D
            || amperage > EnergySupply.MAX_AMPERAGE) {
            setStatus(LineMessages.ENERGY_AMPERAGE_INVALID, true);
            return;
        }
        EnergySupply energy = new EnergySupply(voltage, amperage);

        long now = System.currentTimeMillis();
        MachineEntry entry;
        List<MachineEntry> machines = new ArrayList<>(
            line.machines()
                .size() + 1);
        if (machineNew) {
            entry = MachineEntry.create(
                machineHost,
                machineKey,
                machineName,
                machineRecipeMapId,
                card,
                energy,
                machineIcon,
                machineOverclockProfile,
                machineCanvasX,
                machineCanvasY,
                now);
            machines.addAll(line.machines());
            machines.add(entry);
        } else {
            MachineEntry existing = findMachine(line, machineId);
            if (existing == null) {
                machineEditing = false;
                setStatus(LineMessages.MACHINE_NOT_FOUND, true);
                return;
            }
            entry = existing.withContent(
                machineHost,
                machineKey,
                machineName,
                machineRecipeMapId,
                machineIcon,
                machineOverclockProfile,
                card,
                energy,
                existing.canvasX(),
                existing.canvasY(),
                machineCreatedAt,
                now,
                machineRevision + 1L);
            for (MachineEntry machine : line.machines()) {
                machines.add(
                    machine.id()
                        .equals(machineId) ? entry : machine);
            }
        }
        ProductionLine updated = new ProductionLine(
            line.id(),
            line.name(),
            line.description(),
            machines,
            line.links(),
            line.createdAt(),
            now,
            line.revision() + 1L);
        submitMachineSave(updated, line.revision());
    }

    public void saveGraph(List<MachineEntry> machines, List<MachineLink> links) {
        if (!clientSide || pendingSaveRequestId != -1) return;
        ProductionLine line = selectedLine().orElse(null);
        if (line == null) return;
        long now = System.currentTimeMillis();
        ProductionLine updated = new ProductionLine(
            line.id(),
            line.name(),
            line.description(),
            machines,
            links,
            line.createdAt(),
            now,
            line.revision() + 1L);
        int requestId = nextRequestId++;
        pendingSaveRequestId = requestId;
        pendingSaveIsMachine = false;
        pendingSaveIsGraph = true;
        setStatus(LineMessages.SAVING, false);
        LineNetwork.saveLine(updated, line.revision(), requestId);
    }

    private void submitMachineSave(ProductionLine updated, long targetRevision) {
        int requestId = nextRequestId++;
        pendingSaveRequestId = requestId;
        pendingSaveIsMachine = true;
        pendingSaveIsGraph = false;
        setStatus(LineMessages.SAVING, false);
        LineNetwork.saveLine(updated, targetRevision, requestId);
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

    public UUID selectedLineIdForUi() {
        return selectedLineId;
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

    public int machineCount() {
        ProductionLine line = selectedLine().orElse(null);
        return line == null ? 0 : line.machineCount();
    }

    public String machineLabel(int index) {
        ProductionLine line = selectedLine().orElse(null);
        if (line == null || index < 0 || index >= line.machineCount()) return "";
        MachineEntry machine = line.machines()
            .get(index);
        String name = machine.machineName();
        if (name.length() > 12) {
            name = name.substring(0, 11) + "...";
        }
        return name + " ("
            + machine.host()
                .x()
            + ","
            + machine.host()
                .y()
            + ","
            + machine.host()
                .z()
            + ")";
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

    public boolean isMachineEditing() {
        return machineEditing;
    }

    public boolean isMachineNew() {
        return machineNew;
    }

    public boolean isMachineDeleteConfirm() {
        return machineDeleteConfirm;
    }

    public boolean isRecipePickActive() {
        return recipePickActive;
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

    public boolean canAddMachine() {
        return hasSelection() && !editing && !machineEditing && !isBusy() && !isCapturing();
    }

    public long storeRevision() {
        return storeRevision;
    }

    private VoltageTier currentRecipeTier() {
        if (machineRecipeTierManual) {
            return machineRecipeTier == null ? VoltageTier.ULV : machineRecipeTier;
        }
        Long raw = parseLong(machineRawEutText);
        if (raw == null || raw < 0L) return VoltageTier.ULV;
        RecipeMap<?> recipeMap = RecipeMap.ALL_RECIPE_MAPS.get(machineRecipeMapId);
        int amperage = recipeMap == null ? 1 : Math.max(1, recipeMap.getAmperage());
        return VoltageTier.tierForRecipeEut(raw / amperage);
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

    private MachineEntry findMachine(ProductionLine line, UUID id) {
        if (line == null || id == null) return null;
        for (MachineEntry machine : line.machines()) {
            if (machine.id()
                .equals(id)) {
                return machine;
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

    private static Long parseLong(String value) {
        if (value == null) return null;
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseInteger(String value) {
        if (value == null) return null;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Double parseDouble(String value) {
        if (value == null) return null;
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatDouble(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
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
