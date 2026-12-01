package com.deathbelow.shincolle.network;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.entity.ShipEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: rename one of your ships from her screen (empty = remove the name). */
public record RenameShipPayload(int entityId, String name) implements CustomPacketPayload {
    public static final int MAX_LENGTH = 32;
    public static final Type<RenameShipPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "rename_ship"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RenameShipPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RenameShipPayload::entityId,
            ByteBufCodecs.STRING_UTF8, RenameShipPayload::name,
            RenameShipPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, RenameShipPayload::handle);
    }

    private static void handle(RenameShipPayload msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            Player player = ctx.player();
            if (player.level().getEntity(msg.entityId()) instanceof ShipEntity ship
                    && ship.isOwnedBy(player) && player.distanceToSqr(ship) < 64.0) {
                String name = msg.name().strip();
                if (name.length() > MAX_LENGTH) {
                    name = name.substring(0, MAX_LENGTH);
                }
                ship.setCustomName(name.isEmpty() ? null : Component.literal(name));
            }
        });
    }
}
