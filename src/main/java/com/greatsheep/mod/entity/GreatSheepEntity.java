package com.greatsheep.mod.entity;

import com.greatsheep.mod.util.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

import java.util.EnumSet;
import java.util.UUID;

/**
 * "อยากยิ่งใหญ่" - the grey sheep companion. Looks like a sheep, behaves like a loyal pet.
 */
public class GreatSheepEntity extends Sheep {
    private static final EntityDataAccessor<Integer> DATA_GRUDGE =
            SynchedEntityData.defineId(GreatSheepEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;
    private int petCooldown;

    public GreatSheepEntity(EntityType<? extends Sheep> type, Level level) {
        super(type, level);
        this.setColor(DyeColor.GRAY);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createCompanionAttributes() {
        return Sheep.createAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_GRUDGE, 0);
    }

    public int getGrudge() { return this.entityData.get(DATA_GRUDGE); }
    public void setGrudge(int g) { this.entityData.set(DATA_GRUDGE, g); }
    public void setOwnerUuid(UUID u) { this.ownerUuid = u; }
    public UUID getOwnerUuid() { return ownerUuid; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerUuid != null) tag.putUUID("GSOwner", ownerUuid);
        tag.putInt("GSGrudge", getGrudge());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("GSOwner")) ownerUuid = tag.getUUID("GSOwner");
        setGrudge(tag.getInt("GSGrudge"));
        setColor(DyeColor.GRAY);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals(); // creates the private eat-goal (kept non-null for vanilla code)
        this.goalSelector.removeAllGoals(g -> true);
        this.targetSelector.removeAllGoals(g -> true);
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.35D, true));
        this.goalSelector.addGoal(2, new FollowMasterGoal(this, 1.2D, 4.0F, 2.5F));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new DefendMasterGoal(this));
    }

    /** Owner if online, otherwise the closest player. */
    public Player getMaster() {
        Player p = ownerUuid == null ? null : level().getPlayerByUUID(ownerUuid);
        if (p == null || p.isSpectator()) p = level().getNearestPlayer(this, 48.0D);
        return p;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean food = held.is(Items.WHEAT) || held.is(Items.GOLDEN_CARROT) || held.is(Items.APPLE);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!held.isEmpty() && !food) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        ServerLevel sl = (ServerLevel) level();
        if (food) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            heal(10.0F);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.0, getZ(), 8, 0.4, 0.4, 0.4, 0.02);
            playSound(SoundEvents.SHEEP_AMBIENT, 1.0F, 1.5F);
        } else if (player.isShiftKeyDown()) {
            setDeltaMovement(getDeltaMovement().add(0, 0.5, 0));
            sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.5, getZ(), 3, 0.4, 0.2, 0.4, 1.0);
            playSound(SoundEvents.SHEEP_AMBIENT, 1.0F, 1.7F);
            player.displayClientMessage(Component.translatable("greatsheep.play." + (1 + random.nextInt(3))), true);
        } else if (petCooldown <= 0) {
            petCooldown = 25;
            sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.3, getZ(), 6, 0.4, 0.3, 0.4, 0.02);
            playSound(SoundEvents.SHEEP_AMBIENT, 1.0F, 1.3F);
            getLookControl().setLookAt(player, 30, 30);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, true));
            player.displayClientMessage(Component.translatable("greatsheep.pet." + (1 + random.nextInt(4))), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (petCooldown > 0) petCooldown--;
        int g = getGrudge();
        if (level().isClientSide && g >= 5 && random.nextInt(g >= 8 ? 2 : 6) == 0) {
            double x = getX() + (random.nextDouble() - 0.5) * 1.2;
            double y = getY() + 0.3 + random.nextDouble() * 1.1;
            double z = getZ() + (random.nextDouble() - 0.5) * 1.2;
            level().addParticle(g >= 8 ? Fx.dust(0.9F, 0.05F, 0.05F, 1.0F) : ParticleTypes.SMOKE, x, y, z, 0, 0.02, 0);
        }
    }

    @Override public boolean readyForShearing() { return false; }
    @Override public ResourceLocation getDefaultLootTable() { return BuiltInLootTables.EMPTY; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isFood(ItemStack s) { return false; }

    // ------------------------------------------------------------------ goals

    static class FollowMasterGoal extends Goal {
        private final GreatSheepEntity sheep;
        private final double speed;
        private final float start, stop;
        private Player master;
        private int recalc;

        FollowMasterGoal(GreatSheepEntity s, double speed, float start, float stop) {
            this.sheep = s; this.speed = speed; this.start = start; this.stop = stop;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override public boolean canUse() {
            master = sheep.getMaster();
            return master != null && sheep.distanceToSqr(master) > start * start;
        }

        @Override public boolean canContinueToUse() {
            return master != null && master.isAlive() && sheep.distanceToSqr(master) > stop * stop;
        }

        @Override public void start() { recalc = 0; }

        @Override public void tick() {
            sheep.getLookControl().setLookAt(master, 10.0F, sheep.getMaxHeadXRot());
            if (--recalc <= 0) {
                recalc = 8;
                sheep.getNavigation().moveTo(master, speed);
            }
            if (sheep.distanceToSqr(master) > 20 * 20) {
                for (int i = 0; i < 10; i++) {
                    double x = master.getX() + (sheep.getRandom().nextDouble() - 0.5) * 5;
                    double z = master.getZ() + (sheep.getRandom().nextDouble() - 0.5) * 5;
                    if (sheep.randomTeleport(x, master.getY(), z, true)) break;
                }
            }
        }

        @Override public void stop() { master = null; sheep.getNavigation().stop(); }
    }

    static class DefendMasterGoal extends TargetGoal {
        private final GreatSheepEntity sheep;
        private LivingEntity candidate;
        private int seenHurt, seenAttack;

        DefendMasterGoal(GreatSheepEntity s) {
            super(s, false);
            this.sheep = s;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override public boolean canUse() {
            Player m = sheep.getMaster();
            if (m == null) return false;
            LivingEntity hurtBy = m.getLastHurtByMob();
            if (hurtBy != null && m.getLastHurtByMobTimestamp() != seenHurt && valid(hurtBy, false)) {
                seenHurt = m.getLastHurtByMobTimestamp();
                candidate = hurtBy;
                return true;
            }
            LivingEntity hit = m.getLastHurtMob();
            if (hit != null && m.getLastHurtMobTimestamp() != seenAttack && valid(hit, true)) {
                seenAttack = m.getLastHurtMobTimestamp();
                candidate = hit;
                return true;
            }
            return false;
        }

        private boolean valid(LivingEntity e, boolean mustBeEnemy) {
            if (e == sheep || e instanceof Player || !e.isAlive()) return false;
            if (e instanceof TamableAnimal t && t.isTame()) return false;
            if (e instanceof GreatSheepEntity) return false;
            return !mustBeEnemy || e instanceof Enemy;
        }

        @Override public void start() {
            sheep.setTarget(candidate);
            super.start();
        }
    }
}
