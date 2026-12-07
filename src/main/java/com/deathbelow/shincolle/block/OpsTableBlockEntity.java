package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.entity.ShipEntity;
import com.deathbelow.shincolle.entity.SiteWork;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Operations Table: the controller of one work area. The area is the outline of touching Frame blocks around the
 * table (at least 4 x 4 inside, at most 48 per side; one Frame pillar sets the height, otherwise 8 blocks). The table
 * holds the area's name and job, the fleet assigned to it (Command Scepter on the table), which of its ships are on
 * standby, and two job slots (e.g. what to cook and the fuel). Cranes inside the outline join automatically.
 */
public class OpsTableBlockEntity extends BlockEntity implements MenuProvider {
    public static final int MAX_SIDE = 48, MIN_INSIDE = 4, DEFAULT_HEIGHT = 8;
    public static final int AREA_OK = 0, AREA_NO_FRAMES = 1, AREA_TOO_SMALL = 2, AREA_TOO_BIG = 3;
    public static final String[] AREA_KEYS = {"ok", "no_frames", "too_small", "too_big"};

    /** Loaded tables per dimension, so ships can find theirs. */
    private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new HashMap<>();

    private UUID owner;
    private String name = "";
    private int job;
    private String fleetId = "", fleetName = "";
    private final List<UUID> members = new ArrayList<>();
    private final List<String> memberNames = new ArrayList<>();
    private final Set<UUID> standby = new HashSet<>();
    private final SimpleContainer items = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            OpsTableBlockEntity.this.setChanged();
        }
    };

    // area (recomputed from the frames)
    private int areaState = AREA_NO_FRAMES;
    private int minX, maxX, minZ, maxZ, ringY, topY;
    private final List<BlockPos> cranes = new ArrayList<>();
    private final List<BlockPos> furnaces = new ArrayList<>();
    private final List<BlockPos> chests = new ArrayList<>();
    private boolean rescan = true;

    /** Display rows sent to the client: ships ("uuid|name|state") and cranes ("x|y|z|tag|mode|used|size"). */
    private List<String> shipRows = new ArrayList<>(), craneRows = new ArrayList<>();
    /** Quarry: where water or lava stops the dig (shown on the table), or null. */
    private BlockPos blocked;
    /** Quarry: the layer being cleared (0 = the top 3 blocks). */
    public int quarryLayer;
    /** Blocks a ship is working on, so two ships don't pick the same one. */
    private final Map<BlockPos, UUID> reserved = new HashMap<>();
    private final Map<BlockPos, Long> reservedAt = new HashMap<>();

    public OpsTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.OPS_TABLE_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ lookups

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) {
            LOADED.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(worldPosition.immutable());
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            Set<BlockPos> s = LOADED.get(level.dimension());
            if (s != null) {
                s.remove(worldPosition);
            }
        }
    }

    /** The table this ship works for: her fleet is assigned to it, she isn't on standby, and its area is valid. */
    public static OpsTableBlockEntity find(ShipEntity ship) {
        if (!ship.inFleet() || ship.getOwnerReference() == null) {
            return null;
        }
        Set<BlockPos> s = LOADED.get(ship.level().dimension());
        if (s == null) {
            return null;
        }
        UUID o = ship.getOwnerReference().getUUID();
        for (BlockPos p : List.copyOf(s)) {
            if (ship.level().getBlockEntity(p) instanceof OpsTableBlockEntity t && o.equals(t.owner)
                    && ship.getFleetId().equals(t.fleetId) && !t.standby.contains(ship.getUUID())) {
                return t;
            }
        }
        return null;
    }

    public UUID getOwner() { return owner; }
    public void setOwner(UUID owner) { this.owner = owner; setChanged(); }
    public String getName() { return name; }
    public int getJob() { return job; }
    public String getFleetName() { return fleetName; }
    public String getFleetId() { return fleetId; }
    public SimpleContainer getItems() { return items; }
    public boolean areaValid() { return areaState == AREA_OK; }
    public int areaState() { return areaState; }
    public int minX() { return minX; }
    public int maxX() { return maxX; }
    public int minZ() { return minZ; }
    public int maxZ() { return maxZ; }
    public int ringY() { return ringY; }
    public int topY() { return topY; }
    public List<BlockPos> cranes() { return cranes; }
    public List<BlockPos> furnaces() { return furnaces; }
    public List<BlockPos> chests() { return chests; }
    public List<String> shipRows() { return shipRows; }
    public List<String> craneRows() { return craneRows; }
    public BlockPos blockedAt() { return blocked; }
    public boolean isStandby(UUID id) { return standby.contains(id); }

    public void setBlocked(BlockPos p) {
        if (!java.util.Objects.equals(p, blocked)) {
            blocked = p;
            sync();
        }
    }

    /** Inside the outline (x/z strictly inside the frames). */
    public boolean insideXZ(double x, double z) {
        return x >= minX + 1 && x < maxX && z >= minZ + 1 && z < maxZ;
    }

    /** The whole area as a box, from deep below (quarries) to the top. */
    public AABB box() {
        return new AABB(minX, ringY - 256, minZ, maxX + 1, topY + 1, maxZ + 1);
    }

    /** The area above ground (for animals, crops, trees). */
    public AABB surfaceBox() {
        return new AABB(minX + 1, ringY - 2, minZ + 1, maxX, topY + 1, maxZ);
    }

    public void setName(String n) {
        name = n.length() > 32 ? n.substring(0, 32) : n;
        sync();
    }

    public void setJob(int j) {
        job = Math.floorMod(j, SiteWork.JOBS);
        reserved.clear();
        sync();
    }

    public void toggleStandby(UUID id) {
        if (!standby.remove(id)) {
            standby.add(id);
        }
        updateRows();
        sync();
    }

    /** Command Scepter on the table: assign that fleet here (again: release it). Returns true when assigned. */
    public boolean assignFleet(String id, String fname, List<UUID> ids, List<String> names) {
        if (id.equals(fleetId)) {
            fleetId = "";
            fleetName = "";
            members.clear();
            memberNames.clear();
            standby.clear();
            sync();
            return false;
        }
        fleetId = id;
        fleetName = fname;
        members.clear();
        members.addAll(ids);
        memberNames.clear();
        memberNames.addAll(names);
        standby.clear();
        updateRows();
        sync();
        return true;
    }

    // ------------------------------------------------------------------ reservations (two ships, one block)

    public boolean reserve(BlockPos p, ShipEntity ship) {
        long now = level.getGameTime();
        UUID who = reserved.get(p);
        Long at = reservedAt.get(p);
        if (who != null && !who.equals(ship.getUUID()) && at != null && now - at < 200) {
            return false;
        }
        reserved.put(p.immutable(), ship.getUUID());
        reservedAt.put(p.immutable(), now);
        return true;
    }

    public boolean reservedByOther(BlockPos p, ShipEntity ship) {
        UUID who = reserved.get(p);
        Long at = reservedAt.get(p);
        return who != null && !who.equals(ship.getUUID()) && at != null && level.getGameTime() - at < 200;
    }

    public void release(BlockPos p) {
        reserved.remove(p);
        reservedAt.remove(p);
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, OpsTableBlockEntity be) {
        long t = level.getGameTime();
        if (be.rescan || t % 100 == 0) {
            be.rescan = false;
            be.scanArea((ServerLevel) level);
        }
        if (t % 20 == 0) {
            be.updateRows();
        }
    }

    /** Frames placed or broken nearby: look again next tick. */
    public static void framesChanged(Level level, BlockPos pos) {
        Set<BlockPos> s = LOADED.get(level.dimension());
        if (s == null) {
            return;
        }
        for (BlockPos p : s) {
            if (p.closerThan(pos, MAX_SIDE + 4) && level.getBlockEntity(p) instanceof OpsTableBlockEntity t) {
                t.rescan = true;
            }
        }
    }

    private static boolean frame(Level level, BlockPos p) {
        return level.getBlockState(p).is(ModBlocks.FRAME.get());
    }

    /** Finds the frame outline around the table (smallest one that encloses it), then the cranes, furnaces and chests in it. */
    private void scanArea(ServerLevel level) {
        int old = java.util.Objects.hash(areaState, minX, maxX, minZ, maxZ, ringY, topY, cranes, furnaces.size(), chests.size());
        BlockPos t = worldPosition;
        Set<BlockPos> seen = new HashSet<>();
        int best = Integer.MAX_VALUE;
        int[] found = null;
        boolean sawFrames = false, tooBig = false, tooSmall = false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -3; dy <= 1; dy++) {
            for (int dx = -MAX_SIDE; dx <= MAX_SIDE; dx++) {
                for (int dz = -MAX_SIDE; dz <= MAX_SIDE; dz++) {
                    m.set(t.getX() + dx, t.getY() + dy, t.getZ() + dz);
                    if (seen.contains(m) || !frame(level, m)) {
                        continue;
                    }
                    sawFrames = true;
                    int[] b = flood(level, m.immutable(), seen);
                    if (b == null) {
                        tooBig = true;
                        continue;
                    }
                    // must enclose the table
                    if (!(b[0] < t.getX() && t.getX() < b[1] && b[4] < t.getZ() && t.getZ() < b[5])) {
                        continue;
                    }
                    if (b[1] - b[0] + 1 > MAX_SIDE || b[5] - b[4] + 1 > MAX_SIDE) {
                        tooBig = true;
                        continue;
                    }
                    if (b[1] - b[0] - 1 < MIN_INSIDE || b[5] - b[4] - 1 < MIN_INSIDE) {
                        tooSmall = true;
                        continue;
                    }
                    int area = (b[1] - b[0]) * (b[5] - b[4]);
                    if (area < best) {
                        best = area;
                        found = b;
                    }
                }
            }
        }
        cranes.clear();
        furnaces.clear();
        chests.clear();
        if (found == null) {
            areaState = tooSmall ? AREA_TOO_SMALL : tooBig ? AREA_TOO_BIG : AREA_NO_FRAMES;
            if (!sawFrames) {
                areaState = AREA_NO_FRAMES;
            }
        } else {
            if (areaState != AREA_OK || minX != found[0] || maxX != found[1] || minZ != found[4] || maxZ != found[5] || ringY != found[2]) {
                quarryLayer = 0; // a new outline: the quarry starts over from the top (finished layers are skipped quickly)
            }
            areaState = AREA_OK;
            minX = found[0];
            maxX = found[1];
            ringY = found[2];
            topY = found[3] > found[2] ? found[3] : found[2] + DEFAULT_HEIGHT;
            minZ = found[4];
            maxZ = found[5];
            // Block entities in the area: cranes (inside the outline, any height up to 8 above), furnaces, chests.
            for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
                for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) {
                        continue;
                    }
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        BlockPos p = be.getBlockPos();
                        if (p.getX() < minX || p.getX() > maxX || p.getZ() < minZ || p.getZ() > maxZ || p.getY() > topY + 8
                                || p.getY() < level.getMinY()) {
                            continue;
                        }
                        if (be instanceof CraneBlockEntity c && (c.owner() == null || c.owner().equals(owner))) {
                            cranes.add(p.immutable());
                        } else if (be instanceof AbstractFurnaceBlockEntity) {
                            furnaces.add(p.immutable());
                        } else if (be instanceof Container && !(be instanceof CraneBlockEntity) && !isCraneChest(level, p)) {
                            chests.add(p.immutable());
                        }
                    }
                }
            }
            cranes.sort(java.util.Comparator.comparingInt((BlockPos p) -> p.getX()).thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY));
        }
        int now = java.util.Objects.hash(areaState, minX, maxX, minZ, maxZ, ringY, topY, cranes, furnaces.size(), chests.size());
        if (now != old) {
            sync();
        }
    }

    private boolean isCraneChest(Level level, BlockPos p) {
        for (BlockPos c : cranes) {
            if (level.getBlockEntity(c) instanceof CraneBlockEntity crane && p.equals(crane.chestPos(level))) {
                return true;
            }
        }
        return false;
    }

    /** Connected frames (also diagonally): {minX, maxX, minY, maxY, minZ, maxZ}, or null when the structure is huge. */
    private static int[] flood(Level level, BlockPos start, Set<BlockPos> seen) {
        int[] b = {start.getX(), start.getX(), start.getY(), start.getY(), start.getZ(), start.getZ()};
        java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
        q.add(start);
        seen.add(start);
        int count = 0;
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            if (++count > 8000) {
                return null;
            }
            b[0] = Math.min(b[0], p.getX());
            b[1] = Math.max(b[1], p.getX());
            b[2] = Math.min(b[2], p.getY());
            b[3] = Math.max(b[3], p.getY());
            b[4] = Math.min(b[4], p.getZ());
            b[5] = Math.max(b[5], p.getZ());
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = p.offset(dx, dy, dz);
                        if (!seen.contains(n) && frame(level, n)) {
                            seen.add(n);
                            q.add(n);
                        }
                    }
                }
            }
        }
        return b;
    }

    /** Ships and cranes for the screen; also learns fleet ships it didn't know yet. */
    private void updateRows() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        List<String> rows = new ArrayList<>();
        if (!fleetId.isEmpty()) {
            for (ShipEntity s : server.getEntitiesOfClass(ShipEntity.class, new AABB(worldPosition).inflate(128),
                    s -> fleetId.equals(s.getFleetId()) && !members.contains(s.getUUID()))) {
                members.add(s.getUUID());
                memberNames.add(s.getDisplayName().getString());
            }
            for (int i = 0; i < members.size(); i++) {
                UUID id = members.get(i);
                String nm = i < memberNames.size() ? memberNames.get(i) : "?";
                int state;
                if (server.getEntity(id) instanceof ShipEntity s && s.isAlive()) {
                    if (!fleetId.equals(s.getFleetId())) {
                        continue; // left the fleet
                    }
                    nm = s.getDisplayName().getString();
                    state = standby.contains(id) ? SiteWork.ST_STANDBY : s.getTaskState();
                } else {
                    state = standby.contains(id) ? SiteWork.ST_STANDBY : SiteWork.ST_AWAY;
                }
                rows.add(id + "|" + nm.replace("|", "/") + "|" + state);
            }
        }
        List<String> cr = new ArrayList<>();
        for (int i = 0; i < cranes.size(); i++) {
            BlockPos p = cranes.get(i);
            if (!(server.getBlockEntity(p) instanceof CraneBlockEntity c)) {
                continue;
            }
            int used = 0, size = 0;
            Container chest = c.chest(server);
            if (chest != null) {
                size = chest.getContainerSize();
                for (int k = 0; k < size; k++) {
                    if (!chest.getItem(k).isEmpty()) {
                        used++;
                    }
                }
            }
            String tag = c.getTag().isEmpty() ? String.valueOf((char) ('A' + Math.min(i, 25))) : c.getTag();
            cr.add(p.getX() + "|" + p.getY() + "|" + p.getZ() + "|" + tag.replace("|", "/") + "|" + c.mode() + "|" + used + "|" + size);
        }
        if (!rows.equals(shipRows) || !cr.equals(craneRows)) {
            shipRows = rows;
            craneRows = cr;
            sync();
        }
    }

    /** Tag for a crane in this area (its Name Tag name, or A, B, C... by position). */
    public String craneTag(BlockPos p) {
        int i = cranes.indexOf(p);
        if (level != null && level.getBlockEntity(p) instanceof CraneBlockEntity c && !c.getTag().isEmpty()) {
            return c.getTag();
        }
        return i < 0 ? "?" : String.valueOf((char) ('A' + Math.min(i, 25)));
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            net.minecraft.world.Containers.dropContents(level, pos, items);
        }
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return name.isEmpty() ? Component.translatable("block.shincolle.ops_table") : Component.literal(name);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new com.deathbelow.shincolle.menu.OpsTableMenu(id, inv, this);
    }

    // ------------------------------------------------------------------ save / sync

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (owner != null) {
            out.putString("Owner", owner.toString());
        }
        out.putString("Name", name);
        out.putInt("Job", job);
        out.putString("FleetId", fleetId);
        out.putString("FleetName", fleetName);
        out.store("Members", Codec.STRING.listOf(), members.stream().map(UUID::toString).toList());
        out.store("MemberNames", Codec.STRING.listOf(), memberNames);
        out.store("Standby", Codec.STRING.listOf(), standby.stream().map(UUID::toString).toList());
        ContainerHelper.saveAllItems(out.child("Items"), items.getItems());
        out.putInt("QuarryLayer", quarryLayer);
        // for the screen
        out.putInt("AreaState", areaState);
        out.putInt("MinX", minX);
        out.putInt("MaxX", maxX);
        out.putInt("MinZ", minZ);
        out.putInt("MaxZ", maxZ);
        out.putInt("RingY", ringY);
        out.putInt("TopY", topY);
        out.store("ShipRows", Codec.STRING.listOf(), shipRows);
        out.store("CraneRows", Codec.STRING.listOf(), craneRows);
        if (blocked != null) {
            out.putInt("BlockedX", blocked.getX());
            out.putInt("BlockedY", blocked.getY());
            out.putInt("BlockedZ", blocked.getZ());
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        String o = in.getStringOr("Owner", "");
        owner = o.isEmpty() ? null : UUID.fromString(o);
        name = in.getStringOr("Name", "");
        job = in.getIntOr("Job", 0);
        fleetId = in.getStringOr("FleetId", "");
        fleetName = in.getStringOr("FleetName", "");
        members.clear();
        in.read("Members", Codec.STRING.listOf()).ifPresent(l -> l.forEach(s -> members.add(UUID.fromString(s))));
        memberNames.clear();
        in.read("MemberNames", Codec.STRING.listOf()).ifPresent(memberNames::addAll);
        standby.clear();
        in.read("Standby", Codec.STRING.listOf()).ifPresent(l -> l.forEach(s -> standby.add(UUID.fromString(s))));
        in.child("Items").ifPresent(c -> ContainerHelper.loadAllItems(c, items.getItems()));
        quarryLayer = in.getIntOr("QuarryLayer", 0);
        areaState = in.getIntOr("AreaState", AREA_NO_FRAMES);
        minX = in.getIntOr("MinX", 0);
        maxX = in.getIntOr("MaxX", 0);
        minZ = in.getIntOr("MinZ", 0);
        maxZ = in.getIntOr("MaxZ", 0);
        ringY = in.getIntOr("RingY", 0);
        topY = in.getIntOr("TopY", 0);
        shipRows = new ArrayList<>(in.read("ShipRows", Codec.STRING.listOf()).orElse(List.of()));
        craneRows = new ArrayList<>(in.read("CraneRows", Codec.STRING.listOf()).orElse(List.of()));
        blocked = in.getInt("BlockedY").isPresent()
                ? new BlockPos(in.getIntOr("BlockedX", 0), in.getIntOr("BlockedY", 0), in.getIntOr("BlockedZ", 0)) : null;
        rescan = true;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
