package com.greatsheep.mod.item;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Shared passive buffs. */
public class Legendary {
    public static void eff(LivingEntity e, MobEffect m, int amp, int dur) {
        MobEffectInstance cur = e.getEffect(m);
        if (cur != null && cur.getAmplifier() > amp) return;
        if (cur != null && cur.getAmplifier() == amp && cur.getDuration() > dur - 10) return;
        e.addEffect(new MobEffectInstance(m, dur, amp, true, false, true));
    }

    /** Weapon in hand: fire immunity, night vision, water + speed + attack buffs. */
    public static void weaponBuffs(LivingEntity e, boolean strong) {
        eff(e, MobEffects.FIRE_RESISTANCE, 0, 260);
        eff(e, MobEffects.NIGHT_VISION, 0, 440);
        eff(e, MobEffects.WATER_BREATHING, 0, 260);
        eff(e, MobEffects.DOLPHINS_GRACE, 1, 260);
        eff(e, MobEffects.MOVEMENT_SPEED, strong ? 2 : 1, 260);
        eff(e, MobEffects.DAMAGE_BOOST, strong ? 3 : 1, 260);
        eff(e, MobEffects.DIG_SPEED, 2, 260);
        eff(e, MobEffects.REGENERATION, strong ? 2 : 1, 260);
        eff(e, MobEffects.DAMAGE_RESISTANCE, strong ? 2 : 1, 260);
        eff(e, MobEffects.ABSORPTION, strong ? 4 : 2, 260);
        eff(e, MobEffects.JUMP, 1, 260);
    }
}
