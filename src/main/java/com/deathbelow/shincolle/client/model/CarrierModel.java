package com.deathbelow.shincolle.client.model;

import net.minecraft.client.model.geom.ModelPart;

/**
 * Akagi and Kaga (original ModelCarrierAkagi / ModelCarrierKaga). Generic humanoid poses for now;
 * the fox ears and tail (an optional look in the original) are hidden.
 */
public class CarrierModel extends HumanoidShipModel {
    public CarrierModel(ModelPart root) {
        super(root, 0.46F, 1.81F, "ear01", "ear02", "tail01");
    }
}
