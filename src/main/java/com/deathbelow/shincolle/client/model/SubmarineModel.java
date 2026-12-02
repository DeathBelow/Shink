package com.deathbelow.shincolle.client.model;

import net.minecraft.client.model.geom.ModelPart;

/** Submarines (original ModelSubmKa / ModelSubmRo500): generic humanoid poses; optional looks hidden. */
public class SubmarineModel extends HumanoidShipModel {
    public SubmarineModel(ModelPart root, float scale, float offsetY, String... hidden) {
        super(root, scale, offsetY, hidden);
    }
}
