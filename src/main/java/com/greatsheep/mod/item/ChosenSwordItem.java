package com.greatsheep.mod.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.greatsheep.mod.entity.ForgottenBossEntity;
import com.greatsheep.mod.util.Fx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Sword of the Chosen - kills (almost) anything in one blow, radiant dash on right click. */
public class ChosenSwordItem extends SwordItem {
    private static final UUID HP = UUID.fromString("7a1f0c1a-7a40-4d0e-9d57-0a1b2c3d4f01");
    private static final UUID SPD = UUID.fromString("7a1f0c1a-7a40-4d0e-9d57-0a1b2c3d4f02");

    public ChosenSwordItem(Tier tier, int dmg, float spd, Properties p) { super(tier, dmg, spd, p); }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 160.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -1.8, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.MAX_HEALTH, new AttributeModifier(HP, "Chosen health", 40.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPD, "Chosen speed", 0.2, AttributeModifier.Operation.MULTIPLY_BASE));
        return b.build();
    }

    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof LivingEntity le) || e.tickCount % 20 != 0) return;
        if (selected) Legendary.weaponBuffs(le, false);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level() instanceof ServerLevel sl) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
            if (bolt != null) {
                bolt.setVisualOnly(true);
                bolt.moveTo(target.position());
                sl.addFreshEntity(bolt);
            }
            double y = target.getY() + target.getBbHeight() / 2;
            Fx.p(sl, ParticleTypes.FLASH, target.getX(), y, target.getZ(), 1, 0, 0, 0, 0);
            Fx.p(sl, Fx.dust2(1.0F, 0.95F, 0.5F, 0.4F, 0.8F, 1.0F, 2.2F), target.getX(), y, target.getZ(), 40, 0.7, 0.8, 0.7, 0);
            Fx.p(sl, ParticleTypes.END_ROD, target.getX(), y, target.getZ(), 25, 0.4, 0.6, 0.4, 0.25);
            Fx.ring(sl, Fx.dust(1.0F, 0.9F, 0.4F, 2.0F), target.position(), 2.5, 28, 0.2, 0.08);
            sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 1.0F, 1.4F);
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (level instanceof ServerLevel sl) {
            Vec3 look = player.getLookAngle();
            Vec3 start = player.position();
            Vec3 dash = new Vec3(look.x, Math.max(look.y * 0.4, 0.05), look.z).normalize();
            player.setDeltaMovement(dash.scale(3.2));
            player.hurtMarked = true;
            player.fallDistance = 0;
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 2.0F, 1.6F);
            for (int i = 0; i < 12; i++) {
                final int step = i;
                com.greatsheep.mod.util.Scheduler.schedule(i + 1, () -> {
                    Vec3 p = player.position();
                    Fx.p(sl, Fx.dust2(1.0F, 0.95F, 0.5F, 0.3F, 0.7F, 1.0F, 2.5F), p.x, p.y + 1, p.z, 14, 0.4, 0.8, 0.4, 0);
                    Fx.p(sl, ParticleTypes.END_ROD, p.x, p.y + 1, p.z, 6, 0.3, 0.6, 0.3, 0.05);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(2.5), x -> x != player && x.isAlive()
                            && !(x instanceof Player) && !(x instanceof TamableAnimal t && t.isTame()))) {
                        if (e.hurtTime > 0) continue;
                        e.hurt(player.damageSources().playerAttack(player), 160);
                        Fx.p(sl, ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY() + 1, e.getZ(), 2, 0.3, 0.3, 0.3, 0);
                    }
                });
            }
            player.getCooldowns().addCooldown(this, 80);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
        for (int i = 1; i <= 5; i++) tip.add(Component.translatable("tooltip.greatsheep.sword." + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
    }
}
