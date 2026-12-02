package com.deathbelow.shincolle;

import com.deathbelow.shincolle.block.ModBlocks;
import com.deathbelow.shincolle.entity.ModEntities;
import com.deathbelow.shincolle.menu.ModMenus;
import com.deathbelow.shincolle.network.RenameShipPayload;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(ShinColle.MOD_ID)
public final class ShinColle {
    public static final String MOD_ID = "shincolle";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ShinColle(IEventBus modBus, ModContainer container) {
        ModSounds.SOUNDS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        modBus.addListener(ModEntities::onAttributes);
        modBus.addListener(ModEntities::onSpawnPlacements);
        modBus.addListener(RenameShipPayload::register);
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModMenus.MENUS.register(modBus);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SYNCED, ShinColleConfig.SPEC);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ShinColleCommands::register);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Timekeeping::onPlayerTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MobGrudge::onDrops);
        LOGGER.info("ShinColle Rewrite loaded");
    }
}
