package com.deathbelow.shincolle.entity;

import com.deathbelow.shincolle.block.CraneBlockEntity;
import com.deathbelow.shincolle.block.OpsTableBlockEntity;
import com.deathbelow.shincolle.item.ShipyardToolItem;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Work areas: ships of the fleet assigned to an Operations Table do the area's job inside its Frame outline.
 * Each step she walks to her target, faces it, works (blocks crack), and puts what she gets into her cargo.
 * With a full cargo she walks to an Unload crane in the area; low on supplies, to a Resupply crane; out of
 * materials (cooking, crafting, breeding), to a Load crane. Then back to work.
 */
public final class SiteWork {
    public static final int JOB_NONE = 0, QUARRY = 1, LOGGING = 2, FARMING = 3, FISHING = 4, KITCHEN = 5, WORKSHOP = 6,
            RANCHING = 7, PORT = 8, JOBS = 9;
    public static final String[] JOB_KEYS = {"none", "quarry", "logging", "farming", "fishing", "kitchen", "workshop", "ranching", "port"};

    public static final int ST_IDLE = 0, ST_WORKING = 1, ST_NO_TOOL = 2, ST_CARGO_FULL = 3, ST_NOTHING = 4, ST_STANDBY = 5,
            ST_AWAY = 6, ST_NO_FUEL = 7, ST_BUSY = 8, ST_NO_RECIPE = 9, ST_NO_MATERIALS = 10, ST_TARGET_FULL = 11,
            ST_UNLOADING = 12, ST_RESUPPLY = 13, ST_LOADING = 14, ST_BLOCKED = 15, ST_TO_SITE = 16, ST_NO_JOB = 17, ST_NO_SITE = 18;
    public static final String[] STATE_KEYS = {"idle", "working", "no_tool", "cargo_full", "nothing", "standby", "away",
            "no_fuel", "busy", "no_recipe", "no_materials", "target_full", "unloading", "resupply", "loading", "blocked",
            "to_site", "no_job", "no_site"};

    /** Fine, waiting, or a problem you need to fix: for colours on the screens. */
    public static int stateKind(int st) {
        return switch (st) {
            case ST_WORKING, ST_UNLOADING, ST_RESUPPLY, ST_LOADING, ST_TO_SITE -> 1;
            case ST_IDLE, ST_STANDBY, ST_BUSY, ST_NOTHING, ST_NO_SITE -> 0;
            default -> 2;
        };
    }

    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    private static final int ANIMAL_CAP = 16;

    private SiteWork() { }

    /** Does the job need a tool in her first work slot? Which one? */
    public static boolean hasTool(int job, ItemStack s) {
        return switch (job) {
            case QUARRY -> s.is(ItemTags.PICKAXES);
            case LOGGING -> s.is(ItemTags.AXES);
            case FARMING -> s.is(ItemTags.HOES);
            case FISHING -> s.getItem() instanceof FishingRodItem;
            default -> true;
        };
    }

    // ------------------------------------------------------------------ the goal

    /** One step of work: go to pos (or entity), spend ticks there, then done. */
    private static final class Act {
        BlockPos pos;
        Entity entity;
        double reach = 3.2;
        int ticks;
        boolean crack;
        int state = ST_WORKING;
        boolean reserve = true;
        Runnable done;
        CraneBlockEntity crane;
        BlockPos cranePos;
    }

    public static class Goal extends net.minecraft.world.entity.ai.goal.Goal {
        private final ShipEntity ship;
        private Act act;
        private int progress, walking, waitServed;
        private final Set<BlockPos> skip = new HashSet<>();
        private long skipClear;
        private final Map<Integer, Long> lastCraneVisit = new HashMap<>();

        public Goal(ShipEntity ship) {
            this.ship = ship;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private ServerLevel level() {
            return (ServerLevel) ship.level();
        }

        private boolean ready() {
            return !ship.level().isClientSide() && ship.site() != null && ship.isTame() && ship.hasFuel() && ship.getTarget() == null
                    && ship.getViewer() == null && !ship.isOrderedToSit();
        }

        @Override
        public boolean canUse() {
            return ship.tickCount % 10 == 0 && ready();
        }

        @Override
        public boolean canContinueToUse() {
            return ready();
        }

        @Override
        public void start() {
            act = null;
        }

        @Override
        public void stop() {
            clearAct();
            ship.getNavigation().stop();
        }

        private void clearAct() {
            if (act != null && act.pos != null && act.crack) {
                level().destroyBlockProgress(ship.getId(), act.pos, -1);
            }
            OpsTableBlockEntity site = ship.site();
            if (act != null && act.pos != null && site != null) {
                site.release(act.pos);
            }
            act = null;
        }

        @Override
        public void tick() {
            OpsTableBlockEntity site = ship.site();
            if (site == null) {
                return;
            }
            if (level().getGameTime() - skipClear > 1200) {
                skip.clear();
                skipClear = level().getGameTime();
            }
            if (act == null) {
                if (ship.tickCount % 10 != 0) {
                    return;
                }
                act = plan(site);
                progress = 0;
                walking = 0;
                waitServed = 0;
                if (act == null) {
                    // nothing to do: stay inside the area
                    if (!site.insideXZ(ship.getX(), ship.getZ()) && ship.getNavigation().isDone()) {
                        BlockPos t = site.getBlockPos();
                        ship.getNavigation().moveTo(t.getX() + 0.5, t.getY(), t.getZ() + 0.5, 1.0);
                    }
                    return;
                }
            }
            ship.setTaskState(act.state);
            // go there
            Vec3 at = act.crane != null ? Vec3.atCenterOf(act.cranePos)
                    : act.entity != null ? act.entity.position() : Vec3.atCenterOf(act.pos);
            if (act.entity != null && !act.entity.isAlive()) {
                clearAct();
                return;
            }
            ship.getLookControl().setLookAt(at.x, at.y, at.z);
            boolean arrived = act.crane != null ? act.crane.serviceArea().contains(ship.position())
                    : ship.distanceToSqr(at) <= act.reach * act.reach;
            if (!arrived) {
                if (++walking > 400) {
                    if (act.pos != null) {
                        skip.add(act.pos);
                    }
                    clearAct();
                    return;
                }
                if (walking % 20 == 1) {
                    if (act.crane != null) {
                        ship.getNavigation().moveTo(at.x, act.cranePos.getY() - 3, at.z, 1.0);
                    } else if (act.entity != null) {
                        ship.getNavigation().moveTo(act.entity, 1.0);
                    } else {
                        ship.getNavigation().moveTo(at.x, act.pos.getY(), at.z, 1.0);
                    }
                }
                return;
            }
            ship.getNavigation().stop();
            progress++;
            if (act.crane != null) {
                // waiting at a crane: until it's done with her (at least 2 s, at most 30 s)
                if (act.crane.isServing(ship)) {
                    waitServed = progress;
                }
                if (progress > 40 && progress - waitServed > 40 || progress > 600) {
                    clearAct();
                }
                return;
            }
            if (act.crack && act.pos != null) {
                level().destroyBlockProgress(ship.getId(), act.pos, Math.min(9, progress * 10 / Math.max(1, act.ticks)));
                if (progress % 4 == 0) {
                    level().playSound(null, act.pos, level().getBlockState(act.pos).getSoundType().getHitSound(), SoundSource.NEUTRAL, 0.5F, 0.8F);
                }
            }
            if (progress >= act.ticks) {
                Act a = act;
                if (a.crack && a.pos != null) {
                    level().destroyBlockProgress(ship.getId(), a.pos, -1);
                }
                a.done.run();
                if (act == a) {
                    clearAct();
                }
            }
        }

        // ------------------------------------------------------------------ planning

        private Act plan(OpsTableBlockEntity site) {
            int job = site.getJob();
            if (!site.areaValid()) {
                ship.setTaskState(ST_NO_SITE);
                return null;
            }
            // Get into the area first.
            if (!site.insideXZ(ship.getX(), ship.getZ())) {
                Act a = new Act();
                a.pos = site.getBlockPos();
                a.reach = 2.5;
                a.state = ST_TO_SITE;
                a.reserve = false;
                a.ticks = 1;
                a.done = () -> { };
                return a;
            }
            // Spare tool: when the first one breaks, use the second.
            SimpleContainer w = ship.getWork();
            if (w.getItem(0).isEmpty() && !w.getItem(1).isEmpty()) {
                w.setItem(0, w.getItem(1));
                w.setItem(1, ItemStack.EMPTY);
            }
            // Full: unload. Low on supplies: resupply.
            if (cargoFull(ship.getCargo())) {
                Act c = craneVisit(site, CraneBlockEntity.UNLOAD, ST_UNLOADING, 0);
                if (c == null) {
                    ship.setTaskState(ST_CARGO_FULL);
                }
                return c;
            }
            if (lowOnSupplies()) {
                Act c = craneVisit(site, CraneBlockEntity.SUPPLY, ST_RESUPPLY, 1200);
                if (c != null) {
                    return c;
                }
            }
            if (job == JOB_NONE) {
                ship.setTaskState(ST_NO_JOB);
                return null;
            }
            if (!hasTool(job, w.getItem(0)) && job != RANCHING) {
                ship.setTaskState(ST_NO_TOOL);
                return null;
            }
            Act a = switch (job) {
                case QUARRY -> quarry(site);
                case LOGGING -> logging(site);
                case FARMING -> farming(site);
                case FISHING -> fishing(site);
                case KITCHEN -> kitchen(site);
                case WORKSHOP -> workshop(site);
                case RANCHING -> ranching(site);
                default -> {
                    ship.setTaskState(ST_IDLE);
                    yield null;
                }
            };
            if (a != null && a.pos != null && a.reserve && !site.reserve(a.pos, ship)) {
                skip.add(a.pos);
                return null;
            }
            return a;
        }

        private boolean lowOnSupplies() {
            int f = ship.getSupplyFlags();
            for (int slot = 0; slot < 3; slot++) {
                if (com.deathbelow.shincolle.ShipRecord.flag(f, slot) > 0) {
                    return true;
                }
            }
            return false;
        }

        /** A crane in the area with this mode (nearest); null when there is none or she was there recently. */
        private Act craneVisit(OpsTableBlockEntity site, int mode, int state, int cooldown) {
            Long last = lastCraneVisit.get(mode);
            if (cooldown > 0 && last != null && level().getGameTime() - last < cooldown) {
                return null;
            }
            CraneBlockEntity best = null;
            double bestD = Double.MAX_VALUE;
            for (BlockPos p : site.cranes()) {
                if (level().getBlockEntity(p) instanceof CraneBlockEntity c && c.mode() == mode && c.chest(level()) != null) {
                    double d = ship.distanceToSqr(Vec3.atCenterOf(p));
                    if (d < bestD) {
                        bestD = d;
                        best = c;
                    }
                }
            }
            if (best == null) {
                return null;
            }
            lastCraneVisit.put(mode, level().getGameTime());
            Act a = new Act();
            a.crane = best;
            a.cranePos = best.getBlockPos();
            a.pos = null;
            a.entity = null;
            a.state = state;
            a.ticks = Integer.MAX_VALUE;
            a.done = () -> { };
            return a;
        }

        // ------------------------------------------------------------------ quarry

        /**
         * The quarry: the inside of the outline, dug in layers 3 blocks tall from the ground down; a layer is finished
         * before the next one starts. A 1-wide staircase runs down along the inside of the walls (one step lower per
         * block, around the corners), and is never dug, so ships can always walk out.
         */
        private Act quarry(OpsTableBlockEntity site) {
            ServerLevel level = level();
            int x0 = site.minX() + 1, x1 = site.maxX() - 1, z0 = site.minZ() + 1, z1 = site.maxZ() - 1;
            int top = site.ringY() - 1;
            List<int[]> ringList = perimeter(x0, x1, z0, z1);
            Map<Long, Integer> ring = new HashMap<>();
            for (int i = 0; i < ringList.size(); i++) {
                ring.put(((long) ringList.get(i)[0] << 32) ^ (ringList.get(i)[1] & 0xFFFFFFFFL), i);
            }
            int n = ringList.size();
            ItemStack tool = ship.getWork().getItem(0);
            BlockPos under = ship.blockPosition().below();
            for (int tries = 0; tries < 3; tries++) {
                int yHi = top - site.quarryLayer * 3, yLo = yHi - 2;
                if (yHi <= level.getMinY() + 1) {
                    ship.setTaskState(ST_NOTHING);
                    return null;
                }
                BlockPos best = null, fluid = null;
                double bestD = Double.MAX_VALUE;
                boolean any = false;
                for (int y = yHi; y >= Math.max(yLo, level.getMinY() + 1); y--) {
                    for (int x = x0; x <= x1; x++) {
                        for (int z = z0; z <= z1; z++) {
                            BlockPos p = new BlockPos(x, y, z);
                            BlockState s = level.getBlockState(p);
                            if (s.isAir() || s.getCollisionShape(level, p).isEmpty() && s.getFluidState().isEmpty()) {
                                continue;
                            }
                            if (isStep(ring, n, x, y, z, top) || s.getDestroySpeed(level, p) < 0 || s.hasBlockEntity()) {
                                continue;
                            }
                            if (!s.getFluidState().isEmpty() || nextToFluid(level, p)) {
                                fluid = p;
                                continue;
                            }
                            any = true;
                            if (p.equals(under) || skip.contains(p) || site.reservedByOther(p, ship) || !exposed(level, p)) {
                                continue;
                            }
                            double d = ship.distanceToSqr(Vec3.atCenterOf(p)) + (y < yHi ? (yHi - y) * 4 : 0);
                            if (d < bestD) {
                                bestD = d;
                                best = p;
                            }
                        }
                    }
                }
                if (best != null) {
                    site.setBlocked(null);
                    return breakBlock(best, tool, false);
                }
                if (fluid != null && !any) {
                    site.setBlocked(fluid); // water or lava in the way: wait for the admiral
                    ship.setTaskState(ST_BLOCKED);
                    return null;
                }
                if (any) {
                    ship.setTaskState(ST_NOTHING); // the rest isn't reachable right now
                    return null;
                }
                site.quarryLayer++; // layer done: next one down
                site.setChanged();
            }
            return null;
        }

        /** Inside cells along the walls, in order around the area (the staircase path). */
        private static List<int[]> perimeter(int x0, int x1, int z0, int z1) {
            List<int[]> r = new ArrayList<>();
            for (int x = x0; x <= x1; x++) r.add(new int[] {x, z0});
            for (int z = z0 + 1; z <= z1; z++) r.add(new int[] {x1, z});
            for (int x = x1 - 1; x >= x0; x--) r.add(new int[] {x, z1});
            for (int z = z1 - 1; z > z0; z--) r.add(new int[] {x0, z});
            return r;
        }

        /** Step i of the staircase sits at ring[i % n], i blocks below the ground. */
        private static boolean isStep(Map<Long, Integer> ring, int n, int x, int y, int z, int top) {
            Integer i = ring.get(((long) x << 32) ^ (z & 0xFFFFFFFFL));
            if (i == null) {
                return false;
            }
            int depth = top - y - i;
            return depth >= 0 && depth % n == 0;
        }

        private static boolean nextToFluid(ServerLevel level, BlockPos p) {
            for (Direction d : Direction.values()) {
                if (!level.getFluidState(p.relative(d)).isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        private static boolean exposed(ServerLevel level, BlockPos p) {
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (level.getBlockState(q).getCollisionShape(level, q).isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        private Act breakBlock(BlockPos p, ItemStack tool, boolean wholeTree) {
            Act a = new Act();
            a.pos = p;
            a.crack = true;
            a.ticks = breakTicks(ship, level(), p, tool) * (wholeTree ? 2 : 1);
            a.done = () -> {
                ServerLevel level = level();
                List<BlockPos> blocks = wholeTree ? tree(level, p) : List.of(p);
                for (BlockPos b : blocks) {
                    BlockState s = level.getBlockState(b);
                    if (s.isAir()) {
                        continue;
                    }
                    List<ItemStack> drops = Block.getDrops(s, level, b, level.getBlockEntity(b), ship, tool);
                    if (!fits(ship.getCargo(), drops)) {
                        ship.setTaskState(ST_CARGO_FULL);
                        break;
                    }
                    level.destroyBlock(b, false, ship);
                    drops.forEach(d -> ship.getCargo().addItem(d));
                    tool.hurtAndBreak(1, level, ship, item -> { });
                    if (tool.isEmpty()) {
                        break;
                    }
                }
                if (wholeTree) {
                    replant(level, p);
                }
            };
            return a;
        }

        // ------------------------------------------------------------------ logging

        private Act logging(OpsTableBlockEntity site) {
            ServerLevel level = level();
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (int x = site.minX() + 1; x < site.maxX(); x++) {
                for (int z = site.minZ() + 1; z < site.maxZ(); z++) {
                    for (int y = site.ringY() - 2; y <= site.topY(); y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        if (level.getBlockState(p).is(BlockTags.LOGS) && !level.getBlockState(p.below()).is(BlockTags.LOGS)
                                && !skip.contains(p) && !site.reservedByOther(p, ship)) {
                            double d = ship.distanceToSqr(Vec3.atCenterOf(p));
                            if (d < bestD) {
                                bestD = d;
                                best = p;
                            }
                            break;
                        }
                    }
                }
            }
            if (best == null) {
                ship.setTaskState(ST_NOTHING);
                return null;
            }
            return breakBlock(best, ship.getWork().getItem(0), true);
        }

        /** The logs of one tree (connected, also diagonally), lowest first; at most 128. */
        private static List<BlockPos> tree(ServerLevel level, BlockPos base) {
            List<BlockPos> out = new ArrayList<>();
            Set<BlockPos> seen = new HashSet<>();
            java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
            q.add(base);
            seen.add(base);
            while (!q.isEmpty() && out.size() < 128) {
                BlockPos p = q.poll();
                out.add(p);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = 0; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            BlockPos n = p.offset(dx, dy, dz);
                            if (seen.add(n) && level.getBlockState(n).is(BlockTags.LOGS)) {
                                q.add(n);
                            }
                        }
                    }
                }
            }
            return out;
        }

        /** A sapling from her cargo where the tree stood. */
        private void replant(ServerLevel level, BlockPos p) {
            if (!level.getBlockState(p).isAir()) {
                return;
            }
            SimpleContainer cargo = ship.getCargo();
            for (int i = 0; i < cargo.getContainerSize(); i++) {
                ItemStack s = cargo.getItem(i);
                if (s.is(ItemTags.SAPLINGS) && s.getItem() instanceof BlockItem bi) {
                    BlockState st = bi.getBlock().defaultBlockState();
                    if (st.canSurvive(level, p)) {
                        level.setBlock(p, st, 3);
                        s.shrink(1);
                        cargo.setChanged();
                        return;
                    }
                }
            }
        }

        // ------------------------------------------------------------------ farming

        private static boolean ripe(BlockState s, ServerLevel level, BlockPos p) {
            if (s.getBlock() instanceof CropBlock crop) {
                return crop.isMaxAge(s);
            }
            if (s.getBlock() instanceof NetherWartBlock) {
                return s.getValue(NetherWartBlock.AGE) >= 3;
            }
            if (s.is(Blocks.MELON) || s.is(Blocks.PUMPKIN)) {
                return true;
            }
            // sugar cane, cactus, bamboo: everything above the bottom block (which keeps growing)
            return (s.is(Blocks.SUGAR_CANE) || s.is(Blocks.CACTUS) || s.is(Blocks.BAMBOO)) && level.getBlockState(p.below()).is(s.getBlock());
        }

        private Act farming(OpsTableBlockEntity site) {
            ServerLevel level = level();
            ItemStack seed = site.getItems().getItem(0);
            BlockPos best = null;
            boolean plant = false;
            double bestD = Double.MAX_VALUE;
            for (int x = site.minX() + 1; x < site.maxX(); x++) {
                for (int z = site.minZ() + 1; z < site.maxZ(); z++) {
                    for (int y = site.ringY() - 3; y <= site.ringY() + 4; y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        BlockState s = level.getBlockState(p);
                        boolean harvest = ripe(s, level, p);
                        boolean sow = !seed.isEmpty() && s.isAir() && level.getBlockState(p.below()).is(Blocks.FARMLAND)
                                && seed.getItem() instanceof BlockItem bi && bi.getBlock().defaultBlockState().canSurvive(level, p)
                                && ship.getCargo().countItem(seed.getItem()) > 0;
                        if ((harvest || sow) && !skip.contains(p) && !site.reservedByOther(p, ship)) {
                            double d = ship.distanceToSqr(Vec3.atCenterOf(p));
                            if (d < bestD) {
                                bestD = d;
                                best = p;
                                plant = !harvest;
                            }
                        }
                    }
                }
            }
            if (best == null) {
                ship.setTaskState(ST_NOTHING);
                return null;
            }
            BlockPos p = best;
            Act a = new Act();
            a.pos = p;
            a.ticks = 8;
            if (plant) {
                a.done = () -> {
                    if (seed.getItem() instanceof BlockItem bi && level.getBlockState(p).isAir() && take(ship.getCargo(), seed.getItem(), 1)) {
                        level.setBlock(p, bi.getBlock().defaultBlockState(), 3);
                    }
                };
                return a;
            }
            ItemStack tool = ship.getWork().getItem(0);
            a.done = () -> {
                BlockState s = level.getBlockState(p);
                if (!ripe(s, level, p)) {
                    return;
                }
                List<ItemStack> drops = new ArrayList<>(Block.getDrops(s, level, p, null, ship, tool));
                boolean replant = s.getBlock() instanceof CropBlock || s.getBlock() instanceof NetherWartBlock;
                Item seedItem = s.getBlock().asItem();
                boolean haveSeed = false;
                if (replant) {
                    for (ItemStack d : drops) {
                        if (d.is(seedItem) && !d.isEmpty()) {
                            d.shrink(1);
                            haveSeed = true;
                            break;
                        }
                    }
                    if (!haveSeed) {
                        haveSeed = take(ship.getCargo(), seedItem, 1);
                    }
                }
                if (!fits(ship.getCargo(), drops)) {
                    ship.setTaskState(ST_CARGO_FULL);
                    return;
                }
                level.destroyBlock(p, false, ship);
                drops.forEach(d -> { if (!d.isEmpty()) ship.getCargo().addItem(d); });
                if (replant && haveSeed) {
                    level.setBlock(p, s.getBlock().defaultBlockState(), 3);
                }
                tool.hurtAndBreak(1, level, ship, item -> { });
            };
            return a;
        }

        // ------------------------------------------------------------------ fishing

        private Act fishing(OpsTableBlockEntity site) {
            ServerLevel level = level();
            List<BlockPos> water = new ArrayList<>();
            for (int x = site.minX() + 1; x < site.maxX(); x++) {
                for (int z = site.minZ() + 1; z < site.maxZ(); z++) {
                    for (int y = site.ringY() - 3; y <= site.ringY() + 2; y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        if (level.getFluidState(p).is(Fluids.WATER) && level.getFluidState(p).isSource() && level.getBlockState(p.above()).isAir()) {
                            water.add(p);
                        }
                    }
                }
            }
            if (water.isEmpty()) {
                ship.setTaskState(ST_NOTHING);
                return null;
            }
            water.sort(java.util.Comparator.comparingDouble(p -> ship.distanceToSqr(Vec3.atCenterOf(p))));
            BlockPos w = water.get(Math.min(water.size() - 1, ship.getRandom().nextInt(Math.min(4, water.size()))));
            Act a = new Act();
            a.pos = w;
            a.reach = 4.5;
            a.ticks = Math.max(100, 400 - ship.getShipLevel() * 2) + ship.getRandom().nextInt(200);
            ItemStack rod = ship.getWork().getItem(0);
            a.done = () -> {
                LootParams params = new LootParams.Builder(level)
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(w))
                        .withParameter(LootContextParams.TOOL, rod)
                        .withParameter(LootContextParams.THIS_ENTITY, ship)
                        .create(LootContextParamSets.FISHING);
                List<ItemStack> got = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params);
                if (!fits(ship.getCargo(), got)) {
                    ship.setTaskState(ST_CARGO_FULL);
                    return;
                }
                got.forEach(i -> ship.getCargo().addItem(i));
                level.sendParticles(ParticleTypes.SPLASH, w.getX() + 0.5, w.getY() + 1.0, w.getZ() + 0.5, 12, 0.3, 0.1, 0.3, 0.1);
                level.playSound(null, w, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.5F, 1.0F);
                rod.hurtAndBreak(1, level, ship, item -> { });
            };
            return a;
        }

        // ------------------------------------------------------------------ kitchen

        private Act kitchen(OpsTableBlockEntity site) {
            ServerLevel level = level();
            ItemStack input = site.getItems().getItem(0), fuel = site.getItems().getItem(1);
            if (input.isEmpty()) {
                ship.setTaskState(ST_NO_RECIPE);
                return null;
            }
            if (site.furnaces().isEmpty()) {
                ship.setTaskState(ST_NOTHING);
                return null;
            }
            boolean haveInput = ship.getCargo().countItem(input.getItem()) > 0;
            boolean haveFuel = fuel.isEmpty() || ship.getCargo().countItem(fuel.getItem()) > 0;
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (BlockPos p : site.furnaces()) {
                if (!(level.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity f) || skip.contains(p) || site.reservedByOther(p, ship)) {
                    continue;
                }
                boolean needs = !f.getItem(2).isEmpty()
                        || haveInput && (f.getItem(0).isEmpty() || ItemStack.isSameItemSameComponents(f.getItem(0), input) && f.getItem(0).getCount() < 16)
                        || haveFuel && !fuel.isEmpty() && (f.getItem(1).isEmpty() || ItemStack.isSameItemSameComponents(f.getItem(1), fuel) && f.getItem(1).getCount() < 4);
                double d = ship.distanceToSqr(Vec3.atCenterOf(p));
                if (needs && d < bestD) {
                    bestD = d;
                    best = p;
                }
            }
            if (best == null) {
                if (!haveInput || !haveFuel) {
                    Act c = craneVisit(site, CraneBlockEntity.LOAD, ST_LOADING, 400);
                    if (c != null) {
                        return c;
                    }
                    ship.setTaskState(ST_NO_MATERIALS);
                } else {
                    ship.setTaskState(ST_NOTHING);
                }
                return null;
            }
            BlockPos p = best;
            Act a = new Act();
            a.pos = p;
            a.ticks = 10;
            a.done = () -> {
                if (!(level.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity f)) {
                    return;
                }
                ItemStack out = f.getItem(2);
                if (!out.isEmpty() && ship.getCargo().canAddItem(out)) {
                    ship.getCargo().addItem(out.copy());
                    f.setItem(2, ItemStack.EMPTY);
                }
                feed(ship.getCargo(), f, 0, input, 16);
                if (!fuel.isEmpty()) {
                    feed(ship.getCargo(), f, 1, fuel, 4);
                }
                f.setChanged();
            };
            return a;
        }

        private static boolean feed(SimpleContainer cargo, Container furnace, int slot, ItemStack like, int max) {
            ItemStack in = furnace.getItem(slot);
            if (!in.isEmpty() && !ItemStack.isSameItemSameComponents(in, like)) {
                return false;
            }
            int room = Math.min(max, like.getMaxStackSize()) - in.getCount();
            boolean did = false;
            for (int i = 0; i < cargo.getContainerSize() && room > 0; i++) {
                ItemStack s = cargo.getItem(i);
                if (!ItemStack.isSameItemSameComponents(s, like) || !furnace.canPlaceItem(slot, s)) {
                    continue;
                }
                int n = Math.min(room, s.getCount());
                in = furnace.getItem(slot);
                if (in.isEmpty()) {
                    furnace.setItem(slot, s.copyWithCount(n));
                } else {
                    in.grow(n);
                }
                s.shrink(n);
                room -= n;
                did = true;
            }
            cargo.setChanged();
            return did;
        }

        // ------------------------------------------------------------------ workshop

        private Act workshop(OpsTableBlockEntity site) {
            ServerLevel level = level();
            List<ItemStack> grid = ShipyardToolItem.RecipePaper.craftGrid(site.getItems().getItem(0));
            if (grid == null) {
                ship.setTaskState(ST_NO_RECIPE);
                return null;
            }
            CraftingInput input = CraftingInput.of(3, 3, grid);
            var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
            if (recipe.isEmpty()) {
                ship.setTaskState(ST_NO_RECIPE);
                return null;
            }
            Map<Item, Integer> need = new HashMap<>();
            for (ItemStack g : grid) {
                if (!g.isEmpty()) {
                    need.merge(g.getItem(), 1, Integer::sum);
                }
            }
            for (var e : need.entrySet()) {
                if (ship.getCargo().countItem(e.getKey()) < e.getValue()) {
                    Act c = craneVisit(site, CraneBlockEntity.LOAD, ST_LOADING, 400);
                    if (c != null) {
                        return c;
                    }
                    ship.setTaskState(ST_NO_MATERIALS);
                    return null;
                }
            }
            ItemStack result = recipe.get().value().assemble(input);
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (BlockPos p : site.chests()) {
                if (level.getBlockEntity(p) instanceof Container c && fitsIn(c, result) && !skip.contains(p)) {
                    double d = ship.distanceToSqr(Vec3.atCenterOf(p));
                    if (d < bestD) {
                        bestD = d;
                        best = p;
                    }
                }
            }
            if (best == null) {
                ship.setTaskState(site.chests().isEmpty() ? ST_NOTHING : ST_TARGET_FULL);
                return null;
            }
            BlockPos p = best;
            Act a = new Act();
            a.pos = p;
            a.ticks = 20;
            a.done = () -> {
                if (!(level.getBlockEntity(p) instanceof Container chest)) {
                    return;
                }
                for (var e : need.entrySet()) {
                    if (ship.getCargo().countItem(e.getKey()) < e.getValue()) {
                        return;
                    }
                }
                ItemStack made = recipe.get().value().assemble(input);
                if (!fitsIn(chest, made)) {
                    return;
                }
                for (var e : need.entrySet()) {
                    take(ship.getCargo(), e.getKey(), e.getValue());
                }
                for (ItemStack rest : recipe.get().value().getRemainingItems(input)) {
                    if (!rest.isEmpty() && ship.getCargo().canAddItem(rest)) {
                        ship.getCargo().addItem(rest);
                    }
                }
                insert(chest, made);
                chest.setChanged();
                level.playSound(null, p, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.NEUTRAL, 0.4F, 1.3F);
            };
            a.reach = 3.0;
            return a;
        }

        // ------------------------------------------------------------------ ranching

        private Act ranching(OpsTableBlockEntity site) {
            ServerLevel level = level();
            ItemStack shears = ship.getWork().getItem(0);
            AABB box = site.surfaceBox();
            if (shears.getItem() instanceof net.minecraft.world.item.ShearsItem) {
                Entity best = null;
                double bestD = Double.MAX_VALUE;
                for (Animal an : level.getEntitiesOfClass(Animal.class, box, an -> an instanceof Shearable sh && sh.readyForShearing())) {
                    double d = ship.distanceToSqr(an);
                    if (d < bestD) {
                        bestD = d;
                        best = an;
                    }
                }
                if (best != null) {
                    Entity target = best;
                    Act a = new Act();
                    a.entity = target;
                    a.reach = 2.5;
                    a.ticks = 10;
                    a.done = () -> {
                        if (target instanceof Shearable sh && sh.readyForShearing()) {
                            sh.shear(level, SoundSource.NEUTRAL, shears);
                            shears.hurtAndBreak(1, level, ship, item -> { });
                            for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, target.getBoundingBox().inflate(2.5))) {
                                ItemStack rest = ship.getCargo().addItem(ie.getItem().copy());
                                if (rest.isEmpty()) {
                                    ie.discard();
                                } else {
                                    ie.setItem(rest);
                                }
                            }
                        }
                    };
                    return a;
                }
            }
            ItemStack food = site.getItems().getItem(0);
            if (food.isEmpty()) {
                ship.setTaskState(shears.isEmpty() ? ST_NO_TOOL : ST_NOTHING);
                return null;
            }
            if (ship.getCargo().countItem(food.getItem()) == 0) {
                Act c = craneVisit(site, CraneBlockEntity.LOAD, ST_LOADING, 400);
                if (c != null) {
                    return c;
                }
                ship.setTaskState(ST_NO_MATERIALS);
                return null;
            }
            List<Animal> all = level.getEntitiesOfClass(Animal.class, box, an -> an.isFood(food));
            Map<net.minecraft.world.entity.EntityType<?>, List<Animal>> byType = new HashMap<>();
            for (Animal an : all) {
                byType.computeIfAbsent(an.getType(), k -> new ArrayList<>()).add(an);
            }
            Animal best = null;
            double bestD = Double.MAX_VALUE;
            for (List<Animal> group : byType.values()) {
                if (group.size() >= ANIMAL_CAP) {
                    continue; // enough of these
                }
                List<Animal> ready = group.stream().filter(an -> an.getAge() == 0 && an.canFallInLove() && !an.isInLove()).toList();
                boolean partnerWaiting = group.stream().anyMatch(Animal::isInLove);
                if (ready.size() < 2 && !(partnerWaiting && ready.size() >= 1)) {
                    continue;
                }
                for (Animal an : ready) {
                    double d = ship.distanceToSqr(an);
                    if (d < bestD) {
                        bestD = d;
                        best = an;
                    }
                }
            }
            if (best == null) {
                ship.setTaskState(ST_NOTHING);
                return null;
            }
            Animal target = best;
            Act a = new Act();
            a.entity = target;
            a.reach = 2.5;
            a.ticks = 10;
            a.done = () -> {
                if (target.isAlive() && target.canFallInLove() && take(ship.getCargo(), food.getItem(), 1)) {
                    target.setInLove(null);
                }
            };
            return a;
        }
    }


    // ------------------------------------------------------------------ helpers

    /**
     * Like a player: block hardness against the tool's speed (tier) plus Efficiency, at 30 ticks per hardness/speed.
     * Her level helps on top: half a player's speed at Lv 1, a player's at Lv 100, 1.5x at Lv 200.
     */
    static int breakTicks(ShipEntity ship, ServerLevel level, BlockPos pos, ItemStack tool) {
        BlockState s = level.getBlockState(pos);
        float hardness = s.getDestroySpeed(level, pos);
        if (hardness <= 0) {
            return 2;
        }
        float speed = tool.getDestroySpeed(s);
        if (speed > 1.0F) {
            int eff = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                    level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                            .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY), tool);
            if (eff > 0) {
                speed += eff * eff + 1;
            }
        }
        speed *= 0.5F + ship.getShipLevel() / 200.0F;
        float perTick = speed / hardness / (tool.isCorrectToolForDrops(s) ? 30.0F : 100.0F);
        return Math.max(2, (int) Math.ceil(1.0F / perTick));
    }

    /** No empty slot left in her cargo. */
    static boolean cargoFull(SimpleContainer cargo) {
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            if (cargo.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    static boolean fits(SimpleContainer cargo, List<ItemStack> items) {
        SimpleContainer test = new SimpleContainer(cargo.getContainerSize());
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            test.setItem(i, cargo.getItem(i).copy());
        }
        for (ItemStack s : items) {
            if (!s.isEmpty() && !test.addItem(s.copy()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    static boolean take(SimpleContainer cargo, Item item, int count) {
        if (cargo.countItem(item) < count) {
            return false;
        }
        for (int i = 0; i < cargo.getContainerSize() && count > 0; i++) {
            ItemStack s = cargo.getItem(i);
            if (s.is(item)) {
                int n = Math.min(count, s.getCount());
                s.shrink(n);
                count -= n;
            }
        }
        cargo.setChanged();
        return true;
    }

    static boolean fitsIn(Container c, ItemStack stack) {
        int left = stack.getCount();
        for (int i = 0; i < c.getContainerSize() && left > 0; i++) {
            ItemStack t = c.getItem(i);
            if (t.isEmpty() && c.canPlaceItem(i, stack)) {
                left -= Math.min(c.getMaxStackSize(), stack.getMaxStackSize());
            } else if (ItemStack.isSameItemSameComponents(t, stack)) {
                left -= Math.min(c.getMaxStackSize(), t.getMaxStackSize()) - t.getCount();
            }
        }
        return left <= 0;
    }

    static void insert(Container c, ItemStack stack) {
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = 0; i < c.getContainerSize() && !stack.isEmpty(); i++) {
                ItemStack t = c.getItem(i);
                if (pass == 0 && ItemStack.isSameItemSameComponents(t, stack)) {
                    int n = Math.min(stack.getCount(), Math.min(c.getMaxStackSize(), t.getMaxStackSize()) - t.getCount());
                    if (n > 0) {
                        t.grow(n);
                        stack.shrink(n);
                    }
                } else if (pass == 1 && t.isEmpty() && c.canPlaceItem(i, stack)) {
                    c.setItem(i, stack.split(Math.min(c.getMaxStackSize(), stack.getMaxStackSize())));
                }
            }
        }
    }
}
