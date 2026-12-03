package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Ship-girl models (Tabula-style humanoids with a separate "glow" face layer).
 * Shared look-at, walk, idle and sit poses; the original per-ship animations come later.
 */
public class HumanoidShipModel extends ShipModel {
    private final float scale;
    private final float offsetY;
    private final ModelPart body;
    protected final ModelPart head;
    private final ModelPart armLeft;
    private final ModelPart armRight;
    private final ModelPart legLeft;
    private final ModelPart legRight;
    private final ModelPart glowBody;
    private final ModelPart glowHead;
    private final ModelPart neck;
    private final ModelPart glowNeck;
    private final ModelPart face0, face4, mouth2;

    /**
     * @param scale       the original model's base render scale
     * @param offsetY     the original model's base Y offset
     * @param hiddenParts parts hidden by default (alternate faces, optional accessories)
     */
    public HumanoidShipModel(ModelPart root, float scale, float offsetY, String... hiddenParts) {
        super(root);
        this.scale = scale;
        this.offsetY = offsetY;
        this.body = part("body_main");
        this.head = part("head");
        this.armLeft = part("arm_left01");
        this.armRight = part("arm_right01");
        this.legLeft = part("leg_left01");
        this.legRight = part("leg_right01");
        this.glowBody = part("glow_body_main");
        this.glowHead = part("glow_head");
        ModelPart n = null, gn = null;
        try { n = part("neck"); gn = part("glow_neck"); } catch (IllegalStateException ignored) { }
        this.neck = n;
        this.glowNeck = gn;

        // Default expression: face 0, no mouth/blush overlays.
        hide("face1", "face2", "face3", "face4", "mouth0", "mouth1", "mouth2", "flush0", "flush1");
        hide(hiddenParts);
        face0 = part("face0");
        face4 = part("face4");
        mouth2 = part("mouth2");
    }

    /**
     * Out of fuel: the original's exhausted pose (lying face down, arms stretched out).
     * Returns the extra downward offset like {@link #sitPose}. Generic fallback; ships override with their original pose.
     */
    protected float exhaustedPose(ShipRenderState state) {
        if (deadFn != null) {
            deadFn.accept(this);
            return deadOffset;
        }
        body.xRot = 1.4F;
        rot(armLeft, -2.8F, 0F, 0.7F);
        rot(armRight, -2.8F, 0F, -0.7F);
        legLeft.xRot = 0.1F;
        legRight.xRot = 0.1F;
        return 1.0F;
    }

    /**
     * Pose the model for sitting; returns the original's extra downward offset (blocks, pre-scale).
     * Generic fallback; ships with an original sit pose override this.
     */
    protected float sitPose(ShipRenderState state) {
        if (sitFn != null) {
            sitFn.accept(this);
            return sitOffset;
        }
        legLeft.xRot = -1.45F;
        legRight.xRot = -1.45F;
        legLeft.yRot = -0.15F;
        legRight.yRot = 0.15F;
        return 0.8F;
    }

    /**
     * Base animation every frame (the original's "normal pose"); the sit pose is applied on top.
     * Generic fallback: simple walk swing and breathing. Ships with an original pose override this.
     */
    protected void idleAndWalk(ShipRenderState state) {
        float pos = state.walkAnimationPos;
        float speed = Math.min(state.walkAnimationSpeed, 1.0F);
        float swing = Mth.cos(pos * 0.6662F) * 1.2F * speed;
        legLeft.xRot += swing;
        legRight.xRot -= swing;
        armLeft.xRot -= swing * 0.6F;
        armRight.xRot += swing * 0.6F;
        float breathe = Mth.cos(state.ageInTicks * 0.08F) * 0.02F;
        armLeft.zRot -= breathe;
        armRight.zRot += breathe;
    }

    // ------------------------------------------------------------------ ported poses (tools/convert_pose.py)

    private java.util.function.Consumer<HumanoidShipModel> sitFn, deadFn;
    private float sitOffset, deadOffset;
    private final java.util.Map<String, ModelPart> named = new java.util.HashMap<>();

    /** Use the original model's sit and out-of-fuel poses (see {@link Poses}); each returns its ground offset. */
    public HumanoidShipModel poses(java.util.function.Consumer<HumanoidShipModel> sit, float sitOff,
                                   java.util.function.Consumer<HumanoidShipModel> dead, float deadOff) {
        this.sitFn = sit;
        this.sitOffset = sitOff;
        this.deadFn = dead;
        this.deadOffset = deadOff;
        return this;
    }

    /** Named part, or null when this model doesn't have it (the original had a few extra bits). */
    private ModelPart named(String name) {
        return named.computeIfAbsent(name, n -> {
            try { return part(n); } catch (IllegalStateException e) { return null; }
        });
    }

    public void rotSet(String name, char axis, float v) {
        ModelPart p = named(name);
        if (p == null) return;
        switch (axis) { case 'x' -> p.xRot = v; case 'y' -> p.yRot = v; default -> p.zRot = v; }
    }

    public void rotAdd(String name, char axis, float v) {
        ModelPart p = named(name);
        if (p == null) return;
        switch (axis) { case 'x' -> p.xRot += v; case 'y' -> p.yRot += v; default -> p.zRot += v; }
    }

    public void rotMul(String name, char axis, float v) {
        ModelPart p = named(name);
        if (p == null) return;
        switch (axis) { case 'x' -> p.xRot *= v; case 'y' -> p.yRot *= v; default -> p.zRot *= v; }
    }

    /** Original offsetX/Y/Z = v (blocks, on top of the pivot). */
    public void offSet(String name, char axis, float v) {
        ModelPart p = named(name);
        if (p == null) return;
        net.minecraft.client.model.geom.PartPose init = p.getInitialPose();
        switch (axis) {
            case 'x' -> p.x = init.x() + v * 16.0F;
            case 'y' -> p.y = init.y() + v * 16.0F;
            default -> p.z = init.z() + v * 16.0F;
        }
    }

    public void offAdd(String name, char axis, float v) {
        ModelPart p = named(name);
        if (p == null) return;
        switch (axis) { case 'x' -> p.x += v * 16.0F; case 'y' -> p.y += v * 16.0F; default -> p.z += v * 16.0F; }
    }

    /** Old ModelRenderer.offsetX/Y/Z were in blocks; modern parts use pixels. */
    protected static void offset(ModelPart p, float x, float y, float z) {
        p.x += x * 16.0F;
        p.y += y * 16.0F;
        p.z += z * 16.0F;
    }

    protected static void rot(ModelPart p, float x, float y, float z) {
        p.xRot = x;
        p.yRot = y;
        p.zRot = z;
    }

    @Override
    public void setupAnim(ShipRenderState state) {
        super.setupAnim(state); // reset to default pose
        placeRoot(scale, offsetY);

        // Original "hungry" face while exhausted: closed eyes (face 4) and mouth 2.
        face0.visible = !state.noFuel;
        face4.visible = state.noFuel;
        mouth2.visible = state.noFuel;

        if (state.noFuel) {
            root.y += scale * exhaustedPose(state) * 16.0F;
        } else {
            head.yRot += state.yRot * Mth.DEG_TO_RAD;
            head.xRot += state.xRot * Mth.DEG_TO_RAD;
            idleAndWalk(state);
        }
        if (state.sitting && !state.noFuel) {
            // The original applied its sit offset after scaling, in blocks.
            root.y += scale * sitPose(state) * 16.0F;
        }

        if (state.onWater && !state.noFuel) {
            // Original: floating on the water bobs a little (translate cos(age*0.08)*0.05 + 0.025, after scaling).
            root.y += scale * (Mth.cos(state.ageInTicks * 0.08F) * 0.05F + 0.025F) * 16.0F;
        }

        // Face layer follows body/neck/head.
        copyRotation(body, glowBody);
        if (neck != null && glowNeck != null) {
            copyRotation(neck, glowNeck);
        }
        copyRotation(head, glowHead);
    }
}
