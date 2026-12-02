package com.deathbelow.shincolle;

import com.deathbelow.shincolle.entity.ShipEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Timekeeping (original): when the in-game hour changes, one of your ships near you says the hour.
 * The original played it from every ship on every tick of a matching hour, so with the day cycle stopped the voices
 * piled up endlessly. Here it's one ship per player, once per hour change, and only when time has actually moved on.
 */
public final class Timekeeping {
    private record Last(int hour, long dayTime) {}

    private static final Map<UUID, Last> LAST = new HashMap<>();

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0
                || !ShinColleConfig.get(ShinColleConfig.TIMEKEEPING)) {
            return;
        }
        ServerLevel level = player.level();
        long dayTime = level.getDefaultClockTime();
        int hour = (int) ((dayTime / 1000 + 6) % 24); // day time 0 is 6:00
        Last last = LAST.get(player.getUUID());
        LAST.put(player.getUUID(), new Last(hour, dayTime));
        if (last == null || last.hour() == hour || last.dayTime() == dayTime) {
            return; // first look, same hour, or time stands still
        }
        ShipEntity speaker = null;
        for (ShipEntity s : level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(16),
                s -> s.isAlive() && s.isOwnedBy(player) && s.hasFuel() && s.stats().voiced())) {
            // A married ship gets to speak first, otherwise the closest.
            if (speaker == null || (s.isMarried() && !speaker.isMarried())
                    || (s.isMarried() == speaker.isMarried() && s.distanceToSqr(player) < speaker.distanceToSqr(player))) {
                speaker = s;
            }
        }
        if (speaker != null) {
            level.playSound(null, speaker.getX(), speaker.getY(), speaker.getZ(), ModSounds.TIME[hour].get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            speaker.emote(ModParticles.NOTE, true);
        }
    }

    private Timekeeping() {}
}
