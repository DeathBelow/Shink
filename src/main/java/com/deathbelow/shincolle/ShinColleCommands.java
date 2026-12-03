package com.deathbelow.shincolle;

import com.deathbelow.shincolle.entity.ShipEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Admin commands (permission level 2):
 * <pre>
 * /shincolle ship &lt;targets&gt; info | refill | heal | level &lt;n&gt; | size &lt;0-3&gt; | bond &lt;n&gt; | owner &lt;player&gt; | free
 * /shincolle clearwild [radius]
 * /shincolle spawnwild &lt;ship type&gt; [size 0-3]   (a hostile abyssal at your position; size 2-3 are bosses)
 * </pre>
 */
public final class ShinColleCommands {

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("shincolle")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("ship")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.literal("info").executes(c -> each(c, s -> info(c, s))))
                                .then(Commands.literal("refill").executes(c -> each(c, ShipEntity::refillSupplies)))
                                .then(Commands.literal("heal").executes(c -> each(c, s -> s.setHealth(s.getMaxHealth()))))
                                .then(Commands.literal("level").then(Commands.argument("level", IntegerArgumentType.integer(1, ShipEntity.MAX_LEVEL))
                                        .executes(c -> each(c, s -> s.setShipLevel(IntegerArgumentType.getInteger(c, "level"))))))
                                .then(Commands.literal("size").then(Commands.argument("size", IntegerArgumentType.integer(0, 3))
                                        .executes(c -> each(c, s -> s.setSize(IntegerArgumentType.getInteger(c, "size"))))))
                                .then(Commands.literal("bond").then(Commands.argument("bond", IntegerArgumentType.integer(0, ShipEntity.MAX_AFFECTION))
                                        .executes(c -> each(c, s -> s.addAffection(IntegerArgumentType.getInteger(c, "bond") - s.getAffection())))))
                                .then(Commands.literal("owner").then(Commands.argument("player", EntityArgument.player())
                                        .executes(c -> {
                                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                            return each(c, s -> {
                                                s.leaveFleet();
                                                s.tame(p);
                                            });
                                        })))
                                .then(Commands.literal("free").executes(c -> each(c, s -> {
                                    s.leaveFleet();
                                    s.setTame(false, true);
                                    s.setOwner(null);
                                })))))
                .then(Commands.literal("spawnwild")
                        .then(Commands.argument("type", net.minecraft.commands.arguments.IdentifierArgument.id())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggestResource(
                                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.keySet().stream()
                                                .filter(k -> k.getNamespace().equals(ShinColle.MOD_ID)), b))
                                .executes(c -> spawnWild(c, -1))
                                .then(Commands.argument("size", IntegerArgumentType.integer(0, 3))
                                        .executes(c -> spawnWild(c, IntegerArgumentType.getInteger(c, "size"))))))
                .then(Commands.literal("clearwild")
                        .executes(c -> clearWild(c, 64))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 512))
                                .executes(c -> clearWild(c, IntegerArgumentType.getInteger(c, "radius"))))));
    }

    private static int spawnWild(CommandContext<CommandSourceStack> c, int size) {
        net.minecraft.resources.Identifier id = net.minecraft.commands.arguments.IdentifierArgument.getId(c, "type");
        net.minecraft.server.level.ServerLevel level = c.getSource().getLevel();
        var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        Entity e = type.isPresent() ? type.get().create(level, net.minecraft.world.entity.EntitySpawnReason.NATURAL) : null;
        if (!(e instanceof ShipEntity ship)) {
            if (e != null) {
                e.discard();
            }
            c.getSource().sendFailure(Component.translatable("commands.shincolle.not_a_ship", id.toString()));
            return 0;
        }
        net.minecraft.world.phys.Vec3 at = c.getSource().getPosition();
        ship.snapTo(at.x, at.y, at.z, c.getSource().getRotation().y, 0F);
        ship.finalizeSpawn(level, level.getCurrentDifficultyAt(ship.blockPosition()), net.minecraft.world.entity.EntitySpawnReason.NATURAL, null);
        if (size >= 0) {
            ship.setSize(size);
        }
        level.addFreshEntity(ship);
        c.getSource().sendSuccess(() -> Component.translatable("commands.shincolle.spawned", ship.getDisplayName(), ship.getSize()), true);
        return 1;
    }

    private static int each(CommandContext<CommandSourceStack> c, Consumer<ShipEntity> action) throws CommandSyntaxException {
        Collection<? extends Entity> targets = EntityArgument.getEntities(c, "targets");
        List<ShipEntity> ships = new ArrayList<>();
        for (Entity e : targets) {
            if (e instanceof ShipEntity s) {
                ships.add(s);
            }
        }
        if (ships.isEmpty()) {
            c.getSource().sendFailure(Component.translatable("commands.shincolle.no_ship"));
            return 0;
        }
        ships.forEach(action);
        int n = ships.size();
        c.getSource().sendSuccess(() -> Component.translatable("commands.shincolle.done", n), true);
        return n;
    }

    private static void info(CommandContext<CommandSourceStack> c, ShipEntity s) {
        Component owner = s.getOwner() != null ? s.getOwner().getDisplayName() : Component.literal("-");
        c.getSource().sendSuccess(() -> Component.translatable("commands.shincolle.info", s.getDisplayName(), s.getShipLevel(),
                Math.round(s.getHealth()), Math.round(s.getMaxHealth()), s.getFuel() / 20, s.getAmmo(), s.getHeavyAmmo(),
                s.getMorale(), s.getAffection(), s.isMarried() ? "yes" : "no", owner, s.isWild() ? "yes" : "no"), false);
    }

    private static int clearWild(CommandContext<CommandSourceStack> c, int radius) {
        var src = c.getSource();
        var box = new net.minecraft.world.phys.AABB(src.getPosition(), src.getPosition()).inflate(radius);
        List<ShipEntity> wild = src.getLevel().getEntitiesOfClass(ShipEntity.class, box, ShipEntity::isWild);
        wild.forEach(Entity::discard);
        int n = wild.size();
        src.sendSuccess(() -> Component.translatable("commands.shincolle.cleared", n), true);
        return n;
    }

    private ShinColleCommands() {}
}
