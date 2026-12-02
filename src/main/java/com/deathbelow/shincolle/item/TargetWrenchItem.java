package com.deathbelow.shincolle.item;

import com.deathbelow.shincolle.ModAttachments;
import com.deathbelow.shincolle.entity.ShipEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Target Wrench.
 * <ul>
 * <li>Right-click a mob: your ships stop attacking that kind of mob on sight (again to undo). They still fight back.</li>
 * <li>Right-click the air: list those mobs. Sneak + right-click the air: clear the list.</li>
 * <li>Sneak + right-click a block that can be linked (Waypoint, Crane), then another (Waypoint, chest): link them.</li>
 * </ul>
 */
public class TargetWrenchItem extends Item {
    public TargetWrenchItem(Properties properties) {
        super(properties);
    }

    /** Blocks the wrench can link. */
    public interface Linkable {
        /** Link from this block to {@code target}; returns a message for the player, or null if it can't. */
        Component linkTo(Level level, BlockPos self, BlockPos target);
    }

    public static List<String> ignored(Player player) {
        return player.getData(ModAttachments.IGNORED_TARGETS);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof ShipEntity || target instanceof Player) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        String id = EntityType.getKey(target.getType()).toString();
        List<String> list = new ArrayList<>(ignored(player));
        boolean removed = list.remove(id);
        if (!removed) {
            list.add(id);
        }
        player.setData(ModAttachments.IGNORED_TARGETS, List.copyOf(list));
        player.sendSystemMessage(Component.translatable(removed ? "message.shincolle.wrench.attack" : "message.shincolle.wrench.ignore",
                target.getType().getDescription()), true);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            player.setData(ModAttachments.IGNORED_TARGETS, List.of());
            Msg.bar(player, Component.translatable("message.shincolle.wrench.cleared"));
            return InteractionResult.SUCCESS_SERVER;
        }
        List<String> list = ignored(player);
        if (list.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.shincolle.wrench.none"));
        } else {
            player.sendSystemMessage(Component.translatable("message.shincolle.wrench.list").withStyle(ChatFormatting.GOLD));
            for (String id : list) {
                Component name = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(net.minecraft.resources.Identifier.tryParse(id)).map(EntityType::getDescription).orElse(Component.literal(id));
                player.sendSystemMessage(Component.literal(" - ").append(name));
            }
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Sneak + right-click blocks: first click picks a linkable block, second click links it to the clicked block. */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = ctx.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = ctx.getItemInHand();
        BlockPos pos = ctx.getClickedPos();
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = d == null ? new CompoundTag() : d.copyTag();
        if (tag.getInt("LinkY").isPresent()) {
            BlockPos from = new BlockPos(tag.getIntOr("LinkX", 0), tag.getIntOr("LinkY", 0), tag.getIntOr("LinkZ", 0));
            stack.remove(DataComponents.CUSTOM_DATA);
            if (from.equals(pos)) {
                Msg.bar(player, Component.translatable("message.shincolle.wrench.link_cancel"));
                return InteractionResult.SUCCESS_SERVER;
            }
            if (level.getBlockState(from).getBlock() instanceof Linkable link) {
                Component msg = link.linkTo(level, from, pos);
                Msg.bar(player, msg != null ? msg : Component.translatable("message.shincolle.wrench.link_fail"));
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        if (level.getBlockState(pos).getBlock() instanceof Linkable) {
            tag.putInt("LinkX", pos.getX());
            tag.putInt("LinkY", pos.getY());
            tag.putInt("LinkZ", pos.getZ());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            Msg.bar(player, Component.translatable("message.shincolle.wrench.link_start"));
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }
}
