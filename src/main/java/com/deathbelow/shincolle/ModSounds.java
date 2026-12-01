package com.deathbelow.shincolle;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sound events. The sound files themselves are the original ShinColle ones (see sounds.json). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ShinColle.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> FIRE_LIGHT = register("ship.fire_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRE_HEAVY = register("ship.fire_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPLODE = register("ship.explode");
    public static final DeferredHolder<SoundEvent, SoundEvent> IDLE = register("ship.idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = register("ship.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = register("ship.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEVEL_UP = register("ship.level_up");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, name)));
    }

    private ModSounds() {}
}
