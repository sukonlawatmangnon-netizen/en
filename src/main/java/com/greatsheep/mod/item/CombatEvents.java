package com.greatsheep.mod.item;

import com.greatsheep.mod.entity.ForgottenBossEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class CombatEvents {
    /** "One-shot" power of the Chosen weapons (the boss has its own per-hit cap, so it can always be hit but never one-shot). */
    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide || victim instanceof ForgottenBossEntity) return;
        DamageSource s = e.getSource();
        boolean chosen = false;
        if (s.getDirectEntity() instanceof LivingEntity att && s.getEntity() == att
                && att.getMainHandItem().getItem() instanceof ChosenSwordItem) chosen = true;
        if (s.getDirectEntity() instanceof AbstractArrow a && a.getPersistentData().getBoolean("greatsheep_chosen")) chosen = true;
        if (chosen) e.setAmount(victim instanceof Player ? Math.max(e.getAmount(), 80F) : Math.max(e.getAmount(), 3000F));
    }

    @SubscribeEvent
    public void onFall(LivingFallEvent e) {
        if (e.getEntity() instanceof Player p && ArmorSetHandler.hasSet(p, true)) e.setCanceled(true);
    }
}
