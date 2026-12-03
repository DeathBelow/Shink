package com.deathbelow.shincolle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;

/**
 * What the admiral remembers about one of their ships, even when she's far away or in an unloaded area:
 * her last known place and state. Kept on the player (see {@link ModAttachments#SHIPS}).
 *
 * @param status "" active, "sunk" (her Shipwreck lies there), "capsule" (packed in a Ship Capsule)
 * @param seen   game time of the last update
 */
public record ShipRecord(String name, String type, int level, int hp, int maxHp, int x, int y, int z, String dim,
                         long seen, String status, String fleet, int supply) {
    /** Supply flags, 2 bits each (0 fine, 1 low, 2 out): ammo, heavy ammo, grudge, mood (see ShipEntity#getSupplyFlags). */
    public static int flag(int supply, int slot) {
        return (supply >> (slot * 2)) & 3;
    }

    public static final Codec<ShipRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(ShipRecord::name),
            Codec.STRING.fieldOf("type").forGetter(ShipRecord::type),
            Codec.INT.fieldOf("level").forGetter(ShipRecord::level),
            Codec.INT.fieldOf("hp").forGetter(ShipRecord::hp),
            Codec.INT.fieldOf("maxHp").forGetter(ShipRecord::maxHp),
            Codec.INT.fieldOf("x").forGetter(ShipRecord::x),
            Codec.INT.fieldOf("y").forGetter(ShipRecord::y),
            Codec.INT.fieldOf("z").forGetter(ShipRecord::z),
            Codec.STRING.fieldOf("dim").forGetter(ShipRecord::dim),
            Codec.LONG.fieldOf("seen").forGetter(ShipRecord::seen),
            Codec.STRING.fieldOf("status").forGetter(ShipRecord::status),
            Codec.STRING.fieldOf("fleet").forGetter(ShipRecord::fleet),
            Codec.INT.optionalFieldOf("supply", 0).forGetter(ShipRecord::supply)
    ).apply(i, ShipRecord::new));

    /** Ship UUID -> record. */
    public static final Codec<Map<String, ShipRecord>> MAP_CODEC = Codec.unboundedMap(Codec.STRING, CODEC);
}
