package com.greatsheep.mod.client;

import com.greatsheep.mod.entity.ForgottenBossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Client-side bridge: boss music + camera shake. */
public class ClientBossHooks {
    private static BossMusic current;
    public static float shakePower = 0;

    public static void tick(ForgottenBossEntity boss) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        double d = p.distanceTo(boss);
        int s = boss.getShake();
        if (s > 0 && d < 160) {
            float f = (float) (1.0 - d / 160.0);
            shakePower = Math.max(shakePower, Math.min(1.6F, s / 25F) * f * f + (d < 40 ? 0.05F : 0));
        }
        if (d < 200 && (current == null || current.isStopped() || current.boss != boss || current.phase != boss.getPhase())
                && !(boss.isDeadOrDying() && boss.deathTime > 120)) {
            if (current != null && !current.isStopped() && current.boss == boss && current.phase == boss.getPhase()) return;
            if (current != null && current.boss != boss && !current.isStopped() && !current.boss.isRemoved()) return;
            mc.getMusicManager().stopPlaying();
            current = new BossMusic(boss);
            mc.getSoundManager().play(current);
        }
    }
}
