package com.deathbelow.shincolle.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** The original ModelAbyssMissile (heavy shell / bomb / torpedo), centred on the shell. Nose points to -Z. */
public class MissileModel extends EntityModel<EntityRenderState> {
    public MissileModel(ModelPart root) {
        super(root, RenderTypes::entityCutout);
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.0F, -2.0F, -5.5F, 4.0F, 4.0F, 11.0F), PartPose.ZERO);
        body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(0.0F, 0.0F, 0.0F, 3.0F, 3.0F, 1.0F), PartPose.offset(-1.5F, -1.5F, -6.5F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 4)
                .addBox(0.0F, 0.0F, 0.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(-1.0F, -1.0F, 5.5F));
        body.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(0, 20)
                .addBox(0.0F, 0.0F, 0.0F, 1.0F, 5.0F, 4.0F), PartPose.offset(-0.5F, -2.5F, 5.5F));
        body.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(0, 15)
                .addBox(0.0F, 0.0F, 0.0F, 5.0F, 1.0F, 4.0F), PartPose.offset(-2.5F, -0.5F, 5.5F));
        return LayerDefinition.create(mesh, 32, 32);
    }
}
