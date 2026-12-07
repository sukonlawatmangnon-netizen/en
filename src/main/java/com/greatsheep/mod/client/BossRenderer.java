package com.greatsheep.mod.client;

import com.greatsheep.mod.GreatSheepMod;
import com.greatsheep.mod.entity.ForgottenBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class BossRenderer extends MobRenderer<ForgottenBossEntity, EntityModel<ForgottenBossEntity>> {
    private static final ResourceLocation[] TEX = {null,
            GreatSheepMod.id("textures/entity/boss_1.png"), GreatSheepMod.id("textures/entity/boss_2.png"), GreatSheepMod.id("textures/entity/boss_3.png")};
    private static final ResourceLocation[] GLOW = {null,
            GreatSheepMod.id("textures/entity/boss_1_glow.png"), GreatSheepMod.id("textures/entity/boss_2_glow.png"), GreatSheepMod.id("textures/entity/boss_3_glow.png")};
    private static final ResourceLocation AURA = GreatSheepMod.id("textures/entity/boss_aura.png");
    private static final ResourceLocation SIGIL = GreatSheepMod.id("textures/entity/sigil.png");

    private final EntityModel<ForgottenBossEntity> m1, m2, m3;

    public BossRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BossModels.Golem(ctx.bakeLayer(BossModels.Golem.LAYER)), 1.2F);
        m1 = this.model;
        m2 = new BossModels.Guardian(ctx.bakeLayer(BossModels.Guardian.LAYER));
        m3 = new BossModels.Colossus(ctx.bakeLayer(BossModels.Colossus.LAYER));
        this.addLayer(new GlowLayer(this));
        this.addLayer(new AuraLayer(this));
    }

    @Override
    public boolean shouldRender(ForgottenBossEntity e, Frustum f, double x, double y, double z) { return true; }

    @Override
    public ResourceLocation getTextureLocation(ForgottenBossEntity e) { return TEX[e.getPhase()]; }

    @Override
    protected float getFlipDegrees(ForgottenBossEntity e) { return 0; }

    @Override
    protected void scale(ForgottenBossEntity e, PoseStack pose, float partial) {
        float s = ForgottenBossEntity.scaleFor(e.getPhase());
        if (e.isTransforming()) s *= 1.0F + 0.04F * Mth.sin((e.tickCount + partial) * 0.8F);
        pose.scale(s, s, s);
    }

    @Override
    protected boolean shouldShowName(ForgottenBossEntity e) { return false; }

    @Override
    public void render(ForgottenBossEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        int p = e.getPhase();
        this.model = p == 3 ? m3 : p == 2 ? m2 : m1;
        this.shadowRadius = p == 3 ? 9F : p == 2 ? 5F : 1.4F;
        if (!e.isDeadOrDying() || e.deathTime < 150) renderSigil(e, pose, buf, partial);
        super.render(e, yaw, partial, pose, buf, light);
    }

    /** Rotating magic circle burned into the ground below the boss. */
    private void renderSigil(ForgottenBossEntity e, PoseStack pose, MultiBufferSource buf, float partial) {
        int p = e.getPhase();
        float time = e.tickCount + partial;
        float base = p == 1 ? 3.2F : p == 2 ? 11F : 20F;
        float a = e.isTransforming() || e.isIntro() ? 0.95F : 0.7F + 0.25F * Mth.sin(time * 0.08F);
        float r = p == 3 ? 1.0F : p == 2 ? 0.35F : 1.0F;
        float g = p == 3 ? 0.45F : p == 2 ? 0.85F : 0.8F;
        float b = p == 3 ? 0.15F : p == 2 ? 1.0F : 0.3F;
        if (e.getAnim() == ForgottenBossEntity.ANIM_ULT) { base *= 1.0F + Math.min(e.animTime, 120) / 120F * 1.3F; r = 1; g = 0.9F; b = 0.5F; }
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(SIGIL));
        for (int layer = 0; layer < 2; layer++) {
            pose.pushPose();
            pose.translate(0, 0.04 + layer * 0.03, 0);
            pose.mulPose(Axis.YP.rotationDegrees((layer == 0 ? 1 : -1.6F) * time * 0.9F));
            float s = base * (layer == 0 ? 1.0F : 0.62F);
            Matrix4f mat = pose.last().pose();
            Matrix3f nor = pose.last().normal();
            float al = a * (layer == 0 ? 1F : 0.85F);
            quad(vc, mat, nor, -s, -s, r, g, b, al, 0, 0);
            quad(vc, mat, nor, -s, s, r, g, b, al, 0, 1);
            quad(vc, mat, nor, s, s, r, g, b, al, 1, 1);
            quad(vc, mat, nor, s, -s, r, g, b, al, 1, 0);
            pose.popPose();
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float z, float r, float g, float b, float a, float u, float v) {
        vc.vertex(m, x, 0, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 1, 0).endVertex();
    }

    // ------------------------------------------------------------------ layers
    static class GlowLayer extends RenderLayer<ForgottenBossEntity, EntityModel<ForgottenBossEntity>> {
        GlowLayer(RenderLayerParent<ForgottenBossEntity, EntityModel<ForgottenBossEntity>> p) { super(p); }

        @Override
        public void render(PoseStack pose, MultiBufferSource buf, int light, ForgottenBossEntity e, float ls, float lsa,
                           float partial, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            float pulse = 0.85F + 0.15F * Mth.sin(age * 0.2F);
            if (e.getAnim() == ForgottenBossEntity.ANIM_ULT || e.getAnim() == ForgottenBossEntity.ANIM_GAZE) pulse = 1.0F + 0.4F * Mth.sin(age * 0.8F);
            VertexConsumer vc = buf.getBuffer(RenderType.eyes(GLOW[e.getPhase()]));
            getParentModel().renderToBuffer(pose, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pulse, pulse, pulse, 1.0F);
        }
    }

    static class AuraLayer extends RenderLayer<ForgottenBossEntity, EntityModel<ForgottenBossEntity>> {
        AuraLayer(RenderLayerParent<ForgottenBossEntity, EntityModel<ForgottenBossEntity>> p) { super(p); }

        @Override
        public void render(PoseStack pose, MultiBufferSource buf, int light, ForgottenBossEntity e, float ls, float lsa,
                           float partial, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            int p = e.getPhase();
            float r = p == 3 ? 1.0F : p == 2 ? 0.25F : 0.9F;
            float g = p == 3 ? 0.35F : p == 2 ? 0.85F : 0.75F;
            float b = p == 3 ? 0.1F : p == 2 ? 1.0F : 0.25F;
            float strength = p == 1 ? 0.35F : 0.55F;
            if (e.isShielded() || e.isTransforming() || e.isIntro()) strength = 1.0F;
            if (e.isExhausted()) strength = 0.15F;
            strength *= 0.8F + 0.2F * Mth.sin(age * 0.15F);
            pose.pushPose();
            pose.translate(0, 1.501, 0);
            float sc = 1.05F + 0.015F * Mth.sin(age * 0.2F);
            pose.scale(sc, 1.03F, sc);
            pose.translate(0, -1.501, 0);
            float off = age * 0.008F;
            VertexConsumer vc = buf.getBuffer(RenderType.energySwirl(AURA, off % 1.0F, (age * 0.012F) % 1.0F));
            getParentModel().renderToBuffer(pose, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r * strength, g * strength, b * strength, 1.0F);
            pose.popPose();
        }
    }
}
