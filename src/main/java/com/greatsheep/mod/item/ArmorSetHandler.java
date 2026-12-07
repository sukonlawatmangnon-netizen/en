package com.greatsheep.mod.item;

import com.greatsheep.mod.util.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Full-set bonuses: Armor of Heroes & Armor of the Future (flight + energy release). */
public class ArmorSetHandler {
    private static final String TAG_FLY = "greatsheep_granted_flight";
    private static final String TAG_CD = "greatsheep_release_cd";

    public static boolean hasSet(Player p, boolean future) {
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(p.getItemBySlot(s).getItem() instanceof LegendArmorItem a) || a.isFuture() != future) return false;
        }
        return true;
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) return;
        Player p = e.player;
        boolean future = hasSet(p, true);
        boolean hero = !future && hasSet(p, false);
        CompoundTag data = p.getPersistentData();
        // flight management
        if (future) {
            if (!p.getAbilities().mayfly) {
                p.getAbilities().mayfly = true;
                data.putBoolean(TAG_FLY, true);
            }
            if (p.getAbilities().getFlyingSpeed() < 0.09F) {
                p.getAbilities().setFlyingSpeed(0.1F);
                p.onUpdateAbilities();
            }
        } else if (data.getBoolean(TAG_FLY)) {
            data.putBoolean(TAG_FLY, false);
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
            }
            p.getAbilities().setFlyingSpeed(0.05F);
            p.onUpdateAbilities();
        }
        if (p.tickCount % 10 != 0) return;
        if (future) {
            Legendary.eff(p, MobEffects.DAMAGE_RESISTANCE, 2, 120);
            Legendary.eff(p, MobEffects.REGENERATION, 3, 120);
            Legendary.eff(p, MobEffects.DAMAGE_BOOST, 4, 120);
            Legendary.eff(p, MobEffects.MOVEMENT_SPEED, 3, 120);
            Legendary.eff(p, MobEffects.JUMP, 3, 120);
            Legendary.eff(p, MobEffects.DIG_SPEED, 3, 120);
            Legendary.eff(p, MobEffects.FIRE_RESISTANCE, 0, 120);
            Legendary.eff(p, MobEffects.NIGHT_VISION, 0, 440);
            Legendary.eff(p, MobEffects.WATER_BREATHING, 0, 120);
            Legendary.eff(p, MobEffects.DOLPHINS_GRACE, 1, 120);
            Legendary.eff(p, MobEffects.SATURATION, 0, 40);
            Legendary.eff(p, MobEffects.HEALTH_BOOST, 14, 120);
            Legendary.eff(p, MobEffects.ABSORPTION, 4, 120);
        } else if (hero) {
            Legendary.eff(p, MobEffects.DAMAGE_RESISTANCE, 1, 120);
            Legendary.eff(p, MobEffects.REGENERATION, 2, 120);
            Legendary.eff(p, MobEffects.DAMAGE_BOOST, 2, 120);
            Legendary.eff(p, MobEffects.MOVEMENT_SPEED, 1, 120);
            Legendary.eff(p, MobEffects.DIG_SPEED, 1, 120);
            Legendary.eff(p, MobEffects.FIRE_RESISTANCE, 0, 120);
            Legendary.eff(p, MobEffects.NIGHT_VISION, 0, 440);
            Legendary.eff(p, MobEffects.WATER_BREATHING, 0, 120);
            Legendary.eff(p, MobEffects.DOLPHINS_GRACE, 0, 120);
            Legendary.eff(p, MobEffects.HEALTH_BOOST, 9, 120);
            Legendary.eff(p, MobEffects.ABSORPTION, 2, 120);
        }
        if (p.level() instanceof ServerLevel sl && (future || hero)) {
            // aura
            Fx.p(sl, future ? Fx.dust2(0.4F, 0.9F, 1.0F, 0.8F, 0.4F, 1.0F, 1.2F) : Fx.dust2(1.0F, 0.85F, 0.3F, 1.0F, 0.5F, 0.1F, 1.2F),
                    p.getX(), p.getY() + 1, p.getZ(), 5, 0.4, 0.8, 0.4, 0);
        }
    }

    @SubscribeEvent
    public void onFlyTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) return;
        Player p = e.player;
        if (!(p.level() instanceof ServerLevel sl) || !p.getAbilities().flying || !hasSet(p, true)) return;
        Vec3 back = p.getLookAngle().scale(-0.8);
        if (p.tickCount % 2 == 0) {
            Fx.p(sl, ParticleTypes.ELECTRIC_SPARK, p.getX() + back.x, p.getY() + 1.1, p.getZ() + back.z, 4, 0.3, 0.3, 0.3, 0.1);
            Fx.p(sl, Fx.dust2(0.5F, 0.95F, 1.0F, 0.6F, 0.3F, 1.0F, 1.6F), p.getX() + back.x, p.getY() + 1.2, p.getZ() + back.z, 5, 0.5, 0.4, 0.5, 0);
            // energy wings
            Vec3 side = new Vec3(-back.z, 0, back.x).normalize();
            for (int i = 1; i <= 5; i++) {
                double w = i * 0.55;
                Fx.p(sl, ParticleTypes.END_ROD, p.getX() + back.x * 0.6 + side.x * w, p.getY() + 1.5 + i * 0.12, p.getZ() + back.z * 0.6 + side.z * w, 1, 0, 0, 0, 0);
                Fx.p(sl, ParticleTypes.END_ROD, p.getX() + back.x * 0.6 - side.x * w, p.getY() + 1.5 + i * 0.12, p.getZ() + back.z * 0.6 - side.z * w, 1, 0, 0, 0, 0);
            }
        }
    }

    /** Key press: big energy blast around the player. */
    public static void releaseEnergy(ServerPlayer p) {
        if (!hasSet(p, true)) return;
        long now = p.level().getGameTime();
        if (now < p.getPersistentData().getLong(TAG_CD)) {
            p.displayClientMessage(Component.translatable("greatsheep.future.cooldown"), true);
            return;
        }
        p.getPersistentData().putLong(TAG_CD, now + 100);
        ServerLevel sl = p.serverLevel();
        Vec3 c = p.position();
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 1.2F);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 1.6F);
        Fx.p(sl, ParticleTypes.FLASH, c.x, c.y + 1, c.z, 2, 0, 0, 0, 0);
        Fx.p(sl, ParticleTypes.SONIC_BOOM, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        for (int k = 1; k <= 8; k++) {
            final int kk = k;
            com.greatsheep.mod.util.Scheduler.schedule(k, () -> {
                Fx.ring(sl, Fx.dust2(0.5F, 0.95F, 1.0F, 0.9F, 0.4F, 1.0F, 2.5F), c, kk * 2.2, 20 + kk * 8, 0.5, 0.05);
                Fx.ring(sl, ParticleTypes.END_ROD, c, kk * 2.2, 8 + kk * 3, 1.2, 0.1);
            });
        }
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(18), x -> x != p && x.isAlive()
                && !(x instanceof Player) && !(x instanceof TamableAnimal t && t.isTame()))) {
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), 90);
            Vec3 d = e.position().subtract(c);
            Vec3 n = new Vec3(d.x, 0, d.z).normalize();
            e.setDeltaMovement(n.x * 2.0, 0.8, n.z * 2.0);
            e.hurtMarked = true;
        }
    }
}
