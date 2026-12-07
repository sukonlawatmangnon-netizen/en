package com.greatsheep.mod.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.greatsheep.mod.entity.ForgottenBossEntity;
import com.greatsheep.mod.util.Fx;
import com.greatsheep.mod.util.Scheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Judgment - the sword of gravity. */
public class JudgmentItem extends SwordItem {
    private static final UUID HP = UUID.fromString("5e1f0c1a-7a40-4d0e-9d57-0a1b2c3d4e01");
    private static final UUID ARM = UUID.fromString("5e1f0c1a-7a40-4d0e-9d57-0a1b2c3d4e02");
    private static final UUID TOU = UUID.fromString("5e1f0c1a-7a40-4d0e-9d57-0a1b2c3d4e03");
    private static final UUID SPD = UUID.fromString("5e1f0c1a-7a40-4d0e-9d57-0a1b2c3d4e04");
    private static final UUID KB = UUID.fromString("5e1f0c1a-7a40-4d0e-9d57-0a1b2c3d4e05");

    public JudgmentItem(Tier tier, int dmg, float spd, Properties p) { super(tier, dmg, spd, p); }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 110.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.2, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.MAX_HEALTH, new AttributeModifier(HP, "Judgment health", 60.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ARMOR, new AttributeModifier(ARM, "Judgment armor", 20.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(TOU, "Judgment toughness", 12.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPD, "Judgment speed", 0.25, AttributeModifier.Operation.MULTIPLY_BASE));
        b.put(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(KB, "Judgment resolve", 0.6, AttributeModifier.Operation.ADDITION));
        return b.build();
    }

    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof LivingEntity le) || e.tickCount % 20 != 0) return;
        if (selected || (le instanceof Player p && p.getOffhandItem() == stack)) Legendary.weaponBuffs(le, true);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level() instanceof ServerLevel sl) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
            target.setDeltaMovement(target.getDeltaMovement().add(0, -0.6, 0));
            Fx.p(sl, Fx.dust2(0.5F, 0.2F, 0.9F, 0.0F, 0.0F, 0.1F, 2.0F), target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 30, 0.5, 0.7, 0.5, 0);
            Fx.p(sl, ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 25, 0.4, 0.6, 0.4, 0.3);
            sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.WARDEN_ATTACK_IMPACT, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.7F);
            if (!(target instanceof ForgottenBossEntity) && !(target instanceof Player)) {
                float extra = Math.min(target.getMaxHealth() * 0.12F, 120F);
                target.invulnerableTime = 0;
                target.hurt(attacker.damageSources().magic(), extra);
            }
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (level instanceof ServerLevel sl) {
            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(player.getLookAngle().scale(36));
            HitResult hr = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 center = hr.getLocation().add(0, 1.0, 0);
            gravityCollapse(sl, player, center);
            player.getCooldowns().addCooldown(this, 220);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Black hole: drags everything in, crushes it, then detonates. */
    public static void gravityCollapse(ServerLevel sl, Player owner, Vec3 c) {
        double R = 18;
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 3.0F, 0.5F);
        for (int t = 0; t < 36; t += 2) {
            final int tt = t;
            Scheduler.schedule(t + 1, () -> {
                for (int i = 0; i < 24; i++) {
                    double a = tt * 0.3 + i * 0.26, r = R * (1 - tt / 40.0) * (0.4 + (i % 4) * 0.2);
                    Fx.p(sl, Fx.dust2(0.6F, 0.25F, 1.0F, 0.0F, 0.0F, 0.0F, 2.2F), c.x + Math.cos(a) * r, c.y + Math.sin(a * 2) * 2, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
                Fx.p(sl, ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 30, 3, 3, 3, 0.5);
                Fx.p(sl, Fx.dust(0.0F, 0.0F, 0.0F, 4.0F), c.x, c.y, c.z, 12, 0.6, 0.6, 0.6, 0);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(R), x -> valid(owner, x))) {
                    Vec3 d = c.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
                    double len = Math.max(1.5, d.length());
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.8).add(d.scale(1 / len).scale(0.28)));
                    e.hurtMarked = true;
                }
            });
        }
        Scheduler.schedule(38, () -> {
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.PLAYERS, 5.0F, 0.5F);
            Fx.p(sl, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 3, 2, 1, 2, 0);
            Fx.p(sl, ParticleTypes.FLASH, c.x, c.y, c.z, 3, 1, 1, 1, 0);
            Fx.ring(sl, Fx.dust(0.7F, 0.4F, 1.0F, 2.5F), c, 4, 30, 0, 0.1);
            for (int k = 1; k <= 6; k++) Fx.ring(sl, Fx.dust(0.7F, 0.4F, 1.0F, 2.5F), c, k * 3, 12 + k * 8, 0, 0.1);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(R), x -> valid(owner, x))) {
                e.invulnerableTime = 0;
                e.hurt(owner.damageSources().playerAttack(owner), 140);
                Vec3 d = e.position().subtract(c);
                Vec3 n = new Vec3(d.x, 0, d.z).normalize();
                e.setDeltaMovement(n.x * 1.5, 0.9, n.z * 1.5);
                e.hurtMarked = true;
            }
        });
    }

    private static boolean valid(Player owner, LivingEntity e) {
        if (e == owner || e instanceof Player || !e.isAlive()) return false;
        if (e instanceof TamableAnimal t && t.isTame()) return false;
        return !(e instanceof com.greatsheep.mod.entity.GreatSheepEntity);
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
        for (int i = 1; i <= 6; i++) tip.add(Component.translatable("tooltip.greatsheep.judgment." + i).withStyle(i == 1 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
    }
}
