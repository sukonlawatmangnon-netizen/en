package com.greatsheep.mod.client;

import com.greatsheep.mod.ModSounds;
import com.greatsheep.mod.entity.ForgottenBossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Looping, non-positional boss theme that follows the fight (one track per phase). */
public class BossMusic extends AbstractTickableSoundInstance {
    public final ForgottenBossEntity boss;
    public final int phase;
    private float fade = 0;

    public BossMusic(ForgottenBossEntity boss) {
        super(pick(boss.getPhase()), SoundSource.MUSIC, RandomSource.create());
        this.boss = boss;
        this.phase = boss.getPhase();
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
    }

    private static SoundEvent pick(int phase) {
        return (phase == 3 ? ModSounds.THEME_3 : phase == 2 ? ModSounds.THEME_2 : ModSounds.THEME_1).get();
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (boss.isRemoved() || mc.player == null || boss.getPhase() != phase
                || mc.player.distanceTo(boss) > 220 || (boss.isDeadOrDying() && boss.deathTime > 175)) {
            this.stop();
            return;
        }
        float target = 1.0F;
        if (boss.isDeadOrDying()) target = Mth.clamp(1.0F - boss.deathTime / 180F, 0, 1);
        fade += (target - fade) * 0.05F + (fade < target ? 0.004F : 0);
        this.volume = Mth.clamp(fade, 0.0F, 1.0F) * 0.9F;
    }
}
