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
                player.sendSystemMessage(Component.translatable("message.shincolle.instant.need", cost), true);
                return InteractionResult.FAIL;
            }
            boolean done = yard instanceof LargeShipyardBlockEntity l ? l.finishInstantly() : ((SmallShipyardBlockEntity) yard).finishInstantly();
            if (!done) {
                player.sendSystemMessage(Component.translatable("message.shincolle.instant.idle"), true);
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(cost);
            }
            player.sendSystemMessage(Component.translatable("message.shincolle.instant.done"), true);
            return InteractionResult.SUCCESS_SERVER;
        }
    }

    /**
     * Recipe Paper (Large Shipyard): sneak + right-click to copy the shipyard's material amounts onto the paper,
     * right-click to set the shipyard to the paper's amounts.
     */
    public static class RecipePaper extends ShipyardToolItem {
        public RecipePaper(Properties properties) {
            super(properties);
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
                player.sendSystemMessage(Component.translatable("message.shincolle.recipe.large_only"), true);
                return InteractionResult.FAIL;
            }
            if (player.isShiftKeyDown()) {
                CompoundTag t = new CompoundTag();
                for (int i = 0; i < 4; i++) {
                    t.putInt("Mat" + i, large.getAmount(i));
                }
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                player.sendSystemMessage(Component.translatable("message.shincolle.recipe.saved"), true);
                return InteractionResult.SUCCESS_SERVER;
            }
            int[] a = amounts(stack);
            if (a == null) {
                player.sendSystemMessage(Component.translatable("message.shincolle.recipe.empty"), true);
                return InteractionResult.FAIL;
            }
            for (int i = 0; i < 4; i++) {
                large.setAmount(i, a[i]);
            }
            player.sendSystemMessage(Component.translatable("message.shincolle.recipe.applied"), true);
            return InteractionResult.SUCCESS_SERVER;
        }
    }
}
