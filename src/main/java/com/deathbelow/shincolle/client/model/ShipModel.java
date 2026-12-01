package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Base for ship models. Parts are found by name anywhere in the converted tree. */
public abstract class ShipModel extends EntityModel<ShipRenderState> {
    private final Function<String, ModelPart> lookup;

    protected ShipModel(ModelPart root) {
        // Both sides of every face, like the original (1.12 rendered mobs with culling off);
        // some original parts are flat or open and look hollow otherwise.
        super(root, RenderTypes::entityCutout);
        this.lookup = root.createPartLookup();
    }

    protected ModelPart part(String name) {
        ModelPart p = lookup.apply(name);
        if (p == null) {
            throw new IllegalStateException("Model part not found: " + name);
        }
        return p;
    }

    /** Hide parts that the original model only showed in special states. */
    protected void hide(String... names) {
        for (String n : names) {
            part(n).visible = false;
        }
    }

    protected static void copyRotation(ModelPart from, ModelPart to) {
        to.xRot = from.xRot;
        to.yRot = from.yRot;
        to.zRot = from.zRot;
    }

    /** Original mod: GL scale(s) then translate(0, offsetY, 0), applied to the whole model. */
    protected void placeRoot(float scale, float offsetY) {
        root.xScale = root.yScale = root.zScale = scale;
        root.y = scale * offsetY * 16.0F;
    }
}
