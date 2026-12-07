package com.greatsheep.mod.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Texture-zone constants + builders shared by the procedural models (all textures are 256x256). */
public class ModelUtil {
    public static final int BONE_U = 0, BONE_V = 160;
    public static final int PLATE_U = 128, PLATE_V = 160;
    public static final int EYE_U = 0, EYE_V = 208;
    public static final int GLOW_U = 64, GLOW_V = 208;
    public static final int DARK_U = 128, DARK_V = 208;

    public static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    public static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d, float grow) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d, new CubeDeformation(grow));
    }

    public static CubeListBuilder bone(float x, float y, float z, float w, float h, float d) {
        return box(BONE_U, BONE_V, x, y, z, w, h, d);
    }

    public static CubeListBuilder plate(float x, float y, float z, float w, float h, float d) {
        return box(PLATE_U, PLATE_V, x, y, z, w, h, d);
    }

    public static CubeListBuilder glow(float x, float y, float z, float w, float h, float d) {
        return box(GLOW_U, GLOW_V, x, y, z, w, h, d);
    }

    public static CubeListBuilder dark(float x, float y, float z, float w, float h, float d) {
        return box(DARK_U, DARK_V, x, y, z, w, h, d);
    }

    public static CubeListBuilder eye(float x, float y, float z, float w, float h) {
        return box(EYE_U, EYE_V, x, y, z, w, h, 0.6F);
    }

    /**
     * Curling horn made of tapered segments.
     * dir = +1 right side / -1 left side, curl>0 curls downward, curl<0 curls upward, sweepBack = radians swept backwards.
     */
    public static PartDefinition horn(PartDefinition parent, String name, float px, float py, float pz, int dir,
                                      int segs, float size, float len, float curl, float sweepBack) {
        PartDefinition cur = parent;
        float s = size, l = len;
        for (int i = 0; i < segs; i++) {
            PartPose pose = i == 0
                    ? PartPose.offsetAndRotation(px, py, pz, 0, -sweepBack * dir, 0)
                    : PartPose.offsetAndRotation(dir * (l / 0.93F), 0, 0, 0, 0, curl * dir);
            float x0 = dir > 0 ? 0 : -l;
            cur = cur.addOrReplaceChild(name + i, bone(x0, -s / 2, -s / 2, l, s, s), pose);
            s *= 0.80F;
            l *= 0.93F;
        }
        return cur;
    }
}
