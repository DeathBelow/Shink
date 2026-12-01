package com.deathbelow.shincolle.client;

import com.deathbelow.shincolle.ShinColle;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;

public final class ModModelLayers {
    public static final ModelLayerLocation AKATSUKI = layer("akatsuki");
    public static final ModelLayerLocation KONGOU = layer("kongou");
    public static final ModelLayerLocation DESTROYER_I = layer("destroyer_i");
    public static final ModelLayerLocation HIBIKI = layer("hibiki");
    public static final ModelLayerLocation IKAZUCHI = layer("ikazuchi");
    public static final ModelLayerLocation INAZUMA = layer("inazuma");
    public static final ModelLayerLocation DESTROYER_RO = layer("destroyer_ro");
    public static final ModelLayerLocation DESTROYER_HA = layer("destroyer_ha");
    public static final ModelLayerLocation DESTROYER_NI = layer("destroyer_ni");

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, name), "main");
    }

    private ModModelLayers() {}
}
