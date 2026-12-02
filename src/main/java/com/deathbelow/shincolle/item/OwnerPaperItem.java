package com.deathbelow.shincolle.item;

import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * Owner Paper: hand a ship over to another player. The owner signs it first (right-click), the new owner signs it
 * second, then the owner sneak + right-clicks the ship with it. Sneak + right-click the air to tear it up (clear).
 */
public class OwnerPaperItem extends Item {
    public OwnerPaperItem(Properties properties) {
        super(properties);
    }

    public static CompoundTag data(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    public static UUID signer(ItemStack stack, String key) {
        String s = data(stack).getStringOr(key, "");
        return s.isEmpty() ? null : UUID.fromString(s);
    }

    public static String signerName(ItemStack stack, String key) {
        return data(stack).getStringOr(key + "Name", "");
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        CompoundTag tag = data(stack);
        if (player.isShiftKeyDown()) {
            stack.remove(DataComponents.CUSTOM_DATA);
            player.sendSystemMessage(Component.translatable("message.shincolle.owner_paper.cleared"), true);
            return InteractionResult.SUCCESS_SERVER;
        }
        String me = player.getUUID().toString();
        if (tag.getStringOr("From", "").isEmpty()) {
            tag.putString("From", me);
            tag.putString("FromName", player.getName().getString());
            player.sendSystemMessage(Component.translatable("message.shincolle.owner_paper.from"), true);
        } else if (!tag.getStringOr("From", "").equals(me) && tag.getStringOr("To", "").isEmpty()) {
            tag.putString("To", me);
            tag.putString("ToName", player.getName().getString());
            player.sendSystemMessage(Component.translatable("message.shincolle.owner_paper.to", tag.getStringOr("FromName", "?")), true);
        } else {
            player.sendSystemMessage(Component.translatable("message.shincolle.owner_paper.done"), true);
            return InteractionResult.FAIL;
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return InteractionResult.SUCCESS_SERVER;
    }
}
