package com.greatsheep.mod.client;

import com.greatsheep.mod.GreatSheepMod;
import com.greatsheep.mod.entity.SpiritMinionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class MinionRenderer extends MobRenderer<SpiritMinionEntity, MinionModel> {
    private static final ResourceLocation TEX = GreatSheepMod.id("textures/entity/minion.png");
    private static final ResourceLocation GLOW = GreatSheepMod.id("textures/entity/minion_glow.png");

    public MinionRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MinionModel(ctx.bakeLayer(MinionModel.LAYER)), 0.5F);
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buf, int light, SpiritMinionEntity e, float ls, float lsa,
                               float partial, float age, float yaw, float pitch) {
                VertexConsumer vc = buf.getBuffer(RenderType.eyes(GLOW));
                getParentModel().renderToBuffer(pose, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        });
    }

    @Override public ResourceLocation getTextureLocation(SpiritMinionEntity e) { return TEX; }

    @Override
    protected void scale(SpiritMinionEntity e, PoseStack pose, float partial) { pose.scale(1.15F, 1.15F, 1.15F); }
}
