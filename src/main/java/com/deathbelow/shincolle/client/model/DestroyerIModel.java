package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Destroyer I-class. Poses follow the original ModelDestroyerI (the model faces +X, so legs swing on Z). */
public class DestroyerIModel extends ShipModel {
    private final ModelPart back, neck, head, jaw, legLeft, legLeftEnd, legRight, legRightEnd, tail, tailEnd;
    private final ModelPart glowBack, glowNeck, glowHead;

    public DestroyerIModel(ModelPart root) {
        super(root);
        back = part("pback");
        neck = part("pneck");
        head = part("phead");
        jaw = part("pjaw_bottom");
        legLeft = part("pleg_left");
        legLeftEnd = part("pleg_left_end");
        legRight = part("pleg_right");
        legRightEnd = part("pleg_right_end");
        tail = part("ptail");
        tailEnd = part("ptail_end");
        glowBack = part("glow_pback");
        glowNeck = part("glow_pneck");
        glowHead = part("glow_phead");
        // Alternate eye expressions and the "Kisaragi" cosplay accessory are off by default.
        hide("peye_light_l1", "peye_light_r1", "peye_light_l2", "peye_light_r2",
             "pkisaragi00", "pkisaragi01", "pkisaragi02", "pkisaragi03");
    }

    @Override
    public void setupAnim(ShipRenderState state) {
        super.setupAnim(state);
        float wave = Mth.cos(state.ageInTicks * 0.125F);

        // Original: scale(0.45, 0.4, 0.4) then rotate 90 deg around Y (model was built facing sideways).
        root.xScale = 0.4F;
        root.yScale = 0.4F;
        root.zScale = 0.45F;
        root.yRot = Mth.HALF_PI;

        // Look at things (original used yaw/pitch * 0.006 rad per degree... kept as-is).
        float yaw = state.yRot;
        float pitch = state.xRot;
        neck.yRot = yaw * 0.006F;
        neck.zRot = pitch * 0.006F + 0.2F;
        head.yRot = yaw * 0.006F;
        head.zRot = pitch * 0.006F + wave * 0.15F + 0.2F;
        tail.yRot = yaw * -0.006F;

        if (state.noFuel) {
            // Original motionStopPos: out of fuel, bow up, sinking. Rests on the ground, sunk in a little.
            root.y = 3.6F;
            back.zRot = 1.4835F;
            neck.yRot = 0F;
            neck.zRot = 0.2F;
            head.yRot = 0F;
            head.zRot = 0.2F;
            tail.yRot = 0F;
            legLeft.xRot = -1.0472F;
            legLeft.zRot = 0F;
            legLeftEnd.zRot = -1.4F;
            legRight.xRot = 0.087F;
            legRight.zRot = -0.7854F;
            legRightEnd.zRot = -1.4F;
            tail.zRot = 0.2F;
            tailEnd.zRot = 0.3F;
            jaw.zRot = -0.3F;
        } else if (state.sitting) {
            root.y = 14.68F; // lowest point on the ground (tools/lowest_point.py)
            back.zRot = -0.8F;
            neck.zRot = -0.3F;
            legRight.zRot = -0.8F;
            legLeft.zRot = -0.8F;
            legRightEnd.zRot = -1.4F;
            legLeftEnd.zRot = -1.4F;
            tail.zRot = 0.4F;
            tailEnd.zRot = wave * 0.2F + 0.4F;
            jaw.zRot = wave * 0.05F - 0.3F;
            head.zRot = wave * 0.02F + 0.4F;
        } else {
            root.y = 14.3F; // lowest point on the ground (tools/lowest_point.py)
            float f = state.walkAnimationPos;
            float f1 = Math.min(state.walkAnimationSpeed, 1.0F);
            legRight.zRot = Mth.cos(f * 0.6662F) * 1.4F * f1 - 0.6F;
            legLeft.zRot = Mth.cos(f * 0.6662F + Mth.PI) * 1.4F * f1 - 0.6F;
            legRightEnd.zRot = Mth.sin(f * 0.6662F) * f1 - 0.4F;
            legLeftEnd.zRot = Mth.sin(f * 0.6662F + Mth.PI) * f1 - 0.4F;
            tail.zRot = wave * 0.2F;
            tailEnd.zRot = wave * 0.3F;
            jaw.zRot = wave * 0.2F - 0.3F;
            back.zRot = -0.31F;
        }

        copyRotation(back, glowBack);
        copyRotation(neck, glowNeck);
        copyRotation(head, glowHead);
    }
}
