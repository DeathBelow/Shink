package com.deathbelow.shincolle.item;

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
 * What an owned ship leaves behind when she sinks (the original dropped a ship egg holding her data).
 * Right-click a block to redeploy her: same ship, settings, cargo and equipment, one level lower,
 * for a third of her level in the user's experience levels.
 */
public class ShipwreckItem extends Item {
    public ShipwreckItem(Properties properties) {
        super(properties);
    }

    /** Experience levels needed to redeploy a ship of this level (original: level / 3). */
    public static int levelCost(int shipLevel) {
        return shipLevel / 3;
    }

    public static ItemStack create(ShipEntity ship, CompoundTag entityTag, int level) {
        ItemStack stack = new ItemStack(com.deathbelow.shincolle.ModItems.SHIPWRECK.get());
        CompoundTag data = new CompoundTag();
        data.putString("Type", EntityType.getKey(ship.getType()).toString());
        data.put("Entity", entityTag);
        data.putInt("Level", level);
        data.putString("Owner", ship.getOwner() != null ? ship.getOwner().getName().getString() : "");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.shincolle.shipwreck.named", ship.getDisplayName()));
        return stack;
    }

    public static CompoundTag data(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? null : d.copyTag();
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = ctx.getItemInHand();
        CompoundTag data = data(stack);
        Player player = ctx.getPlayer();
        if (data == null || player == null) {
            return InteractionResult.FAIL;
        }
        int cost = com.deathbelow.shincolle.ShinColleConfig.get(com.deathbelow.shincolle.ShinColleConfig.REDEPLOY_COSTS_XP)
                ? levelCost(data.getIntOr("Level", 1)) : 0;
        if (!player.getAbilities().instabuild && player.experienceLevel < cost) {
            player.sendSystemMessage(Component.translatable("message.shincolle.redeploy_cost", cost));
            return InteractionResult.FAIL;
        }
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
        ship.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot() + 180.0F, 0.0F);
        ship.setHealth(ship.getMaxHealth());
        ship.deathTime = 0;
        ship.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        level.addFreshEntity(ship);
        if (!player.getAbilities().instabuild) {
            player.giveExperienceLevels(-cost);
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS_SERVER;
    }
}
