package com.greatsheep.mod.client;

import com.greatsheep.mod.entity.GreatSheepEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.SheepFurModel;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Vanilla sheep body with a silver-grey fleece that darkens as its grudge grows. */
public class GreatSheepRenderer extends MobRenderer<GreatSheepEntity, SheepModel<GreatSheepEntity>> {
    private static final ResourceLocation TEX = new ResourceLocation("textures/entity/sheep/sheep.png");
    private static final ResourceLocation FUR = new ResourceLocation("textures/entity/sheep/sheep_fur.png");

    public GreatSheepRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SheepModel<>(ctx.bakeLayer(ModelLayers.SHEEP)), 0.7F);
        this.addLayer(new FurLayer(this, ctx.getModelSet()));
    }

    @Override public ResourceLocation getTextureLocation(GreatSheepEntity e) { return TEX; }

    @Override
    protected void scale(GreatSheepEntity e, PoseStack pose, float partial) {
        float s = 1.08F + e.getGrudge() * 0.01F;
        pose.scale(s, s, s);
    }

    static class FurLayer extends RenderLayer<GreatSheepEntity, SheepModel<GreatSheepEntity>> {
        private final SheepFurModel<GreatSheepEntity> furModel;

        FurLayer(RenderLayerParent<GreatSheepEntity, SheepModel<GreatSheepEntity>> parent, EntityModelSet set) {
            super(parent);
            this.furModel = new SheepFurModel<>(set.bakeLayer(ModelLayers.SHEEP_FUR));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buf, int light, GreatSheepEntity e, float ls, float lsa,
                           float partial, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            float k = Mth.clamp(e.getGrudge() / 10.0F, 0, 1);
            float r = Mth.lerp(k, 0.66F, 0.42F), g = Mth.lerp(k, 0.67F, 0.16F), b = Mth.lerp(k, 0.70F, 0.16F);
            coloredCutoutModelCopyLayerRender(getParentModel(), furModel, FUR, pose, buf, light, e, ls, lsa, age, yaw, pitch, partial, r, g, b);
        }
    }
}
