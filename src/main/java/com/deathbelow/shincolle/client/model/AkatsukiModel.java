package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.ShinColle;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Akatsuki's model: shapes come from {@link AkatsukiModelLayer}, poses are set here. */
public class AkatsukiModel extends EntityModel<LivingEntityRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "akatsuki"), "main");

    // Original mod drew friendly ships at 0.4x scale, shifted down by 2.28 (scaled units).
    private static final float SCALE = 0.4F;
    private static final float OFFSET_Y = 2.28F;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart armLeft;
    private final ModelPart armRight;
    private final ModelPart legLeft;
    private final ModelPart legRight;
    private final ModelPart glowBody;
    private final ModelPart glowHead;

    public AkatsukiModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body_main");
        this.head = body.getChild("head");
        this.armLeft = body.getChild("arm_left01");
        this.armRight = body.getChild("arm_right01");
        ModelPart butt = body.getChild("butt");
        this.legLeft = butt.getChild("leg_left01");
        this.legRight = butt.getChild("leg_right01");
        this.glowBody = root.getChild("glow_body_main");
        this.glowHead = glowBody.getChild("glow_head");

        // Default expression: show face 0 only.
        for (String part : new String[] {"face1", "face2", "face3", "face4", "mouth0", "mouth1", "mouth2", "flush0", "flush1"}) {
            glowHead.getChild(part).visible = false;
        }
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state); // resets every part to its default pose

        root.xScale = root.yScale = root.zScale = SCALE;
        root.y = SCALE * OFFSET_Y * 16.0F;

        // Look direction
        head.yRot += state.yRot * Mth.DEG_TO_RAD;
        head.xRot += state.xRot * Mth.DEG_TO_RAD;

        // Simple walk cycle
        float pos = state.walkAnimationPos;
        float speed = Math.min(state.walkAnimationSpeed, 1.0F);
        float swing = Mth.cos(pos * 0.6662F) * 1.2F * speed;
        legLeft.xRot += swing;
        legRight.xRot -= swing;
        armLeft.xRot -= swing * 0.6F;
        armRight.xRot += swing * 0.6F;

        // Idle breathing
        float breathe = Mth.cos(state.ageInTicks * 0.08F) * 0.02F;
        armLeft.zRot -= breathe;
        armRight.zRot += breathe;

        // Face follows the head
        glowBody.xRot = body.xRot;
        glowBody.yRot = body.yRot;
        glowBody.zRot = body.zRot;
        glowHead.xRot = head.xRot;
        glowHead.yRot = head.yRot;
        glowHead.zRot = head.zRot;
        // Face sits exactly on the head's front; nudge it forward so it doesn't z-fight.
        glowHead.z -= 0.15F;
    }
}
