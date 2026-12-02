package com.deathbelow.shincolle.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Guide Book (guide) and Radar (radar + ship list): right-click to open. */
public class AdmiralItem extends Item {
    private final int tabs, start;

    public AdmiralItem(Properties properties, int tabs, int start) {
        super(properties);
        this.tabs = tabs;
        this.start = start;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            com.deathbelow.shincolle.client.screen.AdmiralScreen.open(tabs, start);
        }
        return InteractionResult.SUCCESS;
    }
}
