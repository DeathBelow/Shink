package com.deathbelow.shincolle.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Ship Tank (original): a big bucket. Right-click a fluid source to take it in (one fluid type per tank),
 * sneak + right-click a block to pour one bucket out next to it. Polymetal 32, obsidian 128, abyssium 512, grudge 2048 buckets.
 */
public class ShipTankItem extends Item {
    private final int capacity;

    public ShipTankItem(Properties properties, int capacity) {
        super(properties);
        this.capacity = capacity;
    }

    public int capacity() {
        return capacity;
    }

    public static String fluidId(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? "" : d.copyTag().getStringOr("Fluid", "");
    }

    public static int amount(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : d.copyTag().getIntOr("Amount", 0);
    }

    private static void set(ItemStack stack, Fluid fluid, int amount) {
        if (amount <= 0) {
            stack.remove(DataComponents.CUSTOM_DATA);
            return;
        }
        CompoundTag t = new CompoundTag();
        t.putString("Fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
        t.putInt("Amount", amount);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    private static Fluid fluidOf(ItemStack stack) {
        Identifier id = Identifier.tryParse(fluidId(stack));
        return id == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.getValue(id);
    }

    /** One bucket of this fluid into the tank; false when full or holding another fluid. */
    public static boolean addBucket(ItemStack stack, Fluid fluid) {
        if (!(stack.getItem() instanceof ShipTankItem tank)) {
            return false;
        }
        Fluid have = fluidOf(stack);
        if ((have != Fluids.EMPTY && have != fluid) || amount(stack) >= tank.capacity) {
            return false;
        }
        set(stack, fluid, amount(stack) + 1);
        return true;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean pour = player.isShiftKeyDown();
        BlockHitResult hit = getPlayerPOVHitResult(level, player, pour ? ClipContext.Fluid.NONE : ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = hit.getBlockPos();
        if (!pour) {
            BlockState state = level.getBlockState(pos);
            Fluid here = level.getFluidState(pos).getType();
            Fluid have = fluidOf(stack);
            if (here == Fluids.EMPTY || !(state.getBlock() instanceof BucketPickup pickup)) {
                return InteractionResult.PASS;
            }
            if ((have != Fluids.EMPTY && have != here) || amount(stack) >= capacity) {
                Msg.bar(player, Component.translatable("message.shincolle.tank.full"));
                return InteractionResult.FAIL;
            }
            if (pickup.pickupBlock(player, level, pos, state).isEmpty()) {
                return InteractionResult.FAIL;
            }
            set(stack, here, amount(stack) + 1);
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1F, 1F);
        } else {
            Fluid have = fluidOf(stack);
            if (have == Fluids.EMPTY || amount(stack) <= 0) {
                return InteractionResult.PASS;
            }
            BlockPos target = level.getBlockState(pos).canBeReplaced() ? pos : pos.relative(hit.getDirection());
            if (!level.getBlockState(target).canBeReplaced()) {
                return InteractionResult.FAIL;
            }
            level.setBlock(target, have.defaultFluidState().createLegacyBlock(), 11);
            set(stack, have, amount(stack) - 1);
            level.playSound(null, target, SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 1F, 1F);
        }
        return InteractionResult.SUCCESS_SERVER;
    }
}
