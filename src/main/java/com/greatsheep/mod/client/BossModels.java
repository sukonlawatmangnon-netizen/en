package com.greatsheep.mod.client;

import com.greatsheep.mod.GreatSheepMod;
import com.greatsheep.mod.entity.ForgottenBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

import static com.greatsheep.mod.client.ModelUtil.*;
import static com.greatsheep.mod.entity.ForgottenBossEntity.*;

/** The three bodies of the Forgotten One. */
public class BossModels {

    abstract static class Base extends EntityModel<ForgottenBossEntity> {
        protected final ModelPart root;
        Base(ModelPart r) { this.root = r; }
        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
            root.render(pose, vc, light, overlay, r, g, b, a);
        }
        static float t(ForgottenBossEntity e, float age) { return e.animTime + (age - e.tickCount); }
        static float rad(float deg) { return deg * ((float) Math.PI / 180F); }
        static float sm(float x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }
    }

    // =====================================================================================
    //  PHASE 1 : golem-shaped grey sheep
    // =====================================================================================
    public static class Golem extends Base {
        public static final ModelLayerLocation LAYER = new ModelLayerLocation(GreatSheepMod.id("boss_golem"), "main");
        private final ModelPart torso, head, armL, armR, legL, legR;

        public Golem(ModelPart root) {
            super(root);
            torso = root.getChild("torso");
            head = torso.getChild("head");
            armL = torso.getChild("armL");
            armR = torso.getChild("armR");
            legL = root.getChild("legL");
            legR = root.getChild("legR");
        }

        public static LayerDefinition createBodyLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition r = mesh.getRoot();
            r.addOrReplaceChild("pelvis", box(0, 0, -5, -4, -3.5F, 10, 6, 7), PartPose.offset(0, 11, 0));
            PartDefinition torso = r.addOrReplaceChild("torso",
                    box(0, 30, -9, -19, -6, 18, 18, 12).texOffs(0, 70).addBox(-10, -23, -7, 20, 9, 14, new CubeDeformation(0.6F))
                            .texOffs(0, 100).addBox(-9.5F, -6, -6.5F, 19, 7, 13, new CubeDeformation(0.8F)),
                    PartPose.offset(0, 7, 0));
            // stone shoulder plates + rune chest plate
            torso.addOrReplaceChild("plateL", plate(8, -22, -5, 6, 5, 10), PartPose.ZERO);
            torso.addOrReplaceChild("plateR", plate(-14, -22, -5, 6, 5, 10), PartPose.ZERO);
            torso.addOrReplaceChild("chest", plate(-6, -16, -6.8F, 12, 9, 1), PartPose.ZERO);
            torso.addOrReplaceChild("rune", glow(-1, -15, -7.1F, 2, 7, 0.4F), PartPose.ZERO);

            PartDefinition head = torso.addOrReplaceChild("head",
                    box(100, 0, -5, -11, -6, 10, 11, 10).texOffs(100, 40).addBox(-5.5F, -12, -6.5F, 11, 4, 11, new CubeDeformation(0.4F)),
                    PartPose.offset(0, -17, -1));
            head.addOrReplaceChild("snout", box(100, 70, -3, -5, -10, 6, 5, 5), PartPose.ZERO);
            head.addOrReplaceChild("eyeL", eye(1.2F, -8, -6.3F, 2.6F, 1.6F), PartPose.rotation(0, 0, 0.35F));
            head.addOrReplaceChild("eyeR", eye(-3.8F, -8, -6.3F, 2.6F, 1.6F), PartPose.rotation(0, 0, -0.35F));
            horn(head, "hornL", 5, -8, -1, 1, 3, 3.4F, 5, 0.95F, 0.3F);
            horn(head, "hornR", -5, -8, -1, -1, 3, 3.4F, 5, 0.95F, 0.3F);

            for (int s = -1; s <= 1; s += 2) {
                String n = s > 0 ? "armL" : "armR";
                PartDefinition arm = torso.addOrReplaceChild(n,
                        box(0, 130, s > 0 ? -2.5F : -2.5F, -1, -3, 5, 22, 6).texOffs(0, 30).addBox(-3, 19, -4, 6, 7, 8),
                        PartPose.offset(s * 12.5F, -17, 0));
                arm.addOrReplaceChild(n + "plate", plate(-3.2F, 21.6F, -4.2F, 6.4F, 3, 8.4F), PartPose.ZERO);
            }
            r.addOrReplaceChild("legL", box(0, 30, -3, 0, -3.5F, 6, 11, 7).texOffs(DARK_U, DARK_V).addBox(-3.2F, 11, -4, 6.4F, 2, 8), PartPose.offset(5.5F, 11, 0));
            r.addOrReplaceChild("legR", box(0, 30, -3, 0, -3.5F, 6, 11, 7).texOffs(DARK_U, DARK_V).addBox(-3.2F, 11, -4, 6.4F, 2, 8), PartPose.offset(-5.5F, 11, 0));
            // fur tufts for a shaggy silhouette
            for (int i = 0; i < 10; i++) {
                float a = i * 0.63F;
                torso.addOrReplaceChild("fur" + i, box(0, 0, -1.5F, 0, -1.5F, 3, 5 + (i % 3) * 2, 3),
                        PartPose.offset(Mth.cos(a) * 9.5F, -3, Mth.sin(a) * 7F));
            }
            return LayerDefinition.create(mesh, 256, 256);
        }

        @Override
        public void setupAnim(ForgottenBossEntity e, float ls, float lsa, float age, float yaw, float pitch) {
            float t = t(e, age);
            int anim = e.getAnim();
            head.yRot = rad(Mth.clamp(yaw, -50, 50));
            head.xRot = rad(Mth.clamp(pitch, -30, 30));
            torso.xRot = 0; torso.yRot = 0; torso.zRot = 0; root.y = 0;
            float sw = Mth.cos(ls * 0.5F) * 1.0F * lsa;
            legL.xRot = sw; legR.xRot = -sw;
            armL.xRot = -sw * 0.7F; armR.xRot = sw * 0.7F;
            armL.zRot = 0.06F; armR.zRot = -0.06F;
            torso.yRot = Mth.sin(ls * 0.5F) * 0.12F * lsa;
            float breathe = Mth.sin(age * 0.1F) * 0.02F;
            torso.xRot += breathe;
            switch (anim) {
                case ANIM_SLAM -> {
                    float up = sm(t / 11F);
                    float down = sm((t - 11F) / 3F);
                    float ang = -2.5F * up * (1 - down) + 0.5F * down * (t < 24 ? 1 : 0);
                    armL.xRot = ang; armR.xRot = ang;
                    torso.xRot = -0.25F * up + 0.45F * down;
                    head.xRot += -0.3F * up + 0.4F * down;
                }
                case ANIM_CHARGE_WIND -> {
                    torso.xRot = 0.25F; head.xRot += 0.4F;
                    armL.xRot = 0.9F; armR.xRot = 0.9F;
                    legL.xRot = -0.9F * Mth.abs(Mth.sin(t * 0.55F));
                    legR.xRot = 0.0F;
                    root.y = Mth.abs(Mth.sin(t * 0.55F)) * -0.6F;
                }
                case ANIM_CHARGE -> {
                    torso.xRot = 0.55F; head.xRot += 0.5F;
                    armL.xRot = 1.1F; armR.xRot = 1.1F;
                    legL.xRot = Mth.sin(t * 1.1F) * 1.0F; legR.xRot = -Mth.sin(t * 1.1F) * 1.0F;
                }
                case ANIM_STUN -> {
                    torso.xRot = 0.5F; head.xRot = 0.8F; armL.xRot = 0.3F; armR.xRot = 0.3F;
                    head.zRot = Mth.sin(t * 0.3F) * 0.15F;
                }
                case ANIM_ROAR -> {
                    torso.xRot = -0.3F; head.xRot = -0.6F;
                    armL.zRot = 1.0F; armR.zRot = -1.0F; armL.xRot = -0.5F; armR.xRot = -0.5F;
                    torso.zRot = Mth.sin(t * 1.6F) * 0.03F;
                }
                default -> { }
            }
            if (e.deathTime > 0) {
                float d = sm(e.deathTime / 40F);
                torso.xRot = 0.9F * d; head.xRot = 0.5F * d; legL.xRot = -1.0F * d; legR.xRot = -1.0F * d;
                root.y = 6 * d;
                armL.xRot = 0.5F * d; armR.xRot = 0.5F * d;
            }
            for (int i = 0; i < 10; i++) {
                ModelPart f = torso.getChild("fur" + i);
                f.xRot = Mth.sin(age * 0.12F + i) * 0.12F; f.zRot = Mth.cos(age * 0.1F + i * 1.3F) * 0.1F;
            }
        }
    }

    // =====================================================================================
    //  PHASE 2 : Ancient Guardian - giant four-legged sheep, ram horns, halo, spirit-flame tail
    // =====================================================================================
    public static class Guardian extends Base {
        public static final ModelLayerLocation LAYER = new ModelLayerLocation(GreatSheepMod.id("boss_guardian"), "main");
        private final ModelPart body, neck, head, halo, tail1, tail2, tail3;
        private final ModelPart[] legsU = new ModelPart[4], legsL = new ModelPart[4];
        private final List<ModelPart> spikes = new ArrayList<>();

        public Guardian(ModelPart root) {
            super(root);
            body = root.getChild("body");
            neck = body.getChild("neck");
            head = neck.getChild("head");
            halo = head.getChild("halo");
            tail1 = body.getChild("tail1");
            tail2 = tail1.getChild("tail2");
            tail3 = tail2.getChild("tail3");
            String[] n = {"legFL", "legFR", "legBL", "legBR"};
            for (int i = 0; i < 4; i++) {
                legsU[i] = root.getChild(n[i]);
                legsL[i] = legsU[i].getChild(n[i] + "low");
            }
            for (int i = 0; i < 7; i++) spikes.add(body.getChild("spike" + i));
        }

        public static LayerDefinition createBodyLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition r = mesh.getRoot();
            PartDefinition body = r.addOrReplaceChild("body",
                    box(0, 0, -7, -10, -12, 14, 13, 24).texOffs(0, 40).addBox(-8.5F, -12, -14, 17, 11, 13, new CubeDeformation(1.2F))
                            .texOffs(0, 80).addBox(-7.5F, -9, 2, 15, 11, 12, new CubeDeformation(0.8F)),
                    PartPose.offset(0, 10, 0));
            // armoured shoulders
            body.addOrReplaceChild("plateL", plate(7.8F, -9, -13, 4, 10, 10), PartPose.rotation(0, 0, 0.12F));
            body.addOrReplaceChild("plateR", plate(-11.8F, -9, -13, 4, 10, 10), PartPose.rotation(0, 0, -0.12F));
            body.addOrReplaceChild("plateTop", plate(-5, -13.5F, -12, 10, 3, 12), PartPose.ZERO);
            body.addOrReplaceChild("runeL", glow(11.9F, -6, -11, 0.5F, 5, 6), PartPose.rotation(0, 0, 0.12F));
            body.addOrReplaceChild("runeR", glow(-12.4F, -6, -11, 0.5F, 5, 6), PartPose.rotation(0, 0, -0.12F));
            // spine crest
            for (int i = 0; i < 7; i++) {
                body.addOrReplaceChild("spike" + i, bone(-1.2F, -7, -1.2F, 2.4F, 7, 2.4F),
                        PartPose.offsetAndRotation(0, -11, -11 + i * 3.6F, -0.35F + i * 0.02F, 0, 0));
            }
            PartDefinition neck = body.addOrReplaceChild("neck",
                    box(0, 100, -4.5F, -13, -4.5F, 9, 14, 9).texOffs(0, 130).addBox(-6, -12, -6, 12, 9, 12, new CubeDeformation(0.6F)),
                    PartPose.offsetAndRotation(0, -4, -12, 0.55F, 0, 0));
            PartDefinition head = neck.addOrReplaceChild("head",
                    box(100, 100, -4.5F, -5, -9, 9, 9, 11).texOffs(100, 130).addBox(-5, -5.5F, -5, 10, 5, 8, new CubeDeformation(0.7F)),
                    PartPose.offsetAndRotation(0, -12.5F, 0, -0.35F, 0, 0));
            head.addOrReplaceChild("muzzle", box(100, 70, -3, -1.5F, -13, 6, 5, 5), PartPose.ZERO);
            head.addOrReplaceChild("jaw", dark(-2.5F, 3.2F, -12, 5, 1.6F, 5), PartPose.ZERO);
            head.addOrReplaceChild("eyeL", eye(1.4F, -3.6F, -9.3F, 3.2F, 1.6F), PartPose.rotation(0, 0, 0.45F));
            head.addOrReplaceChild("eyeR", eye(-4.6F, -3.6F, -9.3F, 3.2F, 1.6F), PartPose.rotation(0, 0, -0.45F));
            horn(head, "hornL", 4, -4, -1, 1, 5, 4.2F, 7, 0.55F, 0.25F);
            horn(head, "hornR", -4, -4, -1, -1, 5, 4.2F, 7, 0.55F, 0.25F);
            horn(head, "hornL2", 3.5F, -5, 1.5F, 1, 4, 2.4F, 6, -0.45F, 0.9F);
            horn(head, "hornR2", -3.5F, -5, 1.5F, -1, 4, 2.4F, 6, -0.45F, 0.9F);
            // halo ring of spirit light
            PartDefinition halo = head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0, -4, 7));
            for (int i = 0; i < 14; i++) {
                float a = i * (Mth.TWO_PI / 14F);
                halo.addOrReplaceChild("h" + i, glow(-1.5F, -1.5F, -0.7F, 3, 3, 1.4F),
                        PartPose.offsetAndRotation(Mth.cos(a) * 12, Mth.sin(a) * 12, 0, 0, 0, a));
            }
            // spirit-flame tail
            PartDefinition t1 = body.addOrReplaceChild("tail1", glow(-2, -2, 0, 4, 4, 7), PartPose.offsetAndRotation(0, -3, 13, -0.6F, 0, 0));
            PartDefinition t2 = t1.addOrReplaceChild("tail2", glow(-1.6F, -1.6F, 0, 3.2F, 3.2F, 7), PartPose.offsetAndRotation(0, 0, 7, -0.5F, 0, 0));
            t2.addOrReplaceChild("tail3", glow(-3, -3, 0, 6, 6, 8), PartPose.offsetAndRotation(0, 0, 7, -0.5F, 0, 0));
            String[] n = {"legFL", "legFR", "legBL", "legBR"};
            for (int i = 0; i < 4; i++) {
                float x = (i % 2 == 0 ? 1 : -1) * 5.2F, z = i < 2 ? -8.5F : 8.5F;
                PartDefinition up = r.addOrReplaceChild(n[i], box(0, 30, -3, 0, -3, 6, 7, 6), PartPose.offset(x, 12, z));
                PartDefinition low = up.addOrReplaceChild(n[i] + "low", box(0, 30, -2.2F, 0, -2.2F, 4.4F, 3.5F, 4.4F), PartPose.offset(0, 7, 0));
                low.addOrReplaceChild(n[i] + "hoof", dark(-3, 3.2F, -3.4F, 6, 1.8F, 6.8F), PartPose.ZERO);
                low.addOrReplaceChild(n[i] + "fur", box(0, 0, -3.5F, -2, -3.5F, 7, 5, 7), PartPose.ZERO);
            }
            return LayerDefinition.create(mesh, 256, 256);
        }

        @Override
        public void setupAnim(ForgottenBossEntity e, float ls, float lsa, float age, float yaw, float pitch) {
            float t = t(e, age);
            int anim = e.getAnim();
            body.xRot = 0; body.yRot = 0; body.zRot = 0; body.y = 10; root.y = 0;
            neck.xRot = 0.55F; head.xRot = -0.35F;
            head.yRot = rad(Mth.clamp(yaw, -60, 60));
            head.xRot += rad(Mth.clamp(pitch, -30, 30)) * 0.8F;
            float g = ls * 0.6F;
            float amp = 0.9F * Mth.clamp(lsa * 1.4F, 0, 1);
            legsU[0].xRot = Mth.cos(g) * amp; legsU[3].xRot = Mth.cos(g) * amp;
            legsU[1].xRot = -Mth.cos(g) * amp; legsU[2].xRot = -Mth.cos(g) * amp;
            for (int i = 0; i < 4; i++) { legsL[i].xRot = Math.max(0, -legsU[i].xRot) * 0.9F; legsU[i].zRot = 0; }
            body.yRot = Mth.sin(g) * 0.05F * lsa;
            body.y += Mth.sin(g * 2) * 0.5F * lsa;
            neck.xRot += Mth.sin(age * 0.07F) * 0.04F;
            float haloSpin = age * 0.04F * (e.isDomain() ? 3 : 1);
            switch (anim) {
                case ANIM_GORE -> {
                    float w = sm(t / 12F), s = sm((t - 12F) / 3F);
                    neck.xRot = 0.55F + (-0.6F * w) + 1.5F * s * (t < 26 ? 1 : 0);
                    head.xRot = -0.35F + 0.5F * w - 0.5F * s;
                    body.xRot = 0.1F * w - 0.12F * s;
                    legsU[0].xRot = -0.6F * w; legsU[1].xRot = -0.6F * w;
                }
                case ANIM_CHARGE_WIND -> {
                    neck.xRot = 1.0F; head.xRot = 0.1F;
                    legsU[0].xRot = -1.2F * Mth.abs(Mth.sin(t * 0.5F));
                    legsU[1].xRot = 0;
                    body.xRot = 0.12F;
                    haloSpin = age * 0.2F;
                }
                case ANIM_CHARGE -> {
                    neck.xRot = 1.1F; head.xRot = 0.2F; body.xRot = 0.08F;
                    float c = t * 1.0F;
                    legsU[0].xRot = Mth.sin(c) * 1.1F; legsU[1].xRot = Mth.sin(c + 0.4F) * 1.1F;
                    legsU[2].xRot = Mth.sin(c + 3.0F) * 1.1F; legsU[3].xRot = Mth.sin(c + 3.4F) * 1.1F;
                    body.y += Mth.sin(c * 2) * 0.7F;
                    haloSpin = age * 0.3F;
                }
                case ANIM_STUN -> {
                    neck.xRot = 1.2F; head.xRot = 0.6F; body.xRot = 0.1F;
                    head.zRot = Mth.sin(t * 0.3F) * 0.15F;
                }
                case ANIM_ROAR, ANIM_PILLARS, ANIM_TRIPLE -> {
                    float up = sm(t / 14F);
                    body.xRot = -0.5F * up;
                    legsU[0].xRot = -1.1F * up; legsU[1].xRot = -1.1F * up;
                    neck.xRot = 0.55F - 0.9F * up; head.xRot = -0.35F - 0.45F * up;
                    haloSpin = age * 0.25F;
                    body.y += -1.5F * up;
                }
                default -> { }
            }
            halo.zRot = haloSpin;
            halo.yRot = Mth.sin(age * 0.03F) * 0.15F;
            tail1.xRot = -0.6F + Mth.sin(age * 0.09F) * 0.15F;
            tail2.xRot = -0.5F + Mth.sin(age * 0.09F - 0.8F) * 0.2F;
            tail3.xRot = -0.5F + Mth.sin(age * 0.09F - 1.6F) * 0.25F;
            tail1.yRot = Mth.sin(age * 0.06F) * 0.2F;
            for (int i = 0; i < spikes.size(); i++) spikes.get(i).xRot = -0.35F + Mth.sin(age * 0.1F + i) * 0.05F;
            if (e.deathTime > 0) {
                float d = sm(e.deathTime / 60F);
                body.y += 9 * d; body.xRot = 0.1F * d;
                neck.xRot = 1.3F * d + 0.55F * (1 - d); head.xRot = 0.5F * d;
                for (int i = 0; i < 4; i++) { legsU[i].xRot = -0.7F * d; legsL[i].xRot = 1.2F * d; }
            }
        }
    }

    // =====================================================================================
    //  PHASE 3 : The Forgotten Great One - shaggy colossus, three eyes, beak, swept horns
    // =====================================================================================
    public static class Colossus extends Base {
        public static final ModelLayerLocation LAYER = new ModelLayerLocation(GreatSheepMod.id("boss_colossus"), "main");
        private static final int FUR = 26;
        private final ModelPart pelvis, torso, head, armL, armR, foreL, foreR, legL, legR, shinL, shinR;
        private final ModelPart[] fur = new ModelPart[FUR];

        public Colossus(ModelPart root) {
            super(root);
            pelvis = root.getChild("pelvis");
            torso = pelvis.getChild("torso");
            head = torso.getChild("head");
            armL = torso.getChild("armL");
            armR = torso.getChild("armR");
            foreL = armL.getChild("foreL");
            foreR = armR.getChild("foreR");
            legL = pelvis.getChild("legL");
            legR = pelvis.getChild("legR");
            shinL = legL.getChild("shinL");
            shinR = legR.getChild("shinR");
            for (int i = 0; i < FUR; i++) fur[i] = torso.getChild("fur" + i);
        }

        public static LayerDefinition createBodyLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition r = mesh.getRoot();
            PartDefinition pelvis = r.addOrReplaceChild("pelvis",
                    box(0, 0, -9, -8, -6, 18, 10, 12).texOffs(0, 30).addBox(-10, -9, -7, 20, 7, 14, new CubeDeformation(0.5F)),
                    PartPose.offset(0, 3, 0));
            // ---- legs
            for (int s = -1; s <= 1; s += 2) {
                String n = s > 0 ? "legL" : "legR";
                PartDefinition leg = pelvis.addOrReplaceChild(n, box(0, 60, -5, 0, -5, 10, 11, 10).texOffs(0, 100).addBox(-5.6F, 0, -5.6F, 11.2F, 7, 11.2F, new CubeDeformation(0.2F)),
                        PartPose.offset(s * 8, 3, 0));
                PartDefinition shin = leg.addOrReplaceChild((s > 0 ? "shinL" : "shinR"), box(0, 60, -4.5F, 0, -4.5F, 9, 9, 9),
                        PartPose.offset(0, 11, 0));
                shin.addOrReplaceChild(n + "foot", dark(-5, 6.5F, -9, 10, 2.5F, 14), PartPose.ZERO);
                shin.addOrReplaceChild(n + "claw1", bone(-4, 7, -12, 2, 2, 4), PartPose.ZERO);
                shin.addOrReplaceChild(n + "claw2", bone(-1, 7, -12.6F, 2, 2, 4.4F), PartPose.ZERO);
                shin.addOrReplaceChild(n + "claw3", bone(2, 7, -12, 2, 2, 4), PartPose.ZERO);
            }
            // ---- torso (hunched)
            PartDefinition torso = pelvis.addOrReplaceChild("torso",
                    box(0, 30, -15, -22, -9, 30, 22, 18).texOffs(0, 70).addBox(-16.5F, -26, -10.5F, 33, 14, 21, new CubeDeformation(0.2F))
                            .texOffs(0, 120).addBox(-12, -4, -8, 24, 8, 16, new CubeDeformation(1.2F)),
                    PartPose.offsetAndRotation(0, -4, 0, 0.3F, 0, 0));
            // chest armour plates with carved eyes
            torso.addOrReplaceChild("chestPlateA", plate(-9, -20, -9.9F, 18, 5, 1.2F), PartPose.ZERO);
            torso.addOrReplaceChild("chestPlateB", plate(-7, -13, -9.9F, 14, 5, 1.2F), PartPose.ZERO);
            torso.addOrReplaceChild("chestPlateC", plate(-5, -6, -9.9F, 10, 5, 1.2F), PartPose.ZERO);
            torso.addOrReplaceChild("chestEye", glow(-1.2F, -19.5F, -10.4F, 2.4F, 3.5F, 0.6F), PartPose.ZERO);
            torso.addOrReplaceChild("backPlate", plate(-10, -22, 9, 20, 16, 1.2F), PartPose.ZERO);
            for (int i = 0; i < 6; i++) { // spine spikes
                torso.addOrReplaceChild("spine" + i, bone(-1.6F, -9, -1.6F, 3.2F, 9, 3.2F),
                        PartPose.offsetAndRotation((i % 2 == 0 ? 1 : -1) * (3 + i), -24 + i * 3.4F, 11, 0.5F, 0, (i % 2 == 0 ? 0.25F : -0.25F)));
            }
            // ---- head
            PartDefinition head = torso.addOrReplaceChild("head",
                    box(100, 0, -7, -12, -8, 14, 12, 14).texOffs(100, 40).addBox(-9, -16, -10, 18, 15, 18, new CubeDeformation(0.4F)),
                    PartPose.offset(0, -23, -2));
            head.addOrReplaceChild("brow", dark(-8, -9.5F, -9, 16, 2.5F, 2), PartPose.ZERO);
            PartDefinition b1 = head.addOrReplaceChild("beak1", dark(-3, -4, -7, 6, 6, 8), PartPose.offset(0, -4, -9));
            PartDefinition b2 = b1.addOrReplaceChild("beak2", bone(-2.4F, 0, -6, 4.8F, 6, 6), PartPose.offsetAndRotation(0, 0, -7, 0.55F, 0, 0));
            b2.addOrReplaceChild("beak3", bone(-1.4F, 0, -5, 2.8F, 5, 5), PartPose.offsetAndRotation(0, 3, -4, 0.55F, 0, 0));
            head.addOrReplaceChild("eyeC", eye(-2.2F, -9.5F, -8.5F, 4.4F, 4.6F), PartPose.ZERO);
            head.addOrReplaceChild("eyeL", eye(4, -8.5F, -8.5F, 3.4F, 3.6F), PartPose.ZERO);
            head.addOrReplaceChild("eyeR", eye(-7.4F, -8.5F, -8.5F, 3.4F, 3.6F), PartPose.ZERO);
            head.addOrReplaceChild("mark", glow(-0.5F, -16, -8.6F, 1, 6, 0.5F), PartPose.ZERO);
            // swept horns, three pairs
            horn(head, "hornA_L", 8, -12, -2, 1, 6, 6, 9, -0.38F, 0.45F);
            horn(head, "hornA_R", -8, -12, -2, -1, 6, 6, 9, -0.38F, 0.45F);
            horn(head, "hornB_L", 6, -15, 0, 1, 5, 4.6F, 8, -0.5F, 0.95F);
            horn(head, "hornB_R", -6, -15, 0, -1, 5, 4.6F, 8, -0.5F, 0.95F);
            horn(head, "hornC_L", 4.5F, -13, -6, 1, 4, 3.4F, 7, -0.3F, -0.25F);
            horn(head, "hornC_R", -4.5F, -13, -6, -1, 4, 3.4F, 7, -0.3F, -0.25F);
            // crest of spikes
            for (int i = 0; i < 9; i++) {
                float a = -1.0F + i * 0.25F;
                head.addOrReplaceChild("crest" + i, bone(-1.6F, -13 + Math.abs(i - 4) * 0.8F, -1.6F, 3.2F, 13, 3.2F),
                        PartPose.offsetAndRotation(Mth.sin(a) * 6, -15.5F, 0, 0, 0, a * 0.7F));
            }
            // ---- arms
            for (int s = -1; s <= 1; s += 2) {
                String n = s > 0 ? "armL" : "armR";
                String fn = s > 0 ? "foreL" : "foreR";
                PartDefinition arm = torso.addOrReplaceChild(n, box(0, 100, -5, -1, -5, 10, 17, 10).texOffs(0, 130).addBox(-6, -2, -6, 12, 7, 12, new CubeDeformation(0.2F)),
                        PartPose.offset(s * 19, -20, 0));
                // pauldron with spikes
                arm.addOrReplaceChild(n + "paul", plate(s > 0 ? -7 : -7, -9, -9, 14, 8, 18), PartPose.rotation(0, 0, s * 0.18F));
                arm.addOrReplaceChild(n + "pEye", glow(-1.5F, -8.6F, -9.6F, 3, 3, 0.6F), PartPose.rotation(0, 0, s * 0.18F));
                for (int i = 0; i < 3; i++)
                    arm.addOrReplaceChild(n + "ps" + i, bone(-1.6F, -9, -1.6F, 3.2F, 9, 3.2F),
                            PartPose.offsetAndRotation(s * (3 + i * 2), -9, -5 + i * 5, 0, 0, s * (0.3F + i * 0.1F)));
                PartDefinition fore = arm.addOrReplaceChild(fn, box(0, 125, -5.8F, 0, -5.8F, 11.6F, 18, 11.6F),
                        PartPose.offset(0, 16, 0));
                fore.addOrReplaceChild(n + "armor", plate(s > 0 ? 5.7F : -7.5F, 1, -5, 1.8F, 14, 10), PartPose.ZERO);
                fore.addOrReplaceChild(n + "aEye", glow(s > 0 ? 7.4F : -7.9F, 6, -1.2F, 0.6F, 3, 2.4F), PartPose.ZERO);
                fore.addOrReplaceChild(n + "hand", box(0, 60, -6.5F, 17, -6.5F, 13, 8, 13), PartPose.ZERO);
                for (int i = 0; i < 3; i++)
                    fore.addOrReplaceChild(n + "claw" + i, bone(-5 + i * 3.6F, 24, -1.5F, 2.4F, 8, 3),
                            PartPose.rotation(0.2F, 0, 0));
            }
            // ---- fur tufts everywhere
            for (int i = 0; i < FUR; i++) {
                float a = i * 0.82F;
                float len = 7 + (i % 4) * 3;
                float px = Mth.cos(a) * (13 + (i % 3) * 1.5F);
                float pz = Mth.sin(a) * 9.5F;
                torso.addOrReplaceChild("fur" + i, box(0, 0, -2, 0, -2, 4, len, 4), PartPose.offset(px, -2 + (i % 5) * 1.5F, pz));
            }
            return LayerDefinition.create(mesh, 256, 256);
        }

        @Override
        public void setupAnim(ForgottenBossEntity e, float ls, float lsa, float age, float yaw, float pitch) {
            float t = t(e, age);
            int anim = e.getAnim();
            root.y = 0;
            pelvis.y = 3; pelvis.xRot = 0; pelvis.zRot = 0;
            torso.xRot = 0.3F; torso.yRot = 0; torso.zRot = 0;
            head.yRot = rad(Mth.clamp(yaw, -50, 50)); head.xRot = rad(Mth.clamp(pitch, -25, 25)) + 0.1F; head.zRot = 0;
            float g = ls * 0.32F;
            float amp = Mth.clamp(lsa * 1.6F, 0, 1);
            legL.xRot = Mth.cos(g) * 0.7F * amp; legR.xRot = -Mth.cos(g) * 0.7F * amp;
            shinL.xRot = Math.max(0, -Mth.cos(g)) * 0.9F * amp; shinR.xRot = Math.max(0, Mth.cos(g)) * 0.9F * amp;
            armL.xRot = -Mth.cos(g) * 0.28F * amp; armR.xRot = Mth.cos(g) * 0.28F * amp;
            armL.zRot = 0.1F; armR.zRot = -0.1F;
            foreL.xRot = -0.25F; foreR.xRot = -0.25F;
            torso.yRot = Mth.sin(g) * 0.1F * amp;
            pelvis.y += Math.abs(Mth.sin(g)) * -1.2F * amp;
            torso.xRot += Mth.sin(age * 0.06F) * 0.025F;   // breathing
            switch (anim) {
                case ANIM_STOMP, ANIM_TRIPLE -> {
                    float period = anim == ANIM_TRIPLE ? 50F : 1000F;
                    float c = t % period;
                    boolean right = anim == ANIM_STOMP || ((int) (t / period)) % 2 == 0;
                    float lift = c < 22 ? sm(c / 20F) : 1 - sm((c - 22F) / 4F);
                    ModelPart leg = right ? legR : legL, shin = right ? shinR : shinL;
                    leg.xRot = -1.2F * lift; shin.xRot = 1.4F * lift;
                    torso.xRot = 0.3F - 0.25F * lift + (c >= 22 && c < 30 ? 0.25F : 0);
                    armL.zRot = 0.1F + 0.5F * lift; armR.zRot = -0.1F - 0.5F * lift;
                    armL.xRot = -0.8F * lift; armR.xRot = -0.8F * lift;
                    head.xRot += -0.35F * lift;
                    pelvis.y += (c >= 22 && c < 28 ? 3F : 0F);
                }
                case ANIM_CLAW -> {
                    float ph = (t % 8F) / 8F;
                    boolean rightArm = ((int) (t / 8F)) % 2 == 0;
                    ModelPart a = rightArm ? armR : armL, f = rightArm ? foreR : foreL;
                    float swing = ph < 0.5F ? sm(ph * 2) : 1 - sm((ph - 0.5F) * 2);
                    a.xRot = -2.3F + 3.0F * (ph < 0.5F ? 0 : (ph - 0.5F) * 2) - 0.3F * swing;
                    a.zRot = (rightArm ? -0.6F : 0.6F);
                    f.xRot = -0.6F;
                    torso.yRot = (rightArm ? 1 : -1) * (0.5F - ph * 0.9F);
                    torso.xRot = 0.5F;
                    head.xRot += 0.2F;
                }
                case ANIM_GAZE -> {
                    torso.xRot = 0.1F; head.xRot = -0.35F;
                    armL.zRot = 0.35F; armR.zRot = -0.35F; armL.xRot = 0.0F; armR.xRot = 0.0F;
                    head.zRot = Mth.sin(t * 0.7F) * 0.02F;
                }
                case ANIM_GRAVITY -> {
                    float up = sm(t / 10F);
                    armL.xRot = -2.9F * up; armR.xRot = -2.9F * up;
                    armL.zRot = 0.35F * up; armR.zRot = -0.35F * up;
                    foreL.xRot = -0.3F; foreR.xRot = -0.3F;
                    torso.xRot = 0.3F - 0.45F * up; head.xRot = -0.3F * up;
                    torso.zRot = Mth.sin(t * 1.3F) * 0.02F;
                }
                case ANIM_ULT -> {
                    float up = sm(t / 25F);
                    armL.zRot = 0.1F + 1.5F * up; armR.zRot = -0.1F - 1.5F * up;
                    armL.xRot = -0.4F * up; armR.xRot = -0.4F * up;
                    foreL.xRot = -0.4F; foreR.xRot = -0.4F;
                    torso.xRot = 0.3F - 0.65F * up; head.xRot = -0.55F * up;
                    float trem = Mth.clamp(t / 120F, 0, 1) * 0.04F;
                    torso.zRot = Mth.sin(t * 2.2F) * trem; head.zRot = Mth.sin(t * 2.7F) * trem;
                    pelvis.y += Mth.sin(t * 2.0F) * trem * 6;
                }
                case ANIM_ROAR, ANIM_PILLARS -> {
                    float up = sm(t / 12F);
                    armL.zRot = 0.1F + 1.1F * up; armR.zRot = -0.1F - 1.1F * up;
                    armL.xRot = -1.2F * up; armR.xRot = -1.2F * up;
                    torso.xRot = 0.3F - 0.5F * up; head.xRot = -0.6F * up;
                }
                case ANIM_EXHAUST -> {
                    float d = sm(t / 20F);
                    legL.xRot = -1.0F * d; legR.xRot = -1.0F * d; shinL.xRot = 1.5F * d; shinR.xRot = 1.5F * d;
                    pelvis.y = 3 + 9 * d;
                    torso.xRot = 0.3F + 0.5F * d; head.xRot = 0.4F * d;
                    armL.xRot = 0.35F * d; armR.xRot = 0.35F * d;
                    head.zRot = Mth.sin(t * 0.25F) * 0.06F;
                }
                default -> { }
            }
            if (e.deathTime > 0) {
                float d = sm(e.deathTime / 70F);
                legL.xRot = -1.0F * d; legR.xRot = -1.0F * d; shinL.xRot = 1.5F * d; shinR.xRot = 1.5F * d;
                pelvis.y = 3 + 9 * d;
                torso.xRot = 0.3F + 0.55F * d; head.xRot = 0.5F * d;
                armL.xRot = 0.4F * d; armR.xRot = 0.4F * d; armL.zRot = 0.1F + 0.3F * d; armR.zRot = -0.1F - 0.3F * d;
            }
            for (int i = 0; i < FUR; i++) {
                fur[i].xRot = Mth.sin(age * 0.09F + i * 0.7F) * 0.16F;
                fur[i].zRot = Mth.cos(age * 0.08F + i * 1.1F) * 0.14F;
            }
        }
    }
}
