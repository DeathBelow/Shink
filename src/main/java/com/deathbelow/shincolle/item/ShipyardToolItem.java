package com.deathbelow.shincolle.item;

import com.deathbelow.shincolle.block.LargeShipyardBlockEntity;
import com.deathbelow.shincolle.block.SmallShipyardBlockEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Items used on a shipyard (the shipyard lets them act instead of opening its screen). */
public abstract class ShipyardToolItem extends Item {
    protected ShipyardToolItem(Properties properties) {
        super(properties);
    }

    protected abstract InteractionResult onShipyard(Level level, Player player, ItemStack stack, BlockEntity yard);

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockEntity be = ctx.getLevel().getBlockEntity(ctx.getClickedPos());
        if (!(be instanceof SmallShipyardBlockEntity || be instanceof LargeShipyardBlockEntity) || ctx.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        return onShipyard(ctx.getLevel(), ctx.getPlayer(), ctx.getItemInHand(), be);
    }

    /** Instant Construction Material: finishes the build in progress (1 for the Vent, 4 for the Large Shipyard). */
    public static class InstantConstruction extends ShipyardToolItem {
        public InstantConstruction(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult onShipyard(Level level, Player player, ItemStack stack, BlockEntity yard) {
            int cost = yard instanceof LargeShipyardBlockEntity ? 4 : 1;
            if (!player.getAbilities().instabuild && stack.getCount() < cost) {
                Msg.bar(player, Component.translatable("message.shincolle.instant.need", cost));
                return InteractionResult.FAIL;
            }
            boolean done = yard instanceof LargeShipyardBlockEntity l ? l.finishInstantly() : ((SmallShipyardBlockEntity) yard).finishInstantly();
            if (!done) {
                Msg.bar(player, Component.translatable("message.shincolle.instant.idle"));
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(cost);
            }
            Msg.bar(player, Component.translatable("message.shincolle.instant.done"));
            return InteractionResult.SUCCESS_SERVER;
        }
    }

    /**
     * Recipe Paper (Large Shipyard): sneak + right-click to copy the shipyard's material amounts onto the paper,
     * right-click to set the shipyard to the paper's amounts.
     * Sneak + right-click any other chest: learn the crafting recipe laid out in its first 9 slots (3 x 3), for a ship's
     * crafting work.
     */
    public static class RecipePaper extends ShipyardToolItem {
        public RecipePaper(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            BlockEntity be = level.getBlockEntity(ctx.getClickedPos());
            Player player = ctx.getPlayer();
            if (player == null || !player.isShiftKeyDown() || be instanceof SmallShipyardBlockEntity || be instanceof LargeShipyardBlockEntity
                    || !(be instanceof net.minecraft.world.Container chest) || chest.getContainerSize() < 9) {
                return super.useOn(ctx);
            }
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            java.util.List<ItemStack> grid = new java.util.ArrayList<>();
            for (int i = 0; i < 9; i++) {
                grid.add(chest.getItem(i).copyWithCount(1));
            }
            if (grid.stream().allMatch(ItemStack::isEmpty)) {
                Msg.bar(player, Component.translatable("message.shincolle.recipe.craft_empty"));
                return InteractionResult.FAIL;
            }
            net.minecraft.world.item.crafting.CraftingInput input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid);
            var recipe = ((net.minecraft.server.level.ServerLevel) level).recipeAccess()
                    .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
            if (recipe.isEmpty()) {
                Msg.bar(player, Component.translatable("message.shincolle.recipe.craft_invalid"));
                return InteractionResult.FAIL;
            }
            ItemStack result = recipe.get().value().assemble(input);
            ItemStack paper = ctx.getItemInHand();
            CustomData d = paper.get(DataComponents.CUSTOM_DATA);
            CompoundTag t = d == null ? new CompoundTag() : d.copyTag();
            for (int i = 0; i < 9; i++) {
                ItemStack g = grid.get(i);
                t.putString("Craft" + i, g.isEmpty() ? "" : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(g.getItem()).toString());
            }
            t.putString("CraftResult", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
            t.putInt("CraftCount", result.getCount());
            paper.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
            Msg.bar(player, Component.translatable("message.shincolle.recipe.craft_saved", result.getCount(), result.getHoverName()));
            return InteractionResult.SUCCESS_SERVER;
        }

        /** The learned 3 x 3 crafting grid (one item per cell), or null. */
        public static java.util.List<ItemStack> craftGrid(ItemStack stack) {
            if (!(stack.getItem() instanceof RecipePaper)) {
                return null;
            }
            CustomData d = stack.get(DataComponents.CUSTOM_DATA);
            if (d == null) {
                return null;
            }
            CompoundTag t = d.copyTag();
            if (t.getString("Craft0").isEmpty()) {
                return null;
            }
            java.util.List<ItemStack> grid = new java.util.ArrayList<>();
            for (int i = 0; i < 9; i++) {
                String id = t.getStringOr("Craft" + i, "");
                net.minecraft.resources.Identifier key = id.isEmpty() ? null : net.minecraft.resources.Identifier.tryParse(id);
                grid.add(key == null ? ItemStack.EMPTY : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(key)));
            }
            return grid;
        }

        /** "4 x Torch" for tooltips, or null. */
        public static Component craftResult(ItemStack stack) {
            CustomData d = stack.get(DataComponents.CUSTOM_DATA);
            if (d == null || d.copyTag().getString("CraftResult").isEmpty()) {
                return null;
            }
            CompoundTag t = d.copyTag();
            net.minecraft.resources.Identifier key = net.minecraft.resources.Identifier.tryParse(t.getStringOr("CraftResult", ""));
            if (key == null) {
                return null;
            }
            return Component.literal(t.getIntOr("CraftCount", 1) + " x ")
                    .append(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(key)).getHoverName());
        }

        public static int[] amounts(ItemStack stack) {
            CustomData d = stack.get(DataComponents.CUSTOM_DATA);
            if (d == null) {
                return null;
            }
            CompoundTag t = d.copyTag();
            if (t.getInt("Mat0").isEmpty()) {
                return null;
            }
            return new int[] {t.getIntOr("Mat0", 0), t.getIntOr("Mat1", 0), t.getIntOr("Mat2", 0), t.getIntOr("Mat3", 0)};
        }

        @Override
        protected InteractionResult onShipyard(Level level, Player player, ItemStack stack, BlockEntity yard) {
            if (!(yard instanceof LargeShipyardBlockEntity large)) {
                Msg.bar(player, Component.translatable("message.shincolle.recipe.large_only"));
                return InteractionResult.FAIL;
            }
            if (player.isShiftKeyDown()) {
                CustomData old = stack.get(DataComponents.CUSTOM_DATA);
                CompoundTag t = old == null ? new CompoundTag() : old.copyTag();
                for (int i = 0; i < 4; i++) {
                    t.putInt("Mat" + i, large.getAmount(i));
                }
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                Msg.bar(player, Component.translatable("message.shincolle.recipe.saved"));
                return InteractionResult.SUCCESS_SERVER;
            }
            int[] a = amounts(stack);
            if (a == null) {
                Msg.bar(player, Component.translatable("message.shincolle.recipe.empty"));
                return InteractionResult.FAIL;
            }
            for (int i = 0; i < 4; i++) {
                large.setAmount(i, a[i]);
            }
            Msg.bar(player, Component.translatable("message.shincolle.recipe.applied"));
            return InteractionResult.SUCCESS_SERVER;
        }
    }
}
