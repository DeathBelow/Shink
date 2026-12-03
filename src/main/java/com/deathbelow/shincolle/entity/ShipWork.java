package com.deathbelow.shincolle.entity;

import com.deathbelow.shincolle.block.WaypointBlockEntity;
import com.deathbelow.shincolle.item.ShipyardToolItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Work tasks (Work tab). She works while she stays put: sitting, or guarding a spot she has reached,
 * with no fight going on and some grudge left. Tool and fuel come from her two work slots, materials from her cargo.
 * <ul>
 *   <li>Mining: pickaxe; natural stone, deepslate, ores and gravel within 4 blocks, drops into her cargo.</li>
 *   <li>Fishing: fishing rod; water nearby, vanilla fishing loot into her cargo.</li>
 *   <li>Cooking: the item to cook and the fuel to use; at a Waypoint linked to a furnace, she keeps it fed from her
 *       cargo and takes the results.</li>
 *   <li>Crafting: a Recipe Paper with a crafting recipe; at a Waypoint linked to a chest, she crafts from her cargo into it.</li>
 * </ul>
 */
public final class ShipWork {
    public static final int TASK_NONE = 0, TASK_MINING = 1, TASK_FISHING = 2, TASK_COOKING = 3, TASK_CRAFTING = 4, TASKS = 5;
    public static final String[] TASK_KEYS = {"none", "mining", "fishing", "cooking", "crafting"};
    /** Work-tab status lines (gui.shincolle.work.state.*). */
    public static final int STATE_IDLE = 0, STATE_WORKING = 1, STATE_NO_TOOL = 2, STATE_CARGO_FULL = 3, STATE_NOTHING = 4,
            STATE_NO_STATION = 5, STATE_NO_LINK = 6, STATE_NO_FUEL = 7, STATE_BUSY = 8, STATE_NO_RECIPE = 9, STATE_NO_MATERIALS = 10,
            STATE_TARGET_FULL = 11, STATE_NO_WAYPOINT = 12;
    public static final String[] STATE_KEYS = {"idle", "working", "no_tool", "cargo_full", "nothing", "no_station", "no_link",
            "no_fuel", "busy", "no_recipe", "no_materials", "target_full", "no_waypoint"};

    private static final TagKey<net.minecraft.world.level.block.Block> ORES =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    private static final TagKey<net.minecraft.world.level.block.Block> GRAVELS =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "gravels"));
    private static final int MINE_RADIUS = 4;

    private ShipWork() { }

    static void tick(ShipEntity ship, ServerLevel level) {
        int task = ship.getTask();
        if (task == TASK_NONE || !ship.isTame() || ship.isWild()) {
            return;
        }
        if (--ship.workTimer > 0) {
            return;
        }
        ship.workTimer = interval(ship);
        int state;
        if (ship.getFuel() <= 0) {
            state = STATE_NO_FUEL;
        } else if (ship.getTarget() != null) {
            state = STATE_BUSY;
        } else if (task == TASK_MINING && !atWaypoint(ship, level)) {
            state = STATE_NO_WAYPOINT;
        } else if (task != TASK_MINING && !stationed(ship)) {
            state = STATE_NO_STATION;
        } else {
            state = switch (task) {
                case TASK_MINING -> ship.getTaskState() == STATE_IDLE ? STATE_NOTHING : ship.getTaskState(); // MineGoal reports
                case TASK_FISHING -> fish(ship, level);
                case TASK_COOKING -> cook(ship, level);
                default -> craft(ship, level);
            };
        }
        ship.setTaskState(state);
    }

    /** Ticks per work step: 3 seconds at Lv 1, half a second at Lv 150. Fishing waits for a bite instead. */
    private static int interval(ShipEntity ship) {
        int lv = ship.getShipLevel();
        if (ship.getTask() == TASK_FISHING) {
            return Math.max(100, 400 - lv * 2) + ship.getRandom().nextInt(200);
        }
        return Math.max(10, 60 - lv / 3);
    }

    static boolean atWaypoint(ShipEntity ship, ServerLevel level) {
        return ship.getGuardPos() != null && !ship.isOrderedToSit() && level.getBlockEntity(ship.getGuardPos()) instanceof WaypointBlockEntity;
    }

    /** Sitting, or guarding a spot she has reached. */
    private static boolean stationed(ShipEntity ship) {
        if (ship.isOrderedToSit()) {
            return true;
        }
        Vec3 at = ship.getGuardPos() == null ? null : ship.stationPoint();
        return at != null && ship.distanceToSqr(at.x, ship.getY(), at.z) < 4.0 * 4.0;
    }

    // ------------------------------------------------------------------ mining (see MineGoal)

    public static final int MAX_AREA = 32;
    private static final int TUNNEL_LENGTH = 32;

    /** Natural blocks worth taking from tunnel walls. */
    private static boolean ore(BlockState s) {
        return s.is(ORES);
    }

    /** Can she dig this out? Not air or fluid, no block entity, not unbreakable, and no fluid next to it (no flooding). */
    static boolean diggable(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || !s.getFluidState().isEmpty() || s.hasBlockEntity() || s.getDestroySpeed(level, p) < 0
                || s.getBlock() instanceof com.deathbelow.shincolle.block.WaypointBlock) {
            return false;
        }
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            if (!level.getFluidState(p.relative(d)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Her next block. With a mining area linked to her waypoint: the box, top layer first, nearest first.
     * Otherwise a 1 x 2 tunnel straight ahead from the waypoint (the way you faced when placing it), plus any ore in its walls.
     */
    static BlockPos nextMineTarget(ShipEntity ship, ServerLevel level, java.util.Set<BlockPos> skip) {
        BlockPos g = ship.getGuardPos();
        if (g == null || !(level.getBlockEntity(g) instanceof WaypointBlockEntity wp)) {
            return null;
        }
        BlockPos under = ship.blockPosition().below();
        if (wp.getMineCorner() != null) {
            BlockPos c = wp.getMineCorner();
            int x0 = Math.min(g.getX(), c.getX()), x1 = Math.max(g.getX(), c.getX());
            int y0 = Math.min(g.getY(), c.getY()), y1 = Math.max(g.getY(), c.getY());
            int z0 = Math.min(g.getZ(), c.getZ()), z1 = Math.max(g.getZ(), c.getZ());
            for (int y = y1; y >= y0; y--) {
                BlockPos best = null;
                double bestD = Double.MAX_VALUE;
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        BlockPos p = new BlockPos(x, y, z);
                        if (p.equals(under) || skip.contains(p) || !diggable(level, p)) {
                            continue;
                        }
                        double d = ship.distanceToSqr(Vec3.atCenterOf(p));
                        if (d < bestD) {
                            bestD = d;
                            best = p;
                        }
                    }
                }
                if (best != null) {
                    return best;
                }
            }
            return null;
        }
        net.minecraft.core.Direction dir = level.getBlockState(g).getValue(com.deathbelow.shincolle.block.WaypointBlock.FACING).getCounterClockWise();
        for (int i = 1; i <= TUNNEL_LENGTH; i++) {
            BlockPos floor = g.relative(dir, i);
            // ore in the walls, floor or ceiling of what's already dug
            for (int h = -1; h <= 2; h++) {
                for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[] {dir.getClockWise(), dir.getCounterClockWise(), null}) {
                    BlockPos p = side == null ? floor.above(h) : floor.above(h).relative(side);
                    if ((side == null && h >= 0 && h <= 1) || (side != null && (h < 0 || h > 1))) {
                        continue; // tunnel cells themselves come below; corners skipped
                    }
                    if (!skip.contains(p) && i > 1 && ore(level.getBlockState(p)) && diggable(level, p)
                            && level.getBlockState(floor).isAir()) {
                        return p;
                    }
                }
            }
            for (int h = 0; h <= 1; h++) {
                BlockPos p = floor.above(h);
                BlockState s = level.getBlockState(p);
                if (s.isAir() || s.getCollisionShape(level, p).isEmpty()) {
                    continue;
                }
                if (skip.contains(p) || !diggable(level, p)) {
                    return null; // blocked (fluid, a machine, bedrock): the tunnel ends here
                }
                return p;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ fishing

    private static int fish(ShipEntity ship, ServerLevel level) {
        ItemStack rod = ship.getWork().getItem(0);
        if (!(rod.getItem() instanceof FishingRodItem)) {
            return STATE_NO_TOOL;
        }
        BlockPos water = findWater(ship, level);
        if (water == null) {
            return STATE_NOTHING;
        }
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(water))
                .withParameter(LootContextParams.TOOL, rod)
                .withParameter(LootContextParams.THIS_ENTITY, ship)
                .create(LootContextParamSets.FISHING);
        List<ItemStack> catchList = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params);
        if (!fits(ship.getCargo(), catchList)) {
            return STATE_CARGO_FULL;
        }
        catchList.forEach(i -> ship.getCargo().addItem(i));
        level.sendParticles(ParticleTypes.SPLASH, water.getX() + 0.5, water.getY() + 1.0, water.getZ() + 0.5, 12, 0.3, 0.1, 0.3, 0.1);
        level.playSound(null, water, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.5F, 1.0F);
        rod.hurtAndBreak(1, level, ship, item -> { });
        return STATE_WORKING;
    }

    private static BlockPos findWater(ShipEntity ship, ServerLevel level) {
        BlockPos feet = ship.blockPosition();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-4, -2, -4), feet.offset(4, 0, 4))) {
            if (level.getFluidState(p).is(Fluids.WATER) && level.getFluidState(p).isSource() && level.getBlockState(p.above()).isAir()) {
                found.add(p.immutable());
            }
        }
        return found.isEmpty() ? null : found.get(ship.getRandom().nextInt(found.size()));
    }

    // ------------------------------------------------------------------ cooking and crafting (at a linked waypoint)

    /** The furnace or chest linked to the Waypoint she guards, if it's within reach. */
    private static Container workContainer(ShipEntity ship, ServerLevel level) {
        BlockPos g = ship.getGuardPos();
        if (g == null || !(level.getBlockEntity(g) instanceof WaypointBlockEntity wp) || wp.getWork() == null) {
            return null;
        }
        BlockPos w = wp.getWork();
        if (ship.distanceToSqr(Vec3.atCenterOf(w)) > 10.0 * 10.0) {
            return null;
        }
        return level.getBlockEntity(w) instanceof Container c ? c : null;
    }

    private static int cook(ShipEntity ship, ServerLevel level) {
        ItemStack input = ship.getWork().getItem(0), fuel = ship.getWork().getItem(1);
        if (input.isEmpty()) {
            return STATE_NO_TOOL;
        }
        Container c = workContainer(ship, level);
        if (!(c instanceof AbstractFurnaceBlockEntity furnace)) {
            return STATE_NO_LINK;
        }
        boolean did = false;
        // Results into her cargo.
        ItemStack out = furnace.getItem(2);
        if (!out.isEmpty() && ship.getCargo().canAddItem(out)) {
            ship.getCargo().addItem(out.copy());
            furnace.setItem(2, ItemStack.EMPTY);
            did = true;
        }
        did |= feed(ship.getCargo(), furnace, 0, input, 8);
        if (!fuel.isEmpty()) {
            did |= feed(ship.getCargo(), furnace, 1, fuel, 4);
        }
        if (did) {
            furnace.setChanged();
            return STATE_WORKING;
        }
        return furnace.getItem(0).isEmpty() && ship.getCargo().countItem(input.getItem()) == 0 ? STATE_NO_MATERIALS : STATE_WORKING;
    }

    /** Tops up furnace slot {@code slot} with up to {@code max} of {@code like} from the cargo. */
    private static boolean feed(SimpleContainer cargo, Container furnace, int slot, ItemStack like, int max) {
        ItemStack in = furnace.getItem(slot);
        if (!in.isEmpty() && !ItemStack.isSameItemSameComponents(in, like)) {
            return false;
        }
        int room = Math.min(max, like.getMaxStackSize() - in.getCount());
        if (room <= 0) {
            return false;
        }
        for (int i = 0; i < cargo.getContainerSize() && room > 0; i++) {
            ItemStack s = cargo.getItem(i);
            if (!ItemStack.isSameItemSameComponents(s, like) || !furnace.canPlaceItem(slot, s)) {
                continue;
            }
            int n = Math.min(room, s.getCount());
            if (in.isEmpty()) {
                in = s.copyWithCount(n);
            } else {
                in.grow(n);
            }
            furnace.setItem(slot, in);
            s.shrink(n);
            room -= n;
            cargo.setChanged();
            return true;
        }
        return false;
    }

    private static int craft(ShipEntity ship, ServerLevel level) {
        ItemStack paper = ship.getWork().getItem(0);
        List<ItemStack> grid = ShipyardToolItem.RecipePaper.craftGrid(paper);
        if (grid == null) {
            return STATE_NO_RECIPE;
        }
        Container chest = workContainer(ship, level);
        if (chest == null) {
            return STATE_NO_LINK;
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (recipe.isEmpty()) {
            return STATE_NO_RECIPE;
        }
        // Enough of every ingredient in her cargo?
        SimpleContainer cargo = ship.getCargo();
        java.util.Map<net.minecraft.world.item.Item, Integer> need = new java.util.HashMap<>();
        for (ItemStack g : grid) {
            if (!g.isEmpty()) {
                need.merge(g.getItem(), 1, Integer::sum);
            }
        }
        for (var e : need.entrySet()) {
            if (cargo.countItem(e.getKey()) < e.getValue()) {
                return STATE_NO_MATERIALS;
            }
        }
        ItemStack result = recipe.get().value().assemble(input);
        if (result.isEmpty()) {
            return STATE_NO_RECIPE;
        }
        if (!fitsIn(chest, result)) {
            return STATE_TARGET_FULL;
        }
        for (var e : need.entrySet()) {
            take(cargo, e.getKey(), e.getValue());
        }
        // Leftovers like empty buckets stay with her.
        for (ItemStack rest : recipe.get().value().getRemainingItems(input)) {
            if (!rest.isEmpty() && cargo.canAddItem(rest)) {
                cargo.addItem(rest);
            }
        }
        insert(chest, result);
        chest.setChanged();
        level.playSound(null, ship.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.NEUTRAL, 0.4F, 1.3F);
        return STATE_WORKING;
    }

    // ------------------------------------------------------------------ helpers

    private static boolean fits(SimpleContainer cargo, List<ItemStack> items) {
        SimpleContainer test = new SimpleContainer(cargo.getContainerSize());
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            test.setItem(i, cargo.getItem(i).copy());
        }
        for (ItemStack s : items) {
            if (!test.addItem(s.copy()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static void take(SimpleContainer cargo, net.minecraft.world.item.Item item, int count) {
        for (int i = 0; i < cargo.getContainerSize() && count > 0; i++) {
            ItemStack s = cargo.getItem(i);
            if (s.is(item)) {
                int n = Math.min(count, s.getCount());
                s.shrink(n);
                count -= n;
            }
        }
        cargo.setChanged();
    }

    private static boolean fitsIn(Container c, ItemStack stack) {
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

    private static void insert(Container c, ItemStack stack) {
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

    /**
     * Mining: she walks up to her next block (see nextMineTarget), looks at it, and the block cracks over the work time
     * before it breaks. Drops go into her cargo, the pickaxe wears down.
     */
    public static class MineGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final ShipEntity ship;
        private BlockPos target;
        private int progress, needed, walking;
        private final java.util.Set<BlockPos> skip = new java.util.HashSet<>();
        private int skipClear;

        public MineGoal(ShipEntity ship) {
            this.ship = ship;
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private ServerLevel level() {
            return (ServerLevel) ship.level();
        }

        private boolean ready() {
            return ship.getTask() == TASK_MINING && ship.isTame() && ship.getFuel() > 0 && ship.getTarget() == null
                    && !ship.level().isClientSide() && atWaypoint(ship, level());
        }

        @Override
        public boolean canUse() {
            if (!ready() || ship.tickCount % 20 != 0) {
                return false;
            }
            if (++skipClear > 30) { // retry blocks she couldn't reach, now and then
                skip.clear();
                skipClear = 0;
            }
            if (!ship.getWork().getItem(0).is(ItemTags.PICKAXES)) {
                ship.setTaskState(STATE_NO_TOOL);
                return false;
            }
            target = nextMineTarget(ship, level(), skip);
            if (target == null) {
                ship.setTaskState(STATE_NOTHING);
                return false;
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && ready();
        }

        @Override
        public void start() {
            begin();
        }

        private void begin() {
            progress = 0;
            walking = 0;
            needed = breakTicks(ship, level(), target, ship.getWork().getItem(0));
            ship.setTaskState(STATE_WORKING);
        }

        /**
         * Like a player: block hardness against the pickaxe's speed (tier) plus Efficiency, at 30 ticks per
         * hardness/speed. Her level helps on top: half a player's speed at Lv 1, a player's at Lv 100, 1.5x at Lv 200.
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

        @Override
        public void stop() {
            if (target != null) {
                level().destroyBlockProgress(ship.getId(), target, -1);
            }
            target = null;
            ship.getNavigation().stop();
        }

        @Override
        public void tick() {
            ServerLevel level = level();
            ItemStack tool = ship.getWork().getItem(0);
            if (!tool.is(ItemTags.PICKAXES) || !diggable(level, target)) {
                next();
                return;
            }
            Vec3 c = Vec3.atCenterOf(target);
            ship.getLookControl().setLookAt(c.x, c.y, c.z);
            double reach = 3.2;
            if (ship.distanceToSqr(c) > reach * reach) {
                if (++walking > 200) { // can't get there
                    skip.add(target);
                    next();
                    return;
                }
                if (walking % 20 == 1) {
                    ship.getNavigation().moveTo(c.x, target.getY(), c.z, 1.0);
                }
                return;
            }
            ship.getNavigation().stop();
            progress++;
            level.destroyBlockProgress(ship.getId(), target, Math.min(9, progress * 10 / needed));
            if (progress % 4 == 0) {
                level.playSound(null, target, level.getBlockState(target).getSoundType().getHitSound(), SoundSource.NEUTRAL, 0.5F, 0.8F);
            }
            if (progress < needed) {
                return;
            }
            BlockState s = level.getBlockState(target);
            List<ItemStack> drops = Block.getDrops(s, level, target, null, ship, tool);
            if (!fits(ship.getCargo(), drops)) {
                ship.setTaskState(STATE_CARGO_FULL);
                level.destroyBlockProgress(ship.getId(), target, -1);
                target = null;
                return;
            }
            level.destroyBlockProgress(ship.getId(), target, -1);
            level.destroyBlock(target, false, ship);
            drops.forEach(d -> ship.getCargo().addItem(d));
            tool.hurtAndBreak(1, level, ship, item -> { });
            next();
        }

        private void next() {
            if (target != null) {
                level().destroyBlockProgress(ship.getId(), target, -1);
            }
            target = ready() ? nextMineTarget(ship, level(), skip) : null;
            if (target != null) {
                begin();
            } else {
                ship.setTaskState(STATE_NOTHING);
            }
        }
    }
}
