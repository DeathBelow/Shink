package com.deathbelow.shincolle.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** Emotion bubble over a ship's head: fades in, plays its frames, stays a moment, fades out. */
public class EmotionParticle extends SingleQuadParticle {
    private final SpriteSet sprites;
    private final int frames;
    private final int playTicks;

    EmotionParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, int frames) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.frames = frames;
        this.playTicks = frames * 2;
        this.lifetime = playTicks + 20;
        this.quadSize = 0.35F;
        this.gravity = 0F;
        this.hasPhysics = false;
        this.xd = this.yd = this.zd = 0;
        this.alpha = 0F;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        int frame = Math.min(this.age / 2, frames - 1);
        setSprite(sprites.get(frame, frames - 1));
        int left = this.lifetime - this.age;
        this.alpha = Math.min(1F, Math.min(this.age / 3F, left / 5F));
        this.y += 0.004;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return 0xF000F0; // full bright, like the original
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final int frames;

        public Provider(SpriteSet sprites, int frames) {
            this.sprites = sprites;
            this.frames = frames;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz, RandomSource random) {
            return new EmotionParticle(level, x, y, z, sprites, frames);
        }
    }
}
