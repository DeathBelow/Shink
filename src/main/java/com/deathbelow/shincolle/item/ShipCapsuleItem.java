package com.deathbelow.shincolle.item;

import com.deathbelow.shincolle.ModItems;
import com.deathbelow.shincolle.entity.ShipEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * Ship Capsule: right-click your ship with an empty capsule to pack her up exactly as she is (level, cargo,
 * equipment, settings). Right-click a block with the filled capsule to bring her back; the capsule is reusable.
 */
public class ShipCapsuleItem extends Item {
    public ShipCapsuleItem(Properties properties) {
        super(properties);
    }

    public static boolean isFilled(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d != null && d.copyTag().contains("Entity");
    }

    public static CompoundTag data(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? null : d.copyTag();
    }

    public static ItemStack fill(ShipEntity ship, CompoundTag entityTag) {
        ItemStack stack = new ItemStack(ModItems.SHIP_CAPSULE.get());
        CompoundTag data = new CompoundTag();
        data.putString("Type", EntityType.getKey(ship.getType()).toString());
        data.put("Entity", entityTag);
        data.putInt("Level", ship.getShipLevel());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.shincolle.ship_capsule.named", ship.getDisplayName()));
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        ItemStack stack = ctx.getItemInHand();
        if (!isFilled(stack)) {
            return InteractionResult.PASS;
        }
        if (!(ctx.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        CompoundTag data = data(stack);
        Player player = ctx.getPlayer();
        Identifier id = Identifier.tryParse(data.getStringOr("Type", ""));
        EntityType<?> type = id == null ? null
                : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        Entity e = type == null ? null : type.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (!(e instanceof ShipEntity ship)) {
            return InteractionResult.FAIL;
        }
        data.getCompound("Entity").ifPresent(tag -> ship.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag)));
        if (level.getEntity(ship.getUUID()) != null) {
            ship.setUUID(java.util.UUID.randomUUID()); // a copy of a ship already in the world: give it its own identity
            ship.leaveFleet();
        }
        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        ship.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, (player != null ? player.getYRot() : 0) + 180.0F, 0.0F);
        ship.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        level.addFreshEntity(ship);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL, ship.getX(), ship.getY(0.5), ship.getZ(), 30, 0.3, 0.6, 0.3, 0.2);
        // Back to an empty capsule (also in creative: the ship is out, so the capsule is empty).
        ItemStack empty = new ItemStack(ModItems.SHIP_CAPSULE.get());
        if (player != null && stack.getCount() == 1) {
            player.setItemInHand(ctx.getHand(), empty);
            return InteractionResult.SUCCESS_SERVER;
        }
        stack.shrink(1);
        if (player != null && !player.getInventory().add(empty)) {
            net.minecraft.world.Containers.dropItemStack(level, player.getX(), player.getY(), player.getZ(), empty);
        }
        return InteractionResult.SUCCESS_SERVER;
    }
}
