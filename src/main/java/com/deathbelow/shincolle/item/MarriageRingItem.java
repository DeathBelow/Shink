package com.deathbelow.shincolle.item;

import com.deathbelow.shincolle.ModAttachments;
import com.deathbelow.shincolle.ModParticles;
import com.deathbelow.shincolle.entity.ShipEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Marriage Ring. Given to a ship with full bond, she marries you. Carried and switched on (right-click),
 * it gives you powers that grow with how many ships you've married (original ring abilities):
 * any: breathe, see and dig under water (Conduit Power); 6+: swim like a dolphin; 12+: immune to fire.
 * Your ships nearby get shy around it.
 */
public class MarriageRingItem extends Item {
    public static final int SWIM_AT = 6, FIRE_AT = 12;

    public MarriageRingItem(Properties properties) {
        super(properties);
    }

    public static boolean isActive(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            boolean on = !isActive(stack);
            if (on) {
                stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            } else {
                stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
            }
            Msg.bar(player, Component.translatable(on ? "message.shincolle.ring.on" : "message.shincolle.ring.off",
                    player.getData(ModAttachments.MARRIAGES)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        if (!(entity instanceof Player player) || !isActive(stack) || player.tickCount % 40 != 0) {
            return;
        }
        int married = player.getData(ModAttachments.MARRIAGES);
        if (player.isInWater()) {
            player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 100, 0, true, false));
            if (married >= SWIM_AT) {
                player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 100, 0, true, false));
            }
        }
        if (married >= FIRE_AT) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, true, false));
        }
        if (player.tickCount % 120 == 0) {
            for (ShipEntity s : level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(6, 5, 6),
                    s -> s.isAlive() && s.isOwnedBy(player) && s.hasFuel())) {
                if (level.getRandom().nextInt(4) == 0) {
                    s.emote(ModParticles.HEART, false);
                }
            }
        }
    }
}
