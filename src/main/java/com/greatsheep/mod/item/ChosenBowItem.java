package com.greatsheep.mod.item;

import com.greatsheep.mod.util.Fx;
import com.greatsheep.mod.util.Scheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Bow of the Chosen: infinite ammo, ultra-fast draw, triple homing-straight light arrows. */
public class ChosenBowItem extends BowItem {
    public ChosenBowItem(Properties p) { super(p); }

    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof LivingEntity le) || e.tickCount % 20 != 0) return;
        if (selected) Legendary.weaponBuffs(le, false);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
        if (!(living instanceof Player player)) return;
        int charge = (getUseDuration(stack) - timeLeft) * 3; // 3x faster draw
        float power = getPowerForTime(charge);
        if (power < 0.1F) return;
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            for (int i = -1; i <= 1; i++) {
                Arrow a = new Arrow(level, player);
                a.shootFromRotation(player, player.getXRot(), player.getYRot() + i * 3.5F, 0.0F, power * 6.0F, 0.0F);
                a.setBaseDamage(60.0D);
                a.setNoGravity(true);
                a.setCritArrow(true);
                a.setPierceLevel((byte) 6);
                a.setKnockback(1);
                a.setGlowingTag(true);
                a.pickup = AbstractArrow.Pickup.DISALLOWED;
                a.getPersistentData().putBoolean("greatsheep_chosen", true);
                level.addFreshEntity(a);
                // light trail, and clean-up after 3 seconds
                for (int t = 1; t <= 60; t += 2) {
                    Scheduler.schedule(t, () -> {
                        if (a.isRemoved()) return;
                        Fx.p(sl, Fx.dust2(1.0F, 0.95F, 0.5F, 0.3F, 0.8F, 1.0F, 1.8F), a.getX(), a.getY(), a.getZ(), 3, 0.1, 0.1, 0.1, 0);
                        Fx.p(sl, ParticleTypes.END_ROD, a.getX(), a.getY(), a.getZ(), 1, 0.05, 0.05, 0.05, 0.01);
                    });
                }
                Scheduler.schedule(60, () -> { if (!a.isRemoved()) a.discard(); });
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.5F, 0.6F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.8F);
        }
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
        for (int i = 1; i <= 5; i++) tip.add(Component.translatable("tooltip.greatsheep.bow." + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
    }
}
