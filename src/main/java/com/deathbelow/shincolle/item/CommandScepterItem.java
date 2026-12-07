package com.deathbelow.shincolle.item;

import com.deathbelow.shincolle.entity.Formation;
import com.deathbelow.shincolle.entity.ShipEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Wo-Class Command Scepter: holds a fleet of up to 6 of your ships.
 * <ul>
 *   <li>Right-click one of your ships: add her to / remove her from the fleet.</li>
 *   <li>Right-click a block: the fleet sails there and guards that spot.</li>
 *   <li>Right-click a mob: the fleet attacks it.</li>
 *   <li>Right-click the air: the fleet follows you again.</li>
 *   <li>Sneak + right-click: next formation (needs 3+ ships).</li>
 * </ul>
 * The fleet is stored on the scepter itself. A ship belongs to at most one scepter's fleet; she shows it in her
 * screen and can leave it there.
 */
public class CommandScepterItem extends Item {
    public CommandScepterItem(Properties properties) {
        super(properties);
    }

    // ---- data on the scepter ----

    public static CompoundTag data(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    public static List<UUID> fleet(ItemStack stack) {
        List<UUID> out = new ArrayList<>();
        data(stack).getList("Fleet").ifPresent(list -> {
            for (int i = 0; i < list.size(); i++) {
                list.getString(i).ifPresent(s -> {
                    try {
                        out.add(UUID.fromString(s));
                    } catch (IllegalArgumentException ignored) {
                        // skip a bad entry
                    }
                });
            }
        });
        return out;
    }

    public static List<String> names(ItemStack stack) {
        List<String> out = new ArrayList<>();
        data(stack).getList("Names").ifPresent(list -> {
            for (int i = 0; i < list.size(); i++) {
                list.getString(i).ifPresent(out::add);
            }
        });
        return out;
    }

    /** This scepter's fleet id (created on first use). */
    public static String fleetId(ItemStack stack) {
        CompoundTag tag = data(stack);
        String id = tag.getStringOr("FleetId", "");
        if (id.isEmpty()) {
            id = UUID.randomUUID().toString();
            tag.putString("FleetId", id);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        return id;
    }

    /** Shown in the ships' screens: the scepter's custom name (anvil), or "Fleet" + a short code. */
    public static String fleetName(ItemStack stack) {
        Component custom = stack.get(DataComponents.CUSTOM_NAME);
        return custom != null ? custom.getString() : "Fleet " + fleetId(stack).substring(0, 4).toUpperCase();
    }

    /** Guard point of this fleet, or null. */
    public static BlockPos guardPos(ItemStack stack) {
        CompoundTag tag = data(stack);
        return tag.getInt("GuardY").isPresent()
                ? new BlockPos(tag.getIntOr("GuardX", 0), tag.getIntOr("GuardY", 0), tag.getIntOr("GuardZ", 0)) : null;
    }

    private static void setGuardData(ItemStack stack, BlockPos pos) {
        CompoundTag tag = data(stack);
        if (pos == null) {
            tag.remove("GuardX");
            tag.remove("GuardY");
            tag.remove("GuardZ");
        } else {
            tag.putInt("GuardX", pos.getX());
            tag.putInt("GuardY", pos.getY());
            tag.putInt("GuardZ", pos.getZ());
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static int formation(ItemStack stack) {
        return data(stack).getIntOr("Formation", 0);
    }

    private static void save(ItemStack stack, List<UUID> fleet, List<String> names, int formation) {
        CompoundTag tag = data(stack);
        ListTag ids = new ListTag();
        fleet.forEach(u -> ids.add(StringTag.valueOf(u.toString())));
        ListTag ns = new ListTag();
        names.forEach(n -> ns.add(StringTag.valueOf(n)));
        tag.put("Fleet", ids);
        tag.put("Names", ns);
        tag.putInt("Formation", formation);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /**
     * Fleet ships that are loaded in this level and still yours. Ships that left this fleet
     * (Leave fleet in their screen) are dropped from the scepter's list.
     */
    private static List<ShipEntity> members(ServerLevel level, Player player, ItemStack stack) {
        String fid = fleetId(stack);
        String fname = fleetName(stack);
        List<UUID> ids = fleet(stack);
        List<String> names = names(stack);
        List<ShipEntity> out = new ArrayList<>();
        boolean pruned = false;
        for (int i = ids.size() - 1; i >= 0; i--) {
            Entity e = level.getEntity(ids.get(i));
            if (e instanceof ShipEntity ship && ship.isAlive()) {
                if (!fid.equals(ship.getFleetId()) || !ship.isOwnedBy(player)) {
                    ids.remove(i);
                    if (i < names.size()) {
                        names.remove(i);
                    }
                    pruned = true;
                    continue;
                }
                ship.setFleet(fid, fname); // keeps the name current after an anvil rename
                out.add(0, ship);
            }
        }
        if (pruned) {
            save(stack, ids, names, formation(stack));
        }
        applyFormation(level, player, stack); // also gives fleets from older builds their order
        return out;
    }

    /** Give every loaded member her formation and place (formations need 3+ ships). */
    private static void applyFormation(ServerLevel level, Player player, ItemStack stack) {
        List<UUID> ids = fleet(stack);
        int f = ids.size() >= Formation.MIN_SHIPS ? formation(stack) : 0;
        for (int i = 0; i < ids.size(); i++) {
            if (level.getEntity(ids.get(i)) instanceof ShipEntity ship && ship.isOwnedBy(player)) {
                ship.setFormation(f, i);
            }
        }
    }

    private static void say(Player player, Component msg) {
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(msg));
        }
    }

    // ---- interactions ----

    /** Right-click a ship (add/remove) or a mob (attack). */
    @Override
    public InteractionResult interactLivingEntity(ItemStack ignored, Player player, LivingEntity target, InteractionHand hand) {
        if (!(player.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        // Work on the real stack (in creative the game hands us a copy).
        ItemStack stack = player.getItemInHand(hand);
        if (target instanceof ShipEntity ship && ship.isOwnedBy(player)) {
            members(level, player, stack); // drop ships that left
            String fid = fleetId(stack);
            if (ship.inFleet() && !fid.equals(ship.getFleetId())) {
                say(player, Component.translatable("message.shincolle.fleet.other", ship.getDisplayName(), ship.getFleetName())
                        .withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
            List<UUID> ids = fleet(stack);
            List<String> names = names(stack);
            int idx = ids.indexOf(ship.getUUID());
            if (idx >= 0) {
                ids.remove(idx);
                if (idx < names.size()) {
                    names.remove(idx);
                }
                ship.leaveFleet();
                say(player, Component.translatable("message.shincolle.fleet.removed", ship.getDisplayName(), ids.size()));
            } else if (ids.size() >= Formation.MAX_SHIPS) {
                say(player, Component.translatable("message.shincolle.fleet.full").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            } else {
                // A ship that came back with a new identity (older builds): drop her old entry by name.
                int old = names.indexOf(ship.getDisplayName().getString());
                if (old >= 0 && old < ids.size() && level.getEntity(ids.get(old)) == null) {
                    ids.remove(old);
                    names.remove(old);
                }
                ids.add(ship.getUUID());
                names.add(ship.getDisplayName().getString());
                ship.setFleet(fid, fleetName(stack));
                say(player, Component.translatable("message.shincolle.fleet.added", ship.getDisplayName(), ids.size()));
            }
            save(stack, ids, names, formation(stack));
            applyFormation(level, player, stack);
            return InteractionResult.SUCCESS_SERVER;
        }
        List<ShipEntity> ships = members(level, player, stack);
        if (ships.isEmpty()) {
            say(player, Component.translatable("message.shincolle.fleet.empty"));
            return InteractionResult.FAIL;
        }
        for (ShipEntity s : ships) {
            if (!s.isFriendlyTo(target)) {
                s.setTarget(target);
            }
        }
        say(player, Component.translatable("message.shincolle.fleet.attack", target.getDisplayName()));
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Right-click a block: guard there. Sneaking: next formation. */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (!(ctx.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(ctx.getHand());
        if (level.getBlockEntity(ctx.getClickedPos()) instanceof com.deathbelow.shincolle.block.OpsTableBlockEntity table) {
            // Operations Table: put this fleet to work in its area (again: call it back).
            if (table.getOwner() != null && !table.getOwner().equals(player.getUUID())) {
                say(player, Component.translatable("message.shincolle.ops.not_yours"));
                return InteractionResult.FAIL;
            }
            members(level, player, stack);
            boolean on = table.assignFleet(fleetId(stack), fleetName(stack), fleet(stack), names(stack));
            say(player, Component.translatable(on ? "message.shincolle.ops.assigned" : "message.shincolle.ops.released", fleetName(stack),
                    table.getDisplayName()));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (player.isShiftKeyDown()) {
            cycleFormation(level, player, stack);
            return InteractionResult.SUCCESS_SERVER;
        }
        List<ShipEntity> ships = members(level, player, stack);
        if (ships.isEmpty()) {
            say(player, Component.translatable("message.shincolle.fleet.empty"));
            return InteractionResult.FAIL;
        }
        // On a Waypoint: guard there, and patrol its route.
        BlockPos pos = level.getBlockState(ctx.getClickedPos()).getBlock() instanceof com.deathbelow.shincolle.block.WaypointBlock
                ? ctx.getClickedPos() : ctx.getClickedPos().relative(ctx.getClickedFace());
        for (ShipEntity s : ships) {
            s.setGuard(pos, player.getYRot());
            s.getNavigation().stop();
        }
        setGuardData(stack, pos);
        say(player, Component.translatable("message.shincolle.fleet.guard", pos.getX(), pos.getY(), pos.getZ()));
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Right-click the air: follow me. Sneaking: next formation. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            cycleFormation(server, player, stack);
            return InteractionResult.SUCCESS_SERVER;
        }
        List<ShipEntity> ships = members(server, player, stack);
        if (ships.isEmpty()) {
            say(player, Component.translatable("message.shincolle.fleet.empty"));
            return InteractionResult.FAIL;
        }
        for (ShipEntity s : ships) {
            s.setGuard(null, 0);
            s.setOrderedToSit(false);
            s.setInSittingPose(false);
        }
        setGuardData(stack, null);
        say(player, Component.translatable("message.shincolle.fleet.follow"));
        return InteractionResult.SUCCESS_SERVER;
    }

    private static void cycleFormation(ServerLevel level, Player player, ItemStack stack) {
        List<UUID> ids = fleet(stack);
        if (ids.size() < Formation.MIN_SHIPS) {
            say(player, Component.translatable("message.shincolle.fleet.too_small", Formation.MIN_SHIPS).withStyle(ChatFormatting.RED));
            return;
        }
        int next = (formation(stack) + 1) % Formation.ALL.length;
        save(stack, ids, names(stack), next);
        applyFormation(level, player, stack);
        say(player, Component.translatable("message.shincolle.fleet.formation",
                Component.translatable("formation.shincolle." + Formation.get(next).key())));
    }
}
