package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Destroyer Ha-class: poses from the original ModelDestroyerHa. */
public class DestroyerHaModel extends AbyssalModel {
    private final ModelPart headD01, tailBack, tailEnd1, legRF, legLF, legRE, legLE;

    public DestroyerHaModel(ModelPart root) {
        super(root, 0.45F, new String[][] {{"face00"}, {"face01"}, {"face02"}});
        headD01 = part("head_d01");
        tailBack = part("tail_back");
        tailEnd1 = part("tail_end1");
        legRF = part("leg_right_front");
        legLF = part("leg_left_front");
        legRE = part("leg_right_end");
        legLE = part("leg_left_end");
    }

    @Override
    protected float normalPose(ShipRenderState s, float wave) {
        back.xRot = -0.1F;
        neck.xRot = -0.15F;
        head.xRot = -0.2F;
        headD01.xRot = wave * 0.05F - 0.05F;
        tailBack.xRot = wave * 0.05F + 0.1745F;
        tailEnd1.xRot = wave * 0.1F + 0.2618F;
        if (s.xRot != 0 || s.yRot != 0) {
            watch(s);
            tailBack.yRot = s.yRot * -0.005F;
            tailEnd1.yRot = s.yRot * -0.005F;
        }
        float f = s.walkAnimationPos, f1 = Math.min(s.walkAnimationSpeed, 1.0F);
        float a1 = Mth.cos(f * 0.6662F) * 0.5F * f1;
        float a2 = Mth.sin(f * 0.6662F) * 0.5F * f1;
        legRF.xRot = a1 - 0.5F;
        legLF.xRot = -a1 - 0.5F;
        legRE.xRot = a2 + 1F;
        legLE.xRot = -a2 + 1F;
        return 16.3F;
    }

    @Override
    protected float sitPose(ShipRenderState s, float wave) {
        back.xRot = 0F;
        back.zRot = -1.5708F; // lying on its side
        neck.xRot = 0.1745F;
        head.xRot = 0.1745F;
        headD01.xRot = 0.1745F;
        legRF.xRot = 0F;
        legLF.xRot = 0.5F;
        legRE.xRot = 1.7F;
        legLE.xRot = 1.5F;
        tailBack.xRot = -0.7F;
        tailEnd1.xRot = -0.5F;
        return 26.25F;
    }

    @Override
    protected float stopPose(ShipRenderState s, float wave) {
        back.xRot = 0F;
        back.zRot = -1.66F;
        neck.xRot = 0.1745F;
        head.xRot = 0.1745F;
        headD01.xRot = 0.1745F;
        tailBack.xRot = 0.4F;
        tailEnd1.xRot = 0.4F;
        legLF.xRot = 0.35F;
        legLF.zRot = 0.52F;
        legLE.xRot = 0F;
        legLE.zRot = 0.52F;
        legRF.xRot = -0.2F;
        legRF.zRot = 0.087F;
        legRE.xRot = 0.52F;
        return 26.85F;
    }
}
