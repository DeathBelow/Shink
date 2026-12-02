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
import net.minecraft.world.InteractionHand;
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
            STATE_TARGET_FULL = 11;
    public static final String[] STATE_KEYS = {"idle", "working", "no_tool", "cargo_full", "nothing", "no_station", "no_link",
            "no_fuel", "busy", "no_recipe", "no_materials", "target_full"};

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
        } else if (!stationed(ship)) {
            state = STATE_NO_STATION;
        } else {
            state = switch (task) {
                case TASK_MINING -> mine(ship, level);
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

    /** Sitting, or guarding a spot she has reached. */
    private static boolean stationed(ShipEntity ship) {
        if (ship.isOrderedToSit()) {
            return true;
        }
        Vec3 at = ship.getGuardPos() == null ? null : ship.stationPoint();
        return at != null && ship.distanceToSqr(at.x, ship.getY(), at.z) < 4.0 * 4.0;
    }

    // ------------------------------------------------------------------ mining

    private static boolean mineable(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(ORES) || s.is(GRAVELS)
                || s.is(net.minecraft.world.level.block.Blocks.GRAVEL);
    }

    private static int mine(ShipEntity ship, ServerLevel level) {
        ItemStack tool = ship.getWork().getItem(0);
        if (!tool.is(ItemTags.PICKAXES)) {
            return STATE_NO_TOOL;
        }
        BlockPos feet = ship.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (int dy = 1; dy >= -3; dy--) {
            for (int dx = -MINE_RADIUS; dx <= MINE_RADIUS; dx++) {
                for (int dz = -MINE_RADIUS; dz <= MINE_RADIUS; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue; // not the ground she stands on
                    }
                    BlockPos p = feet.offset(dx, dy, dz);
                    BlockState s = level.getBlockState(p);
                    if (!mineable(s) || !tool.isCorrectToolForDrops(s)) {
                        continue;
                    }
                    double d = p.distSqr(feet) + (dy < 0 ? 0.5 : 0); // prefer what's beside her over digging down
                    if (d < bestD) {
                        bestD = d;
                        best = p;
                    }
                }
            }
        }
        if (best == null) {
            return STATE_NOTHING;
        }
        BlockState s = level.getBlockState(best);
        List<ItemStack> drops = Block.getDrops(s, level, best, level.getBlockEntity(best), ship, tool);
        if (!fits(ship.getCargo(), drops)) {
            return STATE_CARGO_FULL;
        }
        level.destroyBlock(best, false, ship);
        drops.forEach(d -> ship.getCargo().addItem(d));
        ship.swing(InteractionHand.MAIN_HAND);
        ship.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(best));
        tool.hurtAndBreak(1, level, ship, item -> { });
        return STATE_WORKING;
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
        ship.swing(InteractionHand.MAIN_HAND);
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
            ship.swing(InteractionHand.MAIN_HAND);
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
        ship.swing(InteractionHand.MAIN_HAND);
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
}
