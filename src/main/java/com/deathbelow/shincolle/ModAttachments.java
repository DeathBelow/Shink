package com.deathbelow.shincolle;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Data kept on players. */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ShinColle.MOD_ID);

    /** Mob types (registry ids) your ships leave alone unless attacked, set with the Target Wrench. */
    public static final Supplier<AttachmentType<List<String>>> IGNORED_TARGETS = ATTACHMENTS.register("ignored_targets",
            () -> AttachmentType.<List<String>>builder(() -> List.of())
                    .serialize(Codec.STRING.listOf().fieldOf("types"))
                    .copyOnDeath()
                    .build());

    /** How many ships this player has married (Marriage Ring powers grow with it). */
    public static final Supplier<AttachmentType<Integer>> MARRIAGES = ATTACHMENTS.register("marriages",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("count")).copyOnDeath().build());

    private ModAttachments() {}
}
