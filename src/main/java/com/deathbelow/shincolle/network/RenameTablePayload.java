package com.deathbelow.shincolle.network;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.block.OpsTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: name an Operations Table's work area. */
public record RenameTablePayload(BlockPos pos, String name) implements CustomPacketPayload {
    public static final Type<RenameTablePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "rename_table"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RenameTablePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RenameTablePayload::pos,
            ByteBufCodecs.STRING_UTF8, RenameTablePayload::name,
            RenameTablePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, RenameTablePayload::handle);
    }

    private static void handle(RenameTablePayload msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            Player player = ctx.player();
            if (player.level().getBlockEntity(msg.pos()) instanceof OpsTableBlockEntity t && player.getUUID().equals(t.getOwner())
                    && player.distanceToSqr(msg.pos().getX() + 0.5, msg.pos().getY() + 0.5, msg.pos().getZ() + 0.5) < 64.0) {
                t.setName(msg.name().strip());
            }
        });
    }
}
