package com.kkkxia.gtmachinetips.line.store;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.util.Constants;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.kkkxia.gtmachinetips.line.domain.LineValidation;
import com.kkkxia.gtmachinetips.line.domain.LineValidationException;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.ProductionLine;

/** World-scoped line store; owns line revisions and the global machine-host index. */
public class LineStore extends WorldSavedData {

    public static final String DATA_NAME = "gtmachinetips_lines";
    public static final int SCHEMA_VERSION = 1;

    private static final Logger LOG = LogManager.getLogger("gtmachinetips");

    private final Map<UUID, ProductionLine> lines = new LinkedHashMap<>();
    private final Map<MachineHost, UUID> lineByHost = new HashMap<>();
    private final LongSupplier clock;
    private long storeRevision;

    public LineStore(String name) {
        this(name, System::currentTimeMillis);
    }

    public LineStore(String name, LongSupplier clock) {
        super(name);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public static LineStore get() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.worldServers.length == 0) {
            return null;
        }
        MapStorage storage = server.worldServers[0].mapStorage;
        WorldSavedData data = storage.loadData(LineStore.class, DATA_NAME);
        if (data instanceof LineStore store) {
            return store;
        }
        LineStore store = new LineStore(DATA_NAME);
        storage.setData(DATA_NAME, store);
        return store;
    }

    public List<ProductionLine> getLines() {
        return List.copyOf(lines.values());
    }

    public int getLineCount() {
        return lines.size();
    }

    public long getStoreRevision() {
        return storeRevision;
    }

    public ProductionLine getLine(UUID id) {
        return lines.get(id);
    }

    public ProductionLine getLineByHost(MachineHost host) {
        UUID lineId = lineByHost.get(host);
        return lineId == null ? null : lines.get(lineId);
    }

    /**
     * Creates or updates a line. New lines use targetRevision 0; updates must match the stored line revision.
     */
    public ProductionLine saveLine(ProductionLine line, long targetRevision) {
        Objects.requireNonNull(line, "line");
        LineValidation.validateOrThrow(line);

        ProductionLine existing = lines.get(line.id());
        if (existing == null) {
            if (targetRevision != 0L) {
                throw new LineValidationException("line.revision.stale");
            }
            if (lines.size() >= LineValidation.MAX_LINES) {
                throw new LineValidationException("line.limit.lines");
            }
        } else if (targetRevision != existing.revision()) {
            throw new LineValidationException("line.revision.stale");
        }

        ensureHostsAvailable(line, existing);

        long now = clock.getAsLong();
        List<MachineEntry> machines = normalizeMachines(line.machines(), existing, now);
        ProductionLine stored = new ProductionLine(
            line.id(),
            line.name(),
            line.description(),
            machines,
            line.links(),
            existing == null ? now : existing.createdAt(),
            now,
            existing == null ? 1L : existing.revision() + 1L);
        LineValidation.validateOrThrow(stored);

        if (existing != null) {
            removeHostIndex(existing);
        }
        lines.put(stored.id(), stored);
        addHostIndex(stored);
        storeRevision++;
        markDirty();
        return stored;
    }

    public ProductionLine deleteLine(UUID id, long targetRevision) {
        ProductionLine existing = lines.get(id);
        if (existing == null) {
            throw new LineValidationException("line.not_found");
        }
        if (targetRevision != existing.revision()) {
            throw new LineValidationException("line.revision.stale");
        }
        removeHostIndex(existing);
        lines.remove(id);
        storeRevision++;
        markDirty();
        return existing;
    }

    private void ensureHostsAvailable(ProductionLine line, ProductionLine existing) {
        for (MachineEntry machine : line.machines()) {
            UUID owner = lineByHost.get(machine.host());
            if (owner != null && (existing == null || !owner.equals(existing.id()))) {
                throw new LineValidationException("line.machine.host_in_other_line");
            }
        }
    }

    private List<MachineEntry> normalizeMachines(List<MachineEntry> incoming, ProductionLine existing, long now) {
        Map<UUID, MachineEntry> oldById = new HashMap<>();
        if (existing != null) {
            for (MachineEntry machine : existing.machines()) {
                oldById.put(machine.id(), machine);
            }
        }

        List<MachineEntry> result = new ArrayList<>(incoming.size());
        for (MachineEntry machine : incoming) {
            MachineEntry old = oldById.get(machine.id());
            if (old == null) {
                result.add(
                    machine.withContent(
                        machine.host(),
                        machine.machineKey(),
                        machine.machineName(),
                        machine.recipeMapId(),
                        machine.machineIcon(),
                        machine.overclockProfile(),
                        machine.recipe(),
                        machine.energy(),
                        machine.canvasX(),
                        machine.canvasY(),
                        now,
                        now,
                        1L));
                continue;
            }
            boolean changed = !old.sameContent(machine);
            result.add(
                machine.withContent(
                    machine.host(),
                    machine.machineKey(),
                    machine.machineName(),
                    machine.recipeMapId(),
                    machine.machineIcon(),
                    machine.overclockProfile(),
                    machine.recipe(),
                    machine.energy(),
                    machine.canvasX(),
                    machine.canvasY(),
                    old.createdAt(),
                    changed ? now : old.updatedAt(),
                    changed ? old.revision() + 1L : old.revision()));
        }
        return result;
    }

    private void addHostIndex(ProductionLine line) {
        for (MachineEntry machine : line.machines()) {
            UUID previous = lineByHost.put(machine.host(), line.id());
            if (previous != null && !previous.equals(line.id())) {
                throw new IllegalStateException("Machine host index collision");
            }
        }
    }

    private void removeHostIndex(ProductionLine line) {
        for (MachineEntry machine : line.machines()) {
            lineByHost.remove(machine.host(), line.id());
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        compound.setInteger("version", SCHEMA_VERSION);
        compound.setLong("revision", storeRevision);
        compound.setTag("lines", LineNbt.writeLines(List.copyOf(lines.values())));
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        lines.clear();
        lineByHost.clear();
        storeRevision = 0L;

        int version = compound.getInteger("version");
        if (version != SCHEMA_VERSION) {
            LOG.warn(
                "Not loading production lines: unsupported schema version {} (expected {})",
                version,
                SCHEMA_VERSION);
            return;
        }
        storeRevision = compound.getLong("revision");

        NBTTagList lineTags = compound.getTagList("lines", Constants.NBT.TAG_COMPOUND);
        Set<UUID> lineIds = new HashSet<>();
        Set<MachineHost> hosts = new HashSet<>();
        for (int i = 0; i < lineTags.tagCount(); i++) {
            try {
                ProductionLine line = LineNbt.readLine(lineTags.getCompoundTagAt(i), this::warn);
                LineValidation.validateOrThrow(line);
                if (!lineIds.add(line.id())) {
                    warn("Skipping duplicate production line id " + line.id());
                    continue;
                }
                if (hasHostConflict(line, hosts)) {
                    warn("Skipping production line " + line.id() + " because a machine host is already assigned");
                    continue;
                }
                for (MachineEntry machine : line.machines()) {
                    hosts.add(machine.host());
                }
                lines.put(line.id(), line);
            } catch (RuntimeException e) {
                warn("Skipping malformed production line at index " + i + ": " + e.getMessage());
            }
        }

        for (ProductionLine line : lines.values()) {
            for (MachineEntry machine : line.machines()) {
                lineByHost.put(machine.host(), line.id());
            }
        }
    }

    private static boolean hasHostConflict(ProductionLine line, Set<MachineHost> seenHosts) {
        for (MachineEntry machine : line.machines()) {
            if (seenHosts.contains(machine.host())) {
                return true;
            }
        }
        return false;
    }

    private void warn(String message) {
        LOG.warn(message);
    }
}
