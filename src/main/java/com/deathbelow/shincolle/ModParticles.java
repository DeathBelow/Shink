package com.deathbelow.shincolle;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The original's emotion bubbles (ParticleEmotion): heart, sweat, ?, !, ..., anger, note, tears. */
public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ShinColle.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HEART = emotion("heart");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SWEAT = emotion("sweat");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> QUESTION = emotion("question");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EXCLAIM = emotion("exclaim");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DOTS = emotion("dots");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ANGER = emotion("anger");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NOTE = emotion("note");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CRY = emotion("cry");

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> emotion(String name) {
        return PARTICLES.register("emotion_" + name, () -> new SimpleParticleType(true));
    }

    private ModParticles() {}
}
