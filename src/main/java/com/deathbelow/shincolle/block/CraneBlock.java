package com.deathbelow.shincolle.block;

import com.deathbelow.shincolle.item.TargetWrenchItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Crane: right-click to switch Unload / Load / Resupply. Link a chest with the Target Wrench, or put one next to it. */
public class CraneBlock extends BaseEntityBlock implements TargetWrenchItem.Linkable {
    public CraneBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraneBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlocks.CRANE_BE.get(), CraneBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player p && level.getBlockEntity(pos) instanceof CraneBlockEntity crane) {
            crane.setOwner(p.getUUID());
        }
    }

    /** A Name Tag on the crane names it (its tag on the Operations Table). */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(net.minecraft.world.item.Items.NAME_TAG) || stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME) == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CraneBlockEntity crane) {
            crane.setTag(stack.getHoverName().getString());
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("message.shincolle.crane.named", crane.getTag()), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CraneBlockEntity crane) {
            crane.claim(player.getUUID());
            int m = crane.cycleMode();
            if (player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("message.shincolle.crane.mode",
                        Component.translatable("message.shincolle.crane.mode." + m)), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component linkTo(Level level, BlockPos self, BlockPos target) {
        if (!(level.getBlockEntity(self) instanceof CraneBlockEntity crane) || !(level.getBlockEntity(target) instanceof Container)) {
            return null;
        }
        crane.setChest(target);
        return Component.translatable("message.shincolle.crane.linked");
    }
}
