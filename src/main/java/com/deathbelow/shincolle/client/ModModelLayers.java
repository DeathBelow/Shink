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
    public static final ModelLayerLocation ABYSS_MISSILE = layer("abyss_missile");
    public static final ModelLayerLocation KIRISHIMA = layer("kirishima");
    public static final ModelLayerLocation CARRIER_WO = layer("carrier_wo");
    public static final ModelLayerLocation CARRIER_AKAGI = layer("carrier_akagi");
    public static final ModelLayerLocation CARRIER_KAGA = layer("carrier_kaga");
    public static final ModelLayerLocation SUBMARINE_KA = layer("submarine_ka");
    public static final ModelLayerLocation SUBMARINE_RO500 = layer("submarine_ro500");
    public static final ModelLayerLocation AIRCRAFT_ABYSS = layer("aircraft_abyss");
    public static final ModelLayerLocation AIRCRAFT_TAKOYAKI = layer("aircraft_takoyaki");
    public static final ModelLayerLocation AIRCRAFT_ZERO = layer("aircraft_zero");
    public static final ModelLayerLocation AIRCRAFT_T = layer("aircraft_t");

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, name), "main");
    }

    private ModModelLayers() {}
}
