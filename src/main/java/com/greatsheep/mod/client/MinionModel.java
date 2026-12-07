package com.greatsheep.mod.client;

import com.greatsheep.mod.GreatSheepMod;
import com.greatsheep.mod.entity.SpiritMinionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

import static com.greatsheep.mod.client.ModelUtil.*;

/** Cloaked ram-skull spirit with lantern and scythe tail. */
public class MinionModel extends EntityModel<SpiritMinionEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(GreatSheepMod.id("spirit_minion"), "main");
    private final ModelPart root, head, armL, armR, legL, legR, tail1, tail2, tail3, lantern;
    private final ModelPart[] hem = new ModelPart[8];

    public MinionModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        armL = body.getChild("armL");
        armR = body.getChild("armR");
        lantern = armL.getChild("lantern");
        legL = root.getChild("legL");
        legR = root.getChild("legR");
        tail1 = body.getChild("tail1");
        tail2 = tail1.getChild("tail2");
        tail3 = tail2.getChild("tail3");
        for (int i = 0; i < 8; i++) hem[i] = body.getChild("hem" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        PartDefinition body = r.addOrReplaceChild("body",
                box(0, 0, -7.5F, -6, -4.5F, 15, 14, 9).texOffs(0, 40).addBox(-5, -12, -3.5F, 10, 7, 7)
                        .texOffs(0, 70).addBox(-6.5F, 8, -4, 13, 12, 8),
                PartPose.offset(0, 10, 0));
        for (int i = 0; i < 8; i++) {
            float x = -6 + i * 1.7F;
            body.addOrReplaceChild("hem" + i, box(0, 0, 0, 0, -0.5F, 1.8F, 5 + (i % 3) * 1.5F, 1),
                    PartPose.offset(x, 19.5F, i % 2 == 0 ? -3.5F : 3.5F));
        }
        PartDefinition head = body.addOrReplaceChild("head",
                bone(-3, -8, -4, 6, 8, 7).texOffs(BONE_U, BONE_V + 20).addBox(-2, -3.5F, -8, 4, 4, 4),
                PartPose.offset(0, -11, 0));
        head.addOrReplaceChild("teeth", dark(-1.8F, 0.2F, -7.6F, 3.6F, 1.4F, 3.6F), PartPose.ZERO);
        head.addOrReplaceChild("eyeL", eye(0.6F, -5.5F, -4.3F, 2, 1.4F), PartPose.rotation(0, 0, 0.3F));
        head.addOrReplaceChild("eyeR", eye(-2.6F, -5.5F, -4.3F, 2, 1.4F), PartPose.rotation(0, 0, -0.3F));
        // big C-shaped ram horns, sweeping out and up
        horn(head, "hornL", 3, -6, 0, 1, 6, 3.2F, 5, -0.32F, 0.1F);
        horn(head, "hornR", -3, -6, 0, -1, 6, 3.2F, 5, -0.32F, 0.1F);
        PartDefinition armL = body.addOrReplaceChild("armL", box(0, 100, -1.2F, -1, -1.2F, 2.4F, 14, 2.4F), PartPose.offsetAndRotation(7.5F, -8, 0, 0.1F, 0, -0.1F));
        armL.addOrReplaceChild("hand", dark(-1.5F, 13, -1.5F, 3, 2.5F, 3), PartPose.ZERO);
        PartDefinition lantern = armL.addOrReplaceChild("lantern", dark(-2, 0, -2, 4, 7, 4), PartPose.offset(0, 17, 0));
        lantern.addOrReplaceChild("flame", glow(-1.2F, 1.5F, -1.2F, 2.4F, 4, 2.4F), PartPose.ZERO);
        lantern.addOrReplaceChild("chain", dark(-0.3F, -4, -0.3F, 0.6F, 4, 0.6F), PartPose.ZERO);
        body.addOrReplaceChild("armR", box(0, 100, -1.2F, -1, -1.2F, 2.4F, 14, 2.4F), PartPose.offsetAndRotation(-7.5F, -8, 0, 0.1F, 0, 0.1F));
        // long tail ending in a scythe
        PartDefinition t1 = body.addOrReplaceChild("tail1", bone(-1, -1, 0, 2, 2, 9), PartPose.offsetAndRotation(0, 14, 4, 0.5F, 0, 0));
        PartDefinition t2 = t1.addOrReplaceChild("tail2", bone(-0.9F, -0.9F, 0, 1.8F, 1.8F, 9), PartPose.offsetAndRotation(0, 0, 9, -0.6F, 0, 0));
        PartDefinition t3 = t2.addOrReplaceChild("tail3", bone(-0.8F, -0.8F, 0, 1.6F, 1.6F, 9), PartPose.offsetAndRotation(0, 0, 9, -0.7F, 0, 0));
        t3.addOrReplaceChild("scythe", bone(-0.5F, -6, 0, 1, 7, 2.2F), PartPose.offsetAndRotation(0, 0, 8, 0.2F, 0, 0));
        t3.addOrReplaceChild("scythe2", bone(-0.4F, -7, -3.5F, 0.8F, 1.6F, 4), PartPose.offsetAndRotation(0, 0, 8, 0.2F, 0, 0));
        r.addOrReplaceChild("legL", box(0, 130, -1, 0, -1, 2, 9, 2).texOffs(DARK_U, DARK_V).addBox(-1.5F, 8, -2.5F, 3, 1.4F, 4), PartPose.offset(2.5F, 14, 0));
        r.addOrReplaceChild("legR", box(0, 130, -1, 0, -1, 2, 9, 2).texOffs(DARK_U, DARK_V).addBox(-1.5F, 8, -2.5F, 3, 1.4F, 4), PartPose.offset(-2.5F, 14, 0));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(SpiritMinionEntity e, float ls, float lsa, float age, float yaw, float pitch) {
        root.y = Mth.sin(age * 0.12F) * 1.6F - 1.5F;
        head.yRot = (float) Math.toRadians(Mth.clamp(yaw, -50, 50));
        head.xRot = (float) Math.toRadians(Mth.clamp(pitch, -30, 30)) * 0.6F;
        float sway = Mth.sin(age * 0.1F);
        legL.xRot = 0.35F + Mth.sin(age * 0.12F) * 0.2F;
        legR.xRot = 0.35F - Mth.sin(age * 0.12F) * 0.2F;
        armL.xRot = 0.1F + sway * 0.05F + (e.isAggressive() ? -0.9F : 0);
        armR.xRot = 0.1F - sway * 0.05F + (e.isAggressive() ? -1.2F : 0);
        lantern.xRot = -armL.xRot * 0.7F + sway * 0.12F;
        lantern.zRot = sway * 0.15F;
        tail1.xRot = 0.5F + sway * 0.1F;
        tail2.xRot = -0.6F + Mth.sin(age * 0.1F - 0.8F) * 0.2F;
        tail3.xRot = -0.7F + Mth.sin(age * 0.1F - 1.6F) * 0.25F;
        tail1.yRot = Mth.sin(age * 0.07F) * 0.25F;
        for (int i = 0; i < 8; i++) hem[i].xRot = Mth.sin(age * 0.15F + i) * 0.15F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, vc, light, overlay, r, g, b, a);
    }
}
