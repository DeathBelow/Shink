package com.deathbelow.shincolle.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Floating combat text ("Critical!", "Dodge!", "Double Hit!"...) like the original's text particles:
 * a small text display that rises above the entity for a second and disappears. Never saved.
 */
public class CombatText extends Display.TextDisplay {
    public record Kind(String key, String color) {}

    public static final Kind CRIT = new Kind("combat.shincolle.crit", "gold");
    public static final Kind DODGE = new Kind("combat.shincolle.dodge", "aqua");
    public static final Kind MISS = new Kind("combat.shincolle.miss", "gray");
    public static final Kind DOUBLE = new Kind("combat.shincolle.double", "yellow");
    public static final Kind TRIPLE = new Kind("combat.shincolle.triple", "light_purple");

    private static final int LIFE = 24;
    private int life;

    public CombatText(EntityType<? extends CombatText> type, Level level) {
        super(type, level);
    }

    public static void show(ServerLevel level, Entity over, Kind kind) {
        CombatText t = new CombatText(ModEntities.COMBAT_TEXT.get(), level);
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        t.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        CompoundTag text = new CompoundTag();
        text.putString("translate", kind.key());
        text.putString("color", kind.color());
        text.putBoolean("bold", true);
        tag.put("text", text);
        tag.put("billboard", StringTag.valueOf("center"));
        tag.putInt("background", 0);
        tag.putBoolean("shadow", true);
        tag.putBoolean("see_through", true);
        t.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        double side = (level.getRandom().nextDouble() - 0.5) * over.getBbWidth();
        t.setPos(over.getX() + side, over.getY() + over.getBbHeight() + 0.3, over.getZ() + side);
        level.addFreshEntity(t);
    }

    @Override
    public void tick() {
        super.tick();
        this.setPos(getX(), getY() + 0.035, getZ());
        if (!level().isClientSide() && ++life > LIFE) {
            this.discard();
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
