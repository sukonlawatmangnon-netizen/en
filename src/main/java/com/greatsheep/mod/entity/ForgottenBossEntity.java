package com.greatsheep.mod.entity;

import com.greatsheep.mod.GreatSheepData;
import com.greatsheep.mod.ModEntities;
import com.greatsheep.mod.ModItems;
import com.greatsheep.mod.client.ClientBossHooks;
import com.greatsheep.mod.util.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * The Forgotten Great One - three-phase boss born from the betrayed companion sheep.
 * Phase 1: Golem-shaped sheep.   Phase 2: Ancient Guardian (giant quadruped).   Phase 3: True form (colossus).
 * Health is tracked in a custom pool (vanilla max-health is capped at 1024).
 */
public class ForgottenBossEntity extends PathfinderMob {
    // -------------------------------------------------- tuning (edit and rebuild to taste)
    public static final float[] MAX_POOL = {0, 600F, 5000F, 20000F};
    /** Max damage a single hit can deal (so any weapon "lands" but nothing one-shots the boss). */
    public static final float[] HIT_CAP = {0, 200F, 150F, 120F};
    public static final float[] DAMAGE_TAKEN = {0, 1.0F, 0.85F, 0.75F};
    public static final float[] REGEN_PER_TICK = {0, 0.3F, 1.0F, 2.0F};
    public static final float[] SPEED = {0, 0.17F, 0.30F, 0.13F};
    public static final float[] STEP = {0, 1.2F, 3.5F, 8.0F};
    public static final float[] WIDTH = {0, 1.9F, 6.5F, 10.0F};
    public static final float[] HEIGHT = {0, 2.9F, 8.5F, 30.0F};
    public static final float[] SCALE = {0, 1.0F, 4.5F, 8.8F};
    public static final double[] REACH = {0, 4.5, 11.0, 19.0};

    // animation ids (shared with models)
    public static final int ANIM_IDLE = 0, ANIM_SLAM = 1, ANIM_CHARGE_WIND = 2, ANIM_CHARGE = 3, ANIM_STUN = 4,
            ANIM_GORE = 5, ANIM_ROAR = 6, ANIM_STOMP = 7, ANIM_CLAW = 8, ANIM_GAZE = 9, ANIM_GRAVITY = 10,
            ANIM_ULT = 11, ANIM_EXHAUST = 12, ANIM_DEATH = 13, ANIM_PILLARS = 14, ANIM_TRIPLE = 15;

    private static final int A_SLAM = 1, A_CHARGE = 2, A_GORE = 3, A_SUMMON = 4, A_PILLARS = 5, A_STOMP = 6,
            A_CLAW = 7, A_GAZE = 8, A_GRAVITY = 9, A_ULT = 10, A_DOMINION = 11;

    private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(ForgottenBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM = SynchedEntityData.defineId(ForgottenBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLAGS = SynchedEntityData.defineId(ForgottenBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SHAKE = SynchedEntityData.defineId(ForgottenBossEntity.class, EntityDataSerializers.INT);
    private static final int F_DOMAIN = 1, F_EXHAUSTED = 2, F_SHIELD = 4, F_TRANSFORM = 8, F_INTRO = 16;

    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.empty(),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_20);

    // client
    public int animTime;
    // server state
    private float pool = MAX_POOL[1];
    private int introTicks, transformTicks, nextPhase, attackId, attackTick, cooldown = 40, stunTicks, lastHurtTick;
    private int summonCd = 200, pillarCd = 300, gazeCd = 200, gravCd = 300, domainCd = 0, domainTicks, exhaustTicks;
    private int ultStage, chargeDur;
    private Vec3 chargeDir = Vec3.ZERO, gazeDir = Vec3.ZERO, domainCenter = Vec3.ZERO;
    private final Set<UUID> hitSet = new HashSet<>();
    private final Map<UUID, Integer> attackers = new HashMap<>();
    private final List<Wave> waves = new ArrayList<>();
    private final List<Strike> strikes = new ArrayList<>();
    private boolean spoke50, spoke25;

    public ForgottenBossEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createBossAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.17D)
                .add(Attributes.ATTACK_DAMAGE, 30.0D)
                .add(Attributes.FOLLOW_RANGE, 128.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ARMOR, 20.0D);
    }

    // ------------------------------------------------------------------ data
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_PHASE, 1);
        entityData.define(DATA_ANIM, 0);
        entityData.define(DATA_FLAGS, 0);
        entityData.define(DATA_SHAKE, 0);
    }

    public int getPhase() { return Mth.clamp(entityData.get(DATA_PHASE), 1, 3); }
    public int getAnim() { return entityData.get(DATA_ANIM); }
    public int getShake() { return entityData.get(DATA_SHAKE); }
    private void setAnim(int a) { entityData.set(DATA_ANIM, a); }
    public boolean hasFlag(int f) { return (entityData.get(DATA_FLAGS) & f) != 0; }
    private void setFlag(int f, boolean on) {
        int v = entityData.get(DATA_FLAGS);
        entityData.set(DATA_FLAGS, on ? (v | f) : (v & ~f));
    }
    public boolean isDomain() { return hasFlag(F_DOMAIN); }
    public boolean isExhausted() { return hasFlag(F_EXHAUSTED); }
    public boolean isShielded() { return hasFlag(F_SHIELD); }
    public boolean isTransforming() { return hasFlag(F_TRANSFORM); }
    public boolean isIntro() { return hasFlag(F_INTRO); }
    public float getHealthFraction() { return Mth.clamp(getHealth() / 1000.0F, 0, 1); }
    public static float scaleFor(int phase) { return SCALE[Mth.clamp(phase, 1, 3)]; }

    private void shake(int ticks) { if (ticks > getShake()) entityData.set(DATA_SHAKE, ticks); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key.equals(DATA_PHASE)) refreshDimensions();
        if (key.equals(DATA_ANIM)) animTime = 0;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        int p = getPhase();
        return EntityDimensions.scalable(WIDTH[p], HEIGHT[p]);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dims) { return dims.height * 0.82F; }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("Phase", getPhase());
        t.putFloat("Pool", pool);
        t.putInt("Ult", ultStage);
        t.putInt("Intro", introTicks);
        t.putInt("Transform", transformTicks);
        t.putInt("NextPhase", nextPhase);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        int p = Mth.clamp(t.getInt("Phase"), 1, 3);
        entityData.set(DATA_PHASE, p);
        pool = t.contains("Pool") ? t.getFloat("Pool") : MAX_POOL[p];
        ultStage = t.getInt("Ult");
        introTicks = t.getInt("Intro");
        transformTicks = t.getInt("Transform");
        nextPhase = t.getInt("NextPhase");
        applyPhaseStats(false);
    }

    // ------------------------------------------------------------------ phase handling
    /** Begin the fight as phase 1 with a cinematic intro. */
    public void beginFight() {
        entityData.set(DATA_PHASE, 1);
        pool = MAX_POOL[1];
        introTicks = 100;
        setFlag(F_INTRO, true);
        applyPhaseStats(true);
    }

    /** Debug / command entry: jump straight into a phase. */
    public void forcePhase(int p) {
        entityData.set(DATA_PHASE, Mth.clamp(p, 1, 3));
        pool = MAX_POOL[getPhase()];
        introTicks = 0; transformTicks = 0;
        setFlag(F_INTRO, false); setFlag(F_TRANSFORM, false);
        applyPhaseStats(true);
        if (!level().isClientSide) {
            if (getPhase() == 2) { clearSpace(); }
            if (getPhase() == 3) { clearSpace(); hunt(); }
        }
    }

    private void applyPhaseStats(boolean refill) {
        int p = getPhase();
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SPEED[p]);
        setMaxUpStep(STEP[p]);
        refreshDimensions();
        bossEvent.setName(Component.translatable("boss.greatsheep.phase" + p)
                .withStyle(p == 3 ? ChatFormatting.DARK_RED : p == 2 ? ChatFormatting.AQUA : ChatFormatting.GOLD, ChatFormatting.BOLD));
        bossEvent.setColor(p == 3 ? BossEvent.BossBarColor.RED : p == 2 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.YELLOW);
        bossEvent.setDarkenScreen(p == 3);
        bossEvent.setCreateWorldFog(p >= 2);
        syncHealth();
    }

    private void syncHealth() {
        float frac = pool / MAX_POOL[getPhase()];
        setHealth(Math.max(0.5F, 1000.0F * Mth.clamp(frac, 0, 1)));
    }

    private ServerLevel sl() { return (ServerLevel) level(); }

    // ------------------------------------------------------------------ invulnerability / damage
    @Override
    public boolean isInvulnerableTo(DamageSource src) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        // environment never hurts it; only real attackers
        return src.getEntity() == null && src.getDirectEntity() == null;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide || isRemoved() || isDeadOrDying()) return false;
        boolean force = src.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!force) {
            if (isInvulnerableTo(src)) return false;
            if (introTicks > 0 || transformTicks > 0) return false;
            Entity att = src.getEntity();
            if (att instanceof ForgottenBossEntity || att instanceof SpiritMinionEntity) return false;
            if (att instanceof LivingEntity le) {
                attackers.put(le.getUUID(), tickCount);
                setLastHurtByMob(le);
            }
        }
        int p = getPhase();
        float dmg;
        if (force) {
            dmg = pool;
        } else {
            dmg = Math.min(amount, HIT_CAP[p]) * DAMAGE_TAKEN[p];
            if (isShielded()) dmg *= 0.25F;
            if (stunTicks > 0 || isExhausted()) dmg *= 1.5F;
        }
        if (dmg <= 0) return false;
        pool -= dmg;
        lastHurtTick = tickCount;
        hurtTime = hurtDuration = 8;
        level().broadcastEntityEvent(this, (byte) 2);
        if (random.nextInt(3) == 0) Fx.sound(sl(), getX(), getY() + getBbHeight() * 0.5, getZ(), SoundEvents.RAVAGER_HURT, 2.0F, 0.5F);
        syncHealth();
        if (pool <= 0) {
            pool = 0;
            onPoolDepleted(src);
        } else {
            float frac = pool / MAX_POOL[p];
            if (p == 3 && frac < 0.5F && !spoke50) { spoke50 = true; say("speech.greatsheep.low"); }
            if (p == 3 && frac < 0.25F && !spoke25) { spoke25 = true; say("speech.greatsheep.low2"); }
        }
        return true;
    }

    @Override public void knockback(double s, double x, double z) { }
    @Override public void push(double x, double y, double z) { }
    @Override public boolean isPushable() { return false; }
    @Override public boolean causeFallDamage(float a, float b, DamageSource s) { return false; }
    @Override public boolean canBeAffected(MobEffectInstance e) { return false; }
    @Override public boolean canChangeDimensions() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean isPersistenceRequired() { return true; }
    @Override public MobType getMobType() { return MobType.UNDEFINED; }
    @Override public boolean canBeLeashed(Player p) { return false; }
    @Override protected void dropAllDeathLoot(DamageSource s) { }
    @Override public boolean isInWall() { return false; }
    @Override public float getVoicePitch() { return 0.5F; }
    @Override protected float getSoundVolume() { return 4.0F; }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return getPhase() == 1 ? SoundEvents.SHEEP_AMBIENT : SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (getPhase() == 3) playSound(SoundEvents.WARDEN_STEP, 6.0F, 0.5F);
        else if (getPhase() == 2) playSound(SoundEvents.RAVAGER_STEP, 3.0F, 0.6F);
        else playSound(SoundEvents.IRON_GOLEM_STEP, 1.5F, 0.7F);
    }

    // ------------------------------------------------------------------ boss bar
    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bossEvent.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); }

    @Override
    public void remove(RemovalReason reason) {
        bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    // ------------------------------------------------------------------ speech
    private void say(String key) {
        if (level().isClientSide) return;
        Component msg = Component.empty()
                .append(Component.translatable("boss.greatsheep.phase" + getPhase()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" ❯ ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable(key).withStyle(getPhase() == 3 ? ChatFormatting.RED : ChatFormatting.YELLOW, ChatFormatting.ITALIC));
        sl().getServer().getPlayerList().broadcastSystemMessage(msg, false);
    }

    private void titleAll(String title, String sub, ChatFormatting color) {
        for (ServerPlayer sp : sl().players()) {
            if (sp.distanceToSqr(this) < 300 * 300)
                Fx.title(sp, Component.translatable(title).withStyle(color, ChatFormatting.BOLD),
                        Component.translatable(sub).withStyle(ChatFormatting.GRAY), 10, 60, 20);
        }
    }

    // ------------------------------------------------------------------ main ticking
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            animTime++;
            ClientBossHooks.tick(this);
        } else {
            serverTick();
        }
    }

    private void serverTick() {
        ServerLevel level = sl();
        int p = getPhase();
        bossEvent.setProgress(Mth.clamp(pool / MAX_POOL[p], 0, 1));
        if (tickCount % 20 == 0) {
            for (ServerPlayer sp : level.players()) {
                if (sp.distanceToSqr(this) < 180 * 180) bossEvent.addPlayer(sp);
                else bossEvent.removePlayer(sp);
            }
            attackers.values().removeIf(t -> tickCount - t > 600);
        }
        if (getShake() > 0) entityData.set(DATA_SHAKE, getShake() - 1);
        tickWaves();
        tickStrikes();
        if (isDeadOrDying()) return;

        if (summonCd > 0) summonCd--;
        if (pillarCd > 0) pillarCd--;
        if (gazeCd > 0) gazeCd--;
        if (gravCd > 0) gravCd--;
        if (domainCd > 0) domainCd--;

        if (introTicks > 0) { tickIntro(); return; }
        if (transformTicks > 0) { tickTransform(); return; }

        aura();
        if (tickCount - lastHurtTick > 100 && !isShielded()) {
            pool = Math.min(MAX_POOL[p], pool + REGEN_PER_TICK[p]);
            if (tickCount % 10 == 0) syncHealth();
        }
        if (p >= 2 && tickCount % 10 == 0) smashBlocks();
        if (p == 3 && tickCount % 40 == 0) hunt();
        if (domainTicks > 0) tickDomain();
        if (p == 3 && getDeltaMovement().horizontalDistanceSqr() > 0.004 && tickCount % 22 == 0) {
            shake(8);
            Fx.p(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.2, getZ(), 6, 4, 0.1, 4, 0.02);
        }
    }

    // ------------------------------------------------------------------ intro / transform
    private void tickIntro() {
        if (getPhase() == 3) { tickIntro3(); return; }
        ServerLevel level = sl();
        int t = 100 - introTicks;
        setDeltaMovement(0, getDeltaMovement().y, 0);
        setAnim(ANIM_ROAR);
        if (t == 0) {
            say("speech.greatsheep.intro1");
            Fx.sound(level, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, 3.0F, 0.6F);
        }
        if (t == 30) say("speech.greatsheep.intro2");
        if (t == 60) {
            say("speech.greatsheep.p1.start");
            spawnBolt(getX() + 2, getZ());
            spawnBolt(getX() - 2, getZ() + 2);
            Fx.sound(level, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.7F);
            shake(40);
        }
        // converging light + red mist
        for (int i = 0; i < 6; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 6 - t * 0.05;
            Fx.p(level, Fx.dust2(1.0F, 0.85F, 0.3F, 0.8F, 0.1F, 0.1F, 1.4F), getX() + Math.cos(a) * r, getY() + random.nextDouble() * 3, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
        Fx.p(level, ParticleTypes.SMOKE, getX(), getY() + 1, getZ(), 4, 0.5, 1, 0.5, 0.03);
        if (--introTicks <= 0) {
            setFlag(F_INTRO, false);
            setAnim(ANIM_IDLE);
            titleAll("title.greatsheep.p1", "title.greatsheep.p1.sub", ChatFormatting.GOLD);
            Fx.sound(level, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.9F);
        }
    }

    private void startTransform(int next) {
        nextPhase = next;
        transformTicks = next == 2 ? 120 : 70;
        setFlag(F_TRANSFORM, true);
        attackId = 0;
        stunTicks = 0;
        exhaustTicks = 0;
        setFlag(F_EXHAUSTED, false);
        setFlag(F_SHIELD, false);
        domainTicks = 0;
        setFlag(F_DOMAIN, false);
        setAnim(ANIM_ROAR);
        pool = 1;
        syncHealth();
        say(next == 2 ? "speech.greatsheep.p1to2" : "speech.greatsheep.p2to3");
        Fx.sound(sl(), getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, 5.0F, 0.5F);
        shake(60);
    }

    private void tickTransform() {
        ServerLevel level = sl();
        int total = nextPhase == 2 ? 120 : 70;
        int t = total - transformTicks;
        setDeltaMovement(0, getDeltaMovement().y, 0);
        double h = getBbHeight();
        // rising spiral of energy
        for (int i = 0; i < 10; i++) {
            double a = t * 0.35 + i * 0.63;
            double r = getBbWidth() * (0.6 + 0.15 * Math.sin(t * 0.2 + i));
            double y = (t * 0.045 * h * 0.18 + i * h * 0.1) % h;
            Fx.p(level, Fx.dust2(1.0F, 0.9F, 0.4F, nextPhase == 2 ? 0.2F : 0.9F, nextPhase == 2 ? 0.8F : 0.05F, 1.0F, 1.6F),
                    getX() + Math.cos(a) * r, getY() + y, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
        if (t % 10 == 0) shake(14);
        if (nextPhase == 2) {
            if (t == 20 || t == 60 || t == 100) spawnBolt(getX() + (random.nextDouble() - 0.5) * 8, getZ() + (random.nextDouble() - 0.5) * 8);
            if (t == 40) {
                Fx.sound(level, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, 4.0F, 0.6F);
                Fx.ring(level, ParticleTypes.END_ROD, position(), 6, 40, 0.5, 0.05);
            }
        } else {
            if (t == 15 || t == 40 || t == 60) spawnBolt(getX() + (random.nextDouble() - 0.5) * 16, getZ() + (random.nextDouble() - 0.5) * 16);
            if (t == 30) {
                Fx.sound(level, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, 6.0F, 0.5F);
                Fx.ring(level, ParticleTypes.END_ROD, position(), 8, 50, 0.5, 0.08);
            }
        }
        if (--transformTicks <= 0) finishTransform();
    }

    private void finishTransform() {
        ServerLevel level = sl();
        setFlag(F_TRANSFORM, false);
        entityData.set(DATA_PHASE, nextPhase);
        pool = MAX_POOL[nextPhase];
        applyPhaseStats(true);
        clearSpace();
        setAnim(ANIM_IDLE);
        cooldown = 50;
        lastHurtTick = tickCount;
        Fx.sound(level, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, 6.0F, nextPhase == 2 ? 0.6F : 0.35F);
        Fx.sound(level, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, 6.0F, 0.5F);
        Fx.p(level, ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + getBbHeight() * 0.3, getZ(), 6, getBbWidth() * 0.4, 2, getBbWidth() * 0.4, 0);
        Fx.p(level, ParticleTypes.FLASH, getX(), getY() + getBbHeight() * 0.5, getZ(), 8, getBbWidth() * 0.4, 2, getBbWidth() * 0.4, 0);
        shake(80);
        if (nextPhase == 2) {
            level.setDayTime(18000 + (level.getDayTime() / 24000L) * 24000L); // midnight
            say("speech.greatsheep.p2.start");
            titleAll("title.greatsheep.p2", "title.greatsheep.p2.sub", ChatFormatting.AQUA);
        } else {
            level.setWeatherParameters(0, 24000, true, true);
            titleAll("title.greatsheep.p3", "title.greatsheep.p3.sub", ChatFormatting.DARK_RED);
            introTicks = 150;
            setFlag(F_INTRO, true);
            setAnim(ANIM_TRIPLE);
        }
    }

    /** True form awakening: three earth-shaking stomps, then every creature turns on the intruders. */
    private void tickIntro3() {
        ServerLevel level = sl();
        int t = 150 - introTicks;
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (t == 8) say("speech.greatsheep.p3.start");
        if (t == 24 || t == 74 || t == 124) {
            shake(80);
            Vec3 c = position();
            Fx.sound(level, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, 8.0F, 0.35F);
            Fx.sound(level, c.x, c.y, c.z, SoundEvents.WARDEN_ATTACK_IMPACT, 8.0F, 0.4F);
            Fx.sound(level, c.x, c.y, c.z, SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0F, 0.5F);
            waves.add(new Wave(c, 1.3, 80, 14, 0, 3.4, t == 124 ? 0x00FF2020 : 0x00FFB030, 0));
            Fx.p(level, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 4, 8, 0.5, 8, 0);
            Fx.p(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 1, c.z, 40, 8, 0.5, 8, 0.05);
            for (int i = 0; i < 3; i++) spawnBolt(c.x + (random.nextDouble() - 0.5) * 50, c.z + (random.nextDouble() - 0.5) * 50);
            for (LivingEntity e : victims(20)) {
                Vec3 d = e.position().subtract(c);
                Vec3 n = new Vec3(d.x, 0, d.z).normalize();
                knock(e, n.x, n.z, 1.8, 0.8);
            }
        }
        if (t == 100) say("speech.greatsheep.p3.hunt");
        if (t % 5 == 0) Fx.p(level, ParticleTypes.ASH, getX(), getY() + 10, getZ(), 30, 10, 12, 10, 0.02);
        if (t == 128) hunt();
        if (--introTicks <= 0) {
            setFlag(F_INTRO, false);
            setAnim(ANIM_IDLE);
            hunt();
        }
    }

    /** Make room for the new, bigger body. */
    private void clearSpace() {
        ServerLevel level = sl();
        AABB box = getDimensions(Pose.STANDING).makeBoundingBox(position());
        if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            carve(box.inflate(0.4, 0, 0.4), 0);
        } else {
            for (int i = 0; i < 40 && !level.noCollision(this, getDimensions(Pose.STANDING).makeBoundingBox(position())); i++) {
                setPos(getX(), getY() + 1, getZ());
            }
        }
    }

    private void carve(AABB box, double yStart) {
        ServerLevel level = sl();
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        int minY = Mth.floor(getY() + yStart), maxY = Mth.floor(box.maxY);
        int cnt = 0;
        for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++)
            for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++)
                for (int y = minY; y <= maxY; y++) {
                    mp.set(x, y, z);
                    BlockState st = level.getBlockState(mp);
                    if (st.isAir()) continue;
                    if (st.getDestroySpeed(level, mp) < 0) continue;
                    level.setBlock(mp, Blocks.AIR.defaultBlockState(), 18);
                    cnt++;
                }
        if (cnt > 0 && level.random.nextInt(2) == 0)
            Fx.sound(level, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, 2.0F, 0.6F);
    }

    private void smashBlocks() {
        if (!sl().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        carve(getBoundingBox().inflate(0.2, 0, 0.2), 0.7);
    }

    // ------------------------------------------------------------------ helpers
    private boolean isAlly(Entity e) {
        return e instanceof ForgottenBossEntity || e instanceof SpiritMinionEntity || e instanceof GreatSheepEntity;
    }

    private boolean canHarm(LivingEntity e) {
        if (e == this || !e.isAlive() || isAlly(e) || e instanceof ArmorStand) return false;
        if (e instanceof Sheep sh && sh.hasCustomName() && e.getType() == EntityType.SHEEP) return false; // memorial sheep
        return !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    private double hDist(Entity t) {
        double dx = t.getX() - getX(), dz = t.getZ() - getZ();
        return Math.sqrt(dx * dx + dz * dz) - getBbWidth() * 0.5;
    }

    private void face(LivingEntity t, float maxTurn) {
        if (t == null) return;
        double dx = t.getX() - getX(), dz = t.getZ() - getZ();
        float want = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float yaw = Mth.approachDegrees(getYRot(), want, maxTurn);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        getLookControl().setLookAt(t, 30, 30);
    }

    private void harm(LivingEntity e, float dmg, double pierce) {
        if (!canHarm(e)) return;
        float amt = dmg;
        DamageSource src = damageSources().mobAttack(this);
        if (pierce > 0) {
            float armor = e.getArmorValue();
            float tough = (float) e.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            amt = CombatRules.getDamageAfterAbsorb(dmg, armor * (float) (1 - pierce), tough * (float) (1 - pierce));
            src = damageSources().indirectMagic(this, this);
        }
        e.invulnerableTime = 0;
        e.hurt(src, amt);
    }

    private void knock(LivingEntity e, double dx, double dz, double h, double v) {
        e.setDeltaMovement(dx * h, v, dz * h);
        e.hurtMarked = true;
    }

    private void cone(double reach, double cosMin, float dmg, double kb, double pierce, float nonPlayerDmg) {
        Vec3 fwd = Vec3.directionFromRotation(0, getYRot());
        AABB box = getBoundingBox().inflate(reach, reach * 0.6, reach);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, this::canHarm)) {
            Vec3 d = e.position().subtract(position());
            double hd = Math.sqrt(d.x * d.x + d.z * d.z);
            if (hd - getBbWidth() * 0.5 > reach) continue;
            Vec3 n = new Vec3(d.x, 0, d.z).normalize();
            if (hd > getBbWidth() * 0.5 && n.dot(fwd) < cosMin) continue;
            harm(e, e instanceof Player ? dmg : nonPlayerDmg, pierce);
            knock(e, n.x, n.z, kb, 0.35 + kb * 0.2);
        }
    }

    private List<LivingEntity> victims(double radius) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, radius, radius), this::canHarm);
    }

    private void spawnBolt(double x, double z) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level());
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.moveTo(x, getY(), z);
            level().addFreshEntity(bolt);
        }
    }

    private int minionCount() {
        return level().getEntitiesOfClass(SpiritMinionEntity.class, getBoundingBox().inflate(200)).size();
    }

    // ------------------------------------------------------------------ targeting
    private void pickTarget() {
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(90, 60, 90), this::canHarm)) {
            boolean attacker = attackers.containsKey(e.getUUID());
            if (!(e instanceof Player) && !attacker) continue;
            double d = hDist(e);
            double score = attacker ? d * 0.6 : d;
            if (e instanceof Player) score += 0; else score += 2;
            if (score < bestScore) { bestScore = score; best = e; }
        }
        setTarget(best);
    }

    // ------------------------------------------------------------------ AI
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isDeadOrDying() || introTicks > 0 || transformTicks > 0) return;
        int p = getPhase();
        if (tickCount % 10 == 0 || getTarget() == null || !getTarget().isAlive()) pickTarget();
        LivingEntity t = getTarget();

        if (exhaustTicks > 0) {
            if (--exhaustTicks == 0) { setFlag(F_EXHAUSTED, false); setAnim(ANIM_IDLE); }
            return;
        }
        if (stunTicks > 0) {
            if (--stunTicks == 0) setAnim(ANIM_IDLE);
            return;
        }
        if (t == null) { if (attackId != 0) endAttack(10); return; }

        if (attackId != 0) { tickAttack(t); return; }
        if (cooldown > 0) cooldown--;
        double d = hDist(t);
        if (cooldown <= 0) chooseAttack(t, d);
        if (attackId == 0) {
            double stop = p == 1 ? 2.0 : p == 2 ? 6.0 : 11.0;
            if (d > stop) getMoveControl().setWantedPosition(t.getX(), t.getY(), t.getZ(), 1.0);
            else face(t, 8);
        }
    }

    private void chooseAttack(LivingEntity t, double d) {
        int p = getPhase();
        float frac = pool / MAX_POOL[p];
        int pick = 0;
        if (p == 1) {
            if (d > 8 && random.nextInt(3) != 0) pick = A_CHARGE;
            else if (d < 6) pick = random.nextInt(4) == 0 ? A_CHARGE : A_SLAM;
            else if (d < 14 && random.nextInt(2) == 0) pick = A_CHARGE;
        } else if (p == 2) {
            if (frac < 0.66F && domainCd <= 0 && domainTicks <= 0) pick = A_DOMINION;
            else if (summonCd <= 0 && minionCount() < 3) pick = A_SUMMON;
            else if (pillarCd <= 0 && (d > 12 || random.nextInt(3) == 0)) pick = A_PILLARS;
            else if (d > 20 && random.nextInt(3) == 0) pick = A_CHARGE;
            else if (d < 13) pick = A_GORE;
        } else {
            float[] th = {0.75F, 0.45F, 0.2F};
            if (ultStage < 3 && frac < th[ultStage]) { ultStage++; pick = A_ULT; }
            else if (summonCd <= 0 && minionCount() < 4) pick = A_SUMMON;
            else if (gazeCd <= 0 && d > 12) pick = A_GAZE;
            else if (pillarCd <= 0 && random.nextInt(2) == 0) pick = A_PILLARS;
            else if (d < 22) {
                int r = random.nextInt(10);
                if (gravCd <= 0 && r < 3) pick = A_GRAVITY;
                else if (r < 6) pick = A_CLAW;
                else pick = A_STOMP;
            } else if (d > 32 && gazeCd <= 0) pick = A_GAZE;
        }
        if (pick != 0) beginAttack(pick);
    }

    private void beginAttack(int id) {
        attackId = id;
        attackTick = 0;
        hitSet.clear();
        int anim = switch (id) {
            case A_SLAM -> ANIM_SLAM;
            case A_CHARGE -> ANIM_CHARGE_WIND;
            case A_GORE -> ANIM_GORE;
            case A_SUMMON, A_DOMINION -> ANIM_ROAR;
            case A_PILLARS -> ANIM_PILLARS;
            case A_STOMP -> ANIM_STOMP;
            case A_CLAW -> ANIM_CLAW;
            case A_GAZE -> ANIM_GAZE;
            case A_GRAVITY -> ANIM_GRAVITY;
            case A_ULT -> ANIM_ULT;
            default -> ANIM_IDLE;
        };
        setAnim(anim);
    }

    private void endAttack(int cd) {
        attackId = 0;
        attackTick = 0;
        setAnim(ANIM_IDLE);
        setFlag(F_SHIELD, false);
        cooldown = isDomain() || getPhase() == 3 ? Math.max(4, cd / 2) : cd;
    }

    private void tickAttack(LivingEntity t) {
        ServerLevel level = sl();
        int p = getPhase();
        int at = ++attackTick;
        Vec3 c = position();
        switch (attackId) {
            case A_SLAM -> {
                face(t, 25);
                if (at == 1) Fx.sound(level, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, 2.0F, 0.5F);
                if (at == 12) {
                    cone(REACH[1], 0.2, 32, 1.5, 0, 150);
                    shake(10);
                    Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(3.0);
                    Fx.p(level, ParticleTypes.EXPLOSION, c.x + f.x, c.y + 0.3, c.z + f.z, 2, 0.6, 0.1, 0.6, 0);
                    Fx.ring(level, Fx.dust(1.0F, 0.8F, 0.3F, 1.5F), c.add(f), 2.5, 24, 0.2, 0.04);
                    Fx.sound(level, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, 2.0F, 0.5F);
                }
                if (at >= 26) endAttack(28);
            }
            case A_CHARGE -> tickCharge(t, level, p, at);
            case A_GORE -> {
                face(t, 18);
                if (at == 1) Fx.sound(level, c.x, c.y, c.z, SoundEvents.RAVAGER_ROAR, 4.0F, 0.5F);
                if (at == 14) {
                    cone(REACH[2], 0.1, 52, 2.2, 0, 500);
                    shake(25);
                    Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(getBbWidth() * 0.9);
                    Fx.p(level, ParticleTypes.SWEEP_ATTACK, c.x + f.x, c.y + 3, c.z + f.z, 6, 3, 1.5, 3, 0);
                    Fx.p(level, ParticleTypes.END_ROD, c.x + f.x, c.y + 3, c.z + f.z, 40, 3, 2, 3, 0.2);
                    Fx.sound(level, c.x, c.y, c.z, SoundEvents.WARDEN_ATTACK_IMPACT, 4.0F, 0.6F);
                }
                if (at >= 30) endAttack(26);
            }
            case A_SUMMON -> {
                if (at == 1) Fx.sound(level, c.x, c.y, c.z, SoundEvents.WARDEN_ROAR, 5.0F, 0.6F);
                if (at < 32) Fx.ring(level, Fx.dust2(0.4F, 0.9F, 1.0F, 0.1F, 0.1F, 0.6F, 1.5F), c, 4 + at * 0.4, 20, 0.3, 0.12);
                if (at == 30) {
                    say("speech.greatsheep.summon");
                    int n = p == 2 ? 4 : 6;
                    for (int i = 0; i < n; i++) spawnMinion(t);
                    shake(30);
                }
                if (at >= 52) { summonCd = p == 2 ? 600 : 700; endAttack(30); }
            }
            case A_PILLARS -> {
                face(t, 12);
                if (at == 1) Fx.sound(level, c.x, c.y, c.z, SoundEvents.BEACON_POWER_SELECT, 5.0F, 0.5F);
                if (at == 6) {
                    int extra = p == 2 ? 4 : 10;
                    for (LivingEntity e : victims(90)) {
                        if (e instanceof Player || attackers.containsKey(e.getUUID()))
                            strikes.add(new Strike(e.position(), tickCount + 38, p == 2 ? 38 : 55, p == 2 ? 3.5 : 5.5));
                    }
                    for (int i = 0; i < extra; i++) {
                        double a = random.nextDouble() * Math.PI * 2, r = 8 + random.nextDouble() * 40;
                        strikes.add(new Strike(new Vec3(t.getX() + Math.cos(a) * r * 0.5, t.getY(), t.getZ() + Math.sin(a) * r * 0.5),
                                tickCount + 30 + random.nextInt(25), p == 2 ? 38 : 55, p == 2 ? 3.5 : 5.5));
                    }
                }
                if (at >= 50) { pillarCd = p == 2 ? 360 : 300; endAttack(40); }
            }
            case A_STOMP -> {
                face(t, 6);
                if (at == 1) Fx.sound(level, c.x, c.y, c.z, SoundEvents.RAVAGER_ROAR, 6.0F, 0.4F);
                if (at == 24) {
                    shake(60);
                    waves.add(new Wave(c, 1.4, 75, 34, 0, 3.4, 0x00FFB030, 0));
                    for (LivingEntity e : victims(16)) {
                        Vec3 d = e.position().subtract(c);
                        Vec3 n = new Vec3(d.x, 0, d.z).normalize();
                        harm(e, 30, 0);
                        knock(e, n.x, n.z, 2.0, 0.9);
                    }
                    Fx.sound(level, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, 8.0F, 0.35F);
                    Fx.sound(level, c.x, c.y, c.z, SoundEvents.WARDEN_ATTACK_IMPACT, 8.0F, 0.4F);
                    Fx.p(level, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 3, 8, 0.5, 8, 0);
                    Fx.p(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 1, c.z, 40, 8, 0.5, 8, 0.05);
                }
                if (at >= 44) endAttack(24);
            }
            case A_CLAW -> {
                face(t, 5);
                if (at == 1) Fx.sound(level, c.x, c.y, c.z, SoundEvents.RAVAGER_ATTACK, 6.0F, 0.4F);
                if (at >= 8 && at <= 56 && at % 4 == 0) {
                    cone(REACH[3], -0.2, 9, 0.5, 0, 120);
                    Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(getBbWidth() * 0.8 + 6);
                    double side = (at / 4 % 2 == 0 ? 1 : -1) * 4;
                    Vec3 r = new Vec3(-f.z, 0, f.x).normalize().scale(side);
                    Fx.p(level, ParticleTypes.SWEEP_ATTACK, c.x + f.x + r.x, c.y + 5 + random.nextDouble() * 5, c.z + f.z + r.z, 3, 3, 2, 3, 0);
                    Fx.p(level, ParticleTypes.CRIT, c.x + f.x, c.y + 6, c.z + f.z, 14, 5, 3, 5, 0.3);
                    Fx.sound(level, c.x + f.x, c.y + 3, c.z + f.z, SoundEvents.PLAYER_ATTACK_SWEEP, 4.0F, 0.5F);
                    shake(4);
                }
                if (at >= 66) endAttack(18);
            }
            case A_GAZE -> tickGaze(t, level, at);
            case A_GRAVITY -> {
                face(t, 8);
                Vec3 core = c.add(0, getBbHeight() * 0.45, 0);
                if (at == 1) {
                    Fx.sound(level, c.x, c.y, c.z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 6.0F, 0.4F);
                    say("speech.greatsheep.gravity");
                }
                if (at <= 50) {
                    for (LivingEntity e : victims(45)) {
                        Vec3 d = core.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
                        double len = Math.max(1, d.length());
                        Vec3 n = d.scale(1 / len);
                        double pull = Math.min(0.22, 0.05 + at * 0.003);
                        e.setDeltaMovement(e.getDeltaMovement().scale(0.85).add(n.scale(pull)));
                        e.hurtMarked = true;
                    }
                    for (int i = 0; i < 12; i++) {
                        double a = random.nextDouble() * Math.PI * 2, r = 20 + random.nextDouble() * 20;
                        Fx.p(level, Fx.dust2(0.4F, 0.1F, 0.7F, 0.0F, 0.0F, 0.0F, 2.0F), c.x + Math.cos(a) * r, c.y + random.nextDouble() * 20, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                    }
                    Fx.p(level, ParticleTypes.REVERSE_PORTAL, core.x, core.y, core.z, 40, 8, 8, 8, 0.4);
                    if (at % 8 == 0) shake(8);
                }
                if (at == 52) {
                    shake(70);
                    for (LivingEntity e : victims(20)) {
                        Vec3 d = e.position().subtract(c);
                        Vec3 n = new Vec3(d.x, 0, d.z).normalize();
                        harm(e, 42, 0.3);
                        knock(e, n.x, n.z, 2.8, 1.0);
                    }
                    waves.add(new Wave(c, 1.5, 55, 20, 0, 3.4, 0x00AA44FF, 0));
                    Fx.sound(level, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, 8.0F, 0.3F);
                    Fx.p(level, ParticleTypes.EXPLOSION_EMITTER, core.x, core.y, core.z, 5, 8, 8, 8, 0);
                    gravCd = 360;
                }
                if (at >= 72) endAttack(30);
            }
            case A_ULT -> tickUlt(t, level, at);
            case A_DOMINION -> {
                if (at == 1) {
                    Fx.sound(level, c.x, c.y, c.z, SoundEvents.END_PORTAL_SPAWN, 6.0F, 0.6F);
                    say("speech.greatsheep.p2.domain");
                }
                Fx.ring(level, ParticleTypes.PORTAL, c, 3 + at * 1.6, 40, 1, 0.1);
                if (at == 28) startDomain();
                if (at >= 44) endAttack(30);
            }
            default -> endAttack(10);
        }
    }

    private void spawnMinion(LivingEntity t) {
        SpiritMinionEntity m = ModEntities.SPIRIT_MINION.get().create(level());
        if (m == null) return;
        double a = random.nextDouble() * Math.PI * 2, r = getBbWidth() * 0.5 + 4 + random.nextDouble() * 6;
        m.moveTo(getX() + Math.cos(a) * r, getY() + 1 + random.nextDouble() * 3, getZ() + Math.sin(a) * r, random.nextFloat() * 360, 0);
        m.setBoss(getUUID());
        m.setTarget(t);
        level().addFreshEntity(m);
        Fx.p(sl(), ParticleTypes.SOUL_FIRE_FLAME, m.getX(), m.getY() + 1, m.getZ(), 25, 0.4, 1, 0.4, 0.05);
        Fx.p(sl(), ParticleTypes.END_ROD, m.getX(), m.getY() + 1, m.getZ(), 15, 0.4, 1, 0.4, 0.1);
    }

    private void tickCharge(LivingEntity t, ServerLevel level, int p, int at) {
        Vec3 c = position();
        int wind = p == 1 ? 36 : 30;
        double speed = p == 1 ? 0.95 : 1.25;
        int dur = p == 1 ? 26 : 34;
        if (at <= wind) {
            face(t, at < wind - 12 ? 25 : 0);
            if (at == wind - 12) {
                Vec3 d = t.position().subtract(c);
                chargeDir = new Vec3(d.x, 0, d.z).normalize();
                Fx.sound(level, c.x, c.y, c.z, SoundEvents.RAVAGER_ROAR, 4.0F, p == 1 ? 0.7F : 0.5F);
            }
            if (at >= wind - 12) {
                // danger line (dodge sideways!)
                for (double s = 2; s < speed * dur; s += 1.5)
                    Fx.p(level, Fx.dust(1.0F, 0.1F, 0.1F, 1.3F), c.x + chargeDir.x * s, c.y + 0.15, c.z + chargeDir.z * s, 1, 0.3, 0, 0.3, 0);
            }
            if (at % 6 == 0) {
                Fx.sound(level, c.x, c.y, c.z, SoundEvents.RAVAGER_STEP, 3.0F, 0.5F);
                Fx.p(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.1, c.z, 6, getBbWidth() * 0.4, 0, getBbWidth() * 0.4, 0.02);
                shake(4);
            }
            if (at == wind) setAnim(ANIM_CHARGE);
            return;
        }
        // dashing
        setYRot((float) (Mth.atan2(chargeDir.z, chargeDir.x) * (180 / Math.PI)) - 90.0F);
        yBodyRot = yHeadRot = getYRot();
        if (horizontalCollision && at > wind + 3) {
            stunTicks = p == 1 ? 80 : 50;
            attackId = 0;
            setAnim(ANIM_STUN);
            cooldown = 20;
            shake(40);
            Fx.sound(level, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, 5.0F, 0.5F);
            Fx.p(level, ParticleTypes.EXPLOSION_EMITTER, c.x + chargeDir.x * getBbWidth() * 0.6, c.y + 1, c.z + chargeDir.z * getBbWidth() * 0.6, 3, 1.5, 1, 1.5, 0);
            Fx.p(level, ParticleTypes.CRIT, c.x, c.y + 1.5, c.z, 40, 1.5, 1, 1.5, 0.5);
            if (p >= 2 && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) carve(getBoundingBox().inflate(2.0, 0, 2.0).move(chargeDir.scale(3)), 0.7);
            return;
        }
        setDeltaMovement(chargeDir.x * speed, getDeltaMovement().y, chargeDir.z * speed);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.6), this::canHarm)) {
            if (hitSet.add(e.getUUID())) {
                harm(e, e instanceof Player ? (p == 1 ? 34 : 62) : 600, 0);
                Vec3 side = new Vec3(-chargeDir.z, 0, chargeDir.x);
                double sgn = Math.signum(e.position().subtract(c).dot(side));
                Vec3 k = chargeDir.scale(1.6).add(side.scale(sgn * 0.8));
                knock(e, k.x, k.z, 1.2, 0.7);
                Fx.sound(level, e.getX(), e.getY(), e.getZ(), SoundEvents.WARDEN_ATTACK_IMPACT, 3.0F, 0.7F);
            }
        }
        Fx.p(level, ParticleTypes.CLOUD, c.x, c.y + 0.3, c.z, 8, getBbWidth() * 0.4, 0.1, getBbWidth() * 0.4, 0.05);
        Fx.p(level, Fx.dust2(1.0F, 0.8F, 0.3F, 1.0F, 0.1F, 0.1F, 2.0F), c.x - chargeDir.x, c.y + getBbHeight() * 0.4, c.z - chargeDir.z, 5, 0.5, getBbHeight() * 0.3, 0.5, 0);
        if (at - wind > dur) endAttack(40);
    }

    private void tickGaze(LivingEntity t, ServerLevel level, int at) {
        Vec3 eye = position().add(0, getBbHeight() * 0.8, 0).add(Vec3.directionFromRotation(0, getYRot()).scale(getBbWidth() * 0.4));
        if (at < 22) face(t, 8);
        if (at == 1) Fx.sound(level, eye.x, eye.y, eye.z, SoundEvents.BEACON_ACTIVATE, 8.0F, 0.4F);
        if (at == 22) {
            Vec3 aim = t.position().add(0, t.getBbHeight() * 0.5, 0).subtract(eye);
            gazeDir = aim.normalize();
        }
        for (int i = 0; i < 8; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            Fx.p(level, Fx.dust2(1.0F, 0.2F, 0.2F, 1.0F, 0.9F, 0.4F, 2.0F), eye.x + Math.cos(a) * 6, eye.y + (random.nextDouble() - 0.5) * 6, eye.z + Math.sin(a) * 6, 1, 0, 0, 0, 0);
        }
        if (at > 22 && at < 40) {
            Fx.line(level, Fx.dust(1.0F, 0.0F, 0.0F, 1.0F), eye, eye.add(gazeDir.scale(100)), 2.0, 0.1);
        }
        if (at == 40) {
            Vec3 end = eye.add(gazeDir.scale(110));
            shake(40);
            Fx.sound(level, eye.x, eye.y, eye.z, SoundEvents.WARDEN_SONIC_BOOM, 10.0F, 0.5F);
            Fx.sound(level, eye.x, eye.y, eye.z, SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0F, 0.6F);
            for (double s = 0; s < 110; s += 1.0) {
                Vec3 q = eye.add(gazeDir.scale(s));
                Fx.p(level, ParticleTypes.END_ROD, q.x, q.y, q.z, 3, 0.8, 0.8, 0.8, 0.05);
                Fx.p(level, Fx.dust2(1.0F, 0.9F, 0.5F, 1.0F, 0.1F, 0.1F, 3.0F), q.x, q.y, q.z, 4, 1.0, 1.0, 1.0, 0);
                if (((int) s) % 10 == 0) Fx.p(level, ParticleTypes.SONIC_BOOM, q.x, q.y, q.z, 1, 0, 0, 0, 0);
            }
            AABB box = new AABB(eye, end).inflate(4);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, this::canHarm)) {
                Vec3 pt = e.position().add(0, e.getBbHeight() / 2, 0);
                double u = Mth.clamp(pt.subtract(eye).dot(gazeDir), 0, 110);
                Vec3 closest = eye.add(gazeDir.scale(u));
                if (closest.distanceTo(pt) < 3.2 + e.getBbWidth()) {
                    harm(e, 70, 0.6); // armor-piercing: 60% of armor ignored
                    knock(e, gazeDir.x, gazeDir.z, 2.0, 0.5);
                }
            }
            gazeCd = 220;
        }
        if (at >= 58) endAttack(30);
    }

    private void tickUlt(LivingEntity t, ServerLevel level, int at) {
        Vec3 c = position();
        Vec3 core = c.add(0, getBbHeight() * 0.5, 0);
        face(t, 3);
        setFlag(F_SHIELD, at < 120);
        if (at == 1) {
            say("speech.greatsheep.p3.ult");
            titleAll("title.greatsheep.ult", "title.greatsheep.ult.sub", ChatFormatting.DARK_RED);
            Fx.sound(level, c.x, c.y, c.z, SoundEvents.ENDER_DRAGON_GROWL, 10.0F, 0.3F);
        }
        if (at < 120) {
            // gather every bit of power into the body
            for (int ring = 0; ring < 3; ring++) {
                double r = Math.max(2, 50 - at * 0.42 - ring * 5);
                for (int i = 0; i < 10; i++) {
                    double a = at * 0.12 + i * 0.628 + ring * 2;
                    Fx.p(level, Fx.dust2(1.0F, 0.85F, 0.3F, 0.7F, 0.05F, 0.05F, 2.5F),
                            c.x + Math.cos(a) * r, c.y + 1 + ring * 8, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            }
            Fx.p(level, ParticleTypes.END_ROD, core.x, core.y, core.z, 10, 6, 10, 6, 0.3);
            Fx.p(level, ParticleTypes.REVERSE_PORTAL, core.x, core.y, core.z, 30, 12, 14, 12, 0.5);
            if (at % 10 == 0) { shake(14 + at / 6); Fx.sound(level, c.x, c.y, c.z, SoundEvents.WARDEN_HEARTBEAT, 8.0F, 0.5F + at * 0.004F); }
            if (at % 30 == 0) spawnBolt(c.x + (random.nextDouble() - 0.5) * 60, c.z + (random.nextDouble() - 0.5) * 60);
            for (LivingEntity e : victims(60)) { // slight pull
                Vec3 d = c.subtract(e.position());
                Vec3 n = new Vec3(d.x, 0, d.z).normalize();
                e.setDeltaMovement(e.getDeltaMovement().add(n.scale(0.03)));
                e.hurtMarked = true;
            }
        }
        if (at == 120) {
            shake(120);
            Fx.sound(level, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, 12.0F, 0.3F);
            Fx.sound(level, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, 12.0F, 0.4F);
            Fx.sound(level, c.x, c.y, c.z, SoundEvents.LIGHTNING_BOLT_THUNDER, 12.0F, 0.4F);
            Fx.p(level, ParticleTypes.FLASH, core.x, core.y, core.z, 10, 6, 10, 6, 0);
            Fx.p(level, ParticleTypes.EXPLOSION_EMITTER, core.x, core.y, core.z, 10, 8, 12, 8, 0);
            waves.add(new Wave(c, 1.8, 120, 70, 0.4, 3.6, 0x00FFFFFF, 0));
            waves.add(new Wave(c, 1.8, 120, 70, 0.4, 3.6, 0x00FFAA30, 14));
            waves.add(new Wave(c, 1.8, 120, 70, 0.4, 3.6, 0x00FF2020, 28));
        }
        if (at >= 124) {
            exhaustTicks = 110;
            setFlag(F_EXHAUSTED, true);
            setFlag(F_SHIELD, false);
            attackId = 0;
            setAnim(ANIM_EXHAUST);
            say("speech.greatsheep.p3.exhaust");
            cooldown = 40;
        }
    }

    // ------------------------------------------------------------------ Void Dominion
    private void startDomain() {
        domainTicks = 520;
        domainCenter = position();
        setFlag(F_DOMAIN, true);
        domainCd = 900;
        sl().setDayTime(18000 + (sl().getDayTime() / 24000L) * 24000L);
        shake(40);
        Fx.sound(sl(), getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, 8.0F, 0.4F);
        Fx.p(sl(), ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 2, getZ(), 3, 6, 2, 6, 0);
    }

    private static final double DOMAIN_R = 42;

    private void tickDomain() {
        ServerLevel level = sl();
        int t = 520 - domainTicks;
        domainTicks--;
        // glowing void border
        if (tickCount % 2 == 0) {
            for (int i = 0; i < 48; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double y = domainCenter.y + random.nextDouble() * 14;
                Fx.p(level, random.nextInt(3) == 0 ? ParticleTypes.END_ROD : ParticleTypes.DRAGON_BREATH,
                        domainCenter.x + Math.cos(a) * DOMAIN_R, y, domainCenter.z + Math.sin(a) * DOMAIN_R, 0, 0, 0.05, 0, 1);
            }
            Fx.ring(level, Fx.dust(0.6F, 0.2F, 1.0F, 2.0F), domainCenter, DOMAIN_R, 72, 0.3, 0);
        }
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(this) > 120 * 120) continue;
            Fx.p(level, ParticleTypes.REVERSE_PORTAL, sp.getX(), sp.getY() + 1, sp.getZ(), 6, 6, 4, 6, 0.1);
            Vec3 d = sp.position().subtract(domainCenter);
            double hd = Math.sqrt(d.x * d.x + d.z * d.z);
            if (hd > DOMAIN_R && !sp.isCreative() && !sp.isSpectator()) {
                Vec3 n = new Vec3(-d.x, 0, -d.z).normalize();
                sp.setDeltaMovement(n.x * 1.1, 0.25, n.z * 1.1);
                sp.hurtMarked = true;
                if (tickCount % 10 == 0) {
                    sp.hurt(damageSources().indirectMagic(this, this), 12);
                    sp.displayClientMessage(Component.translatable("greatsheep.domain.warn").withStyle(ChatFormatting.DARK_PURPLE), true);
                }
            }
        }
        if (t > 30 && t % 70 == 0) {
            waves.add(new Wave(position(), 1.1, DOMAIN_R + 6, 30, 0, 1.8, 0x008030FF, 0));
            Fx.sound(level, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_CHARGE, 6.0F, 0.6F);
        }
        if (domainTicks <= 0) {
            setFlag(F_DOMAIN, false);
            Fx.sound(level, domainCenter.x, domainCenter.y, domainCenter.z, SoundEvents.END_PORTAL_SPAWN, 6.0F, 1.2F);
        }
    }

    // ------------------------------------------------------------------ waves & strikes
    private static class Wave {
        final Vec3 c; double r; final double speed, max; final float dmg; final double pierce, height;
        final int color; int delay; final Set<UUID> hit = new HashSet<>();
        Wave(Vec3 c, double speed, double max, float dmg, double pierce, double height, int color, int delay) {
            this.c = c; this.speed = speed; this.max = max; this.dmg = dmg; this.pierce = pierce;
            this.height = height; this.color = color; this.delay = delay;
        }
    }

    private record Strike(Vec3 pos, int fireTick, float dmg, double radius) { }

    private void tickWaves() {
        ServerLevel level = sl();
        Iterator<Wave> it = waves.iterator();
        while (it.hasNext()) {
            Wave w = it.next();
            if (w.delay > 0) { w.delay--; continue; }
            w.r += w.speed;
            if (w.r > w.max) { it.remove(); continue; }
            float cr = ((w.color >> 16) & 255) / 255F, cg = ((w.color >> 8) & 255) / 255F, cb = (w.color & 255) / 255F;
            int pts = (int) Mth.clamp(w.r * 2.4, 16, 150);
            Fx.ring(level, Fx.dust(cr, cg, cb, 2.2F), w.c, w.r, pts, 0.25, 0);
            Fx.ring(level, ParticleTypes.CLOUD, w.c, w.r, pts / 3, 0.3, 0.15);
            if (tickCount % 3 == 0) Fx.ring(level, ParticleTypes.END_ROD, w.c, w.r, pts / 4, 0.8, 0.2);
            if (w.dmg <= 0) continue;
            AABB box = new AABB(w.c.x - w.r - 3, w.c.y - 3, w.c.z - w.r - 3, w.c.x + w.r + 3, w.c.y + 40, w.c.z + w.r + 3);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, this::canHarm)) {
                if (w.hit.contains(e.getUUID())) continue;
                double dx = e.getX() - w.c.x, dz = e.getZ() - w.c.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < w.r - 2.5 || d > w.r + 1.5) continue;
                if (e.getY() - w.c.y > w.height) continue; // jump / fly over it
                w.hit.add(e.getUUID());
                harm(e, w.dmg, w.pierce);
                Vec3 n = new Vec3(dx, 0, dz).normalize();
                knock(e, n.x, n.z, 1.4, 0.7);
            }
        }
    }

    private void tickStrikes() {
        ServerLevel level = sl();
        Iterator<Strike> it = strikes.iterator();
        while (it.hasNext()) {
            Strike s = it.next();
            int left = s.fireTick - tickCount;
            if (left > 0) {
                if (left % 3 == 0) Fx.ring(level, Fx.dust(1.0F, 0.2F, 0.1F, 1.2F), s.pos, s.radius * (0.4 + 0.6 * (1 - left / 40.0)), 16, 0.15, 0);
                continue;
            }
            it.remove();
            Vec3 q = s.pos;
            for (double y = 0; y < 45; y += 1.0) {
                Fx.p(level, ParticleTypes.END_ROD, q.x, q.y + y, q.z, 2, 0.4, 0, 0.4, 0.01);
                Fx.p(level, Fx.dust2(1.0F, 0.9F, 0.4F, 1.0F, 0.2F, 0.1F, 2.5F), q.x, q.y + y, q.z, 3, s.radius * 0.35, 0, s.radius * 0.35, 0);
            }
            Fx.p(level, ParticleTypes.EXPLOSION, q.x, q.y + 0.5, q.z, 3, s.radius * 0.5, 0.2, s.radius * 0.5, 0);
            Fx.p(level, ParticleTypes.FLASH, q.x, q.y + 1, q.z, 1, 0, 0, 0, 0);
            Fx.sound(level, q.x, q.y, q.z, SoundEvents.LIGHTNING_BOLT_THUNDER, 4.0F, 1.2F);
            Fx.sound(level, q.x, q.y, q.z, SoundEvents.GENERIC_EXPLODE, 2.5F, 0.8F);
            AABB box = new AABB(q.x - s.radius, q.y - 4, q.z - s.radius, q.x + s.radius, q.y + 10, q.z + s.radius);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, this::canHarm)) {
                harm(e, s.dmg, p3Pierce());
                knock(e, 0, 0, 0, 1.0);
            }
        }
    }

    private double p3Pierce() { return getPhase() == 3 ? 0.25 : 0; }

    // ------------------------------------------------------------------ Phase 3: everything hunts the intruders
    private void hunt() {
        ServerLevel level = sl();
        for (Mob m : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(96, 80, 96))) {
            if (isAlly(m)) continue;
            if (m instanceof TamableAnimal ta && ta.isTame()) continue;
            if (m instanceof AbstractHorse ah && ah.isTamed()) continue;
            if (m instanceof IronGolem g && g.isPlayerCreated()) continue;
            if (m.getType() == EntityType.SHEEP || m.getType() == EntityType.VILLAGER) continue;
            if (m.getAttribute(Attributes.ATTACK_DAMAGE) == null) continue;
            Player target = level.getNearestPlayer(m, 80);
            if (target == null || target.isCreative() || target.isSpectator()) continue;
            if (m.getTarget() == target) continue;
            m.setTarget(target);
            if (m instanceof NeutralMob nm) {
                nm.setPersistentAngerTarget(target.getUUID());
                nm.startPersistentAngerTimer();
            }
            Fx.p(level, ParticleTypes.ANGRY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.3, m.getZ(), 3, 0.3, 0.2, 0.3, 0);
        }
        // minions share the target
        LivingEntity t = getTarget();
        if (t != null)
            for (SpiritMinionEntity m : level.getEntitiesOfClass(SpiritMinionEntity.class, getBoundingBox().inflate(200)))
                if (m.getTarget() == null || !m.getTarget().isAlive()) m.setTarget(t);
    }

    // ------------------------------------------------------------------ aura
    private void aura() {
        ServerLevel level = sl();
        int p = getPhase();
        double w = getBbWidth() * 0.5, h = getBbHeight();
        double time = tickCount * 0.18;
        if (p == 1) {
            if (tickCount % 2 == 0) {
                double a = time * 2;
                Fx.p(level, Fx.dust2(1.0F, 0.85F, 0.35F, 0.4F, 0.4F, 0.4F, 1.1F), getX() + Math.cos(a) * 1.2, getY() + (tickCount % 30) * 0.1, getZ() + Math.sin(a) * 1.2, 1, 0, 0, 0, 0);
            }
        } else if (p == 2) {
            for (int i = 0; i < 4; i++) {
                double a = time * 1.5 + i * Math.PI / 2;
                double r = w * 1.1;
                double y = (tickCount * 0.12 + i * 2.0) % (h * 1.2);
                Fx.p(level, Fx.dust2(0.55F, 0.95F, 1.0F, 0.35F, 0.2F, 0.9F, 2.0F), getX() + Math.cos(a) * r, getY() + y, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            if (tickCount % 3 == 0) Fx.p(level, ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + h * 0.5, getZ(), 2, w, h * 0.4, w, 0.01);
            if (tickCount % 4 == 0) Fx.p(level, ParticleTypes.END_ROD, getX(), getY() + h * 0.5, getZ(), 1, w, h * 0.5, w, 0.02);
            if (tickCount % 8 == 0) Fx.ring(level, Fx.dust(0.5F, 0.7F, 1.0F, 1.6F), position(), w * 1.8 + Math.sin(time) * 0.8, 36, 0.15, 0);
        } else {
            for (int i = 0; i < 6; i++) {
                double a = time + i * Math.PI / 3;
                double r = w * (1.3 + 0.2 * Math.sin(time * 2 + i));
                double y = (tickCount * 0.5 + i * 5.0) % (h * 1.05);
                Fx.p(level, Fx.dust2(1.0F, 0.75F, 0.25F, 0.5F, 0.0F, 0.0F, 3.0F), getX() + Math.cos(a) * r, getY() + y, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            if (tickCount % 2 == 0) Fx.p(level, ParticleTypes.ASH, getX(), getY() + h * 0.5, getZ(), 12, w * 1.5, h * 0.5, w * 1.5, 0.02);
            if (tickCount % 3 == 0) Fx.p(level, ParticleTypes.SMOKE, getX(), getY() + 1, getZ(), 6, w * 1.2, 1, w * 1.2, 0.04);
            if (tickCount % 5 == 0) Fx.p(level, ParticleTypes.END_ROD, getX(), getY() + h * 0.5, getZ(), 3, w * 1.5, h * 0.5, w * 1.5, 0.05);
            if (tickCount % 6 == 0) Fx.ring(level, Fx.dust(1.0F, 0.6F, 0.2F, 2.5F), position(), w * 1.6 + Math.sin(time) * 1.5, 56, 0.15, 0.02);
            if (tickCount % 4 == 0) Fx.p(level, ParticleTypes.ELECTRIC_SPARK, getX(), getY() + h * 0.6, getZ(), 6, w * 1.2, h * 0.4, w * 1.2, 0.3);
            if (tickCount % 120 == 0) Fx.sound(level, getX(), getY() + h * 0.5, getZ(), SoundEvents.WARDEN_HEARTBEAT, 8.0F, 0.45F);
        }
    }

    // ------------------------------------------------------------------ death
    private void onPoolDepleted(DamageSource src) {
        int p = getPhase();
        if (p < 3) {
            startTransform(p + 1);
        } else {
            attackId = 0;
            setFlag(F_SHIELD, false);
            setFlag(F_EXHAUSTED, false);
            setFlag(F_DOMAIN, false);
            domainTicks = 0;
            setAnim(ANIM_DEATH);
            setHealth(0.0F);
            die(src);
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide) { ClientBossHooks.tick(this); return; }
        ServerLevel level = sl();
        int t = deathTime;
        double w = getBbWidth() * 0.5, h = getBbHeight();
        bossEvent.setProgress(0);
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (t == 1) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(200), e -> e instanceof SpiritMinionEntity)) e.discard();
            Fx.sound(level, getX(), getY(), getZ(), SoundEvents.WITHER_DEATH, 10.0F, 0.4F);
            level.setWeatherParameters(0, 0, false, false);
        }
        if (t == 10) say("speech.greatsheep.death1");
        if (t == 60) say("speech.greatsheep.death2");
        if (t == 110) say("speech.greatsheep.death3");
        if (t % 6 == 0) {
            shake(12);
            Fx.p(level, ParticleTypes.EXPLOSION_EMITTER, getX() + (random.nextDouble() - 0.5) * w * 2, getY() + random.nextDouble() * h, getZ() + (random.nextDouble() - 0.5) * w * 2, 1, 0, 0, 0, 0);
            Fx.sound(level, getX(), getY() + h * 0.5, getZ(), SoundEvents.GENERIC_EXPLODE, 6.0F, 0.5F + random.nextFloat() * 0.3F);
        }
        // beams of light rising from the cracking body
        for (int i = 0; i < 4; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * w;
            double bx = getX() + Math.cos(a) * r, bz = getZ() + Math.sin(a) * r;
            for (double y = 0; y < 70; y += 2.5)
                Fx.p(level, ParticleTypes.END_ROD, bx, getY() + h * 0.4 + y, bz, 1, 0.1, 0, 0.1, 0.02);
        }
        for (int i = 0; i < 14; i++) {
            double a = t * 0.3 + i * 0.45;
            Fx.p(level, Fx.dust2(1.0F, 0.9F, 0.5F, 0.9F, 0.9F, 1.0F, 3.0F), getX() + Math.cos(a) * w * 1.2, getY() + ((t * 0.7 + i * 3) % h), getZ() + Math.sin(a) * w * 1.2, 1, 0, 0, 0, 0);
        }
        if (t == 175) {
            Fx.p(level, ParticleTypes.FLASH, getX(), getY() + h * 0.5, getZ(), 12, w, h * 0.4, w, 0);
            Fx.sound(level, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_DEATH, 12.0F, 0.6F);
            Fx.sound(level, getX(), getY(), getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 12.0F, 0.6F);
            waves.add(new Wave(position(), 2.2, 130, 0, 0, 5, 0x00FFFFFF, 0));
            waves.add(new Wave(position(), 2.2, 130, 0, 0, 5, 0x00FFD060, 10));
            for (int i = 0; i < 8; i++) spawnBolt(getX() + (random.nextDouble() - 0.5) * 40, getZ() + (random.nextDouble() - 0.5) * 40);
            shake(120);
        }
        if (t >= 190) finishDeath();
    }

    private void finishDeath() {
        ServerLevel level = sl();
        Vec3 c = position().add(0, 1.0, 0);
        // loot rains down in glowing columns
        ItemStack[] loot = {
                new ItemStack(ModItems.JUDGMENT.get()), new ItemStack(ModItems.CHOSEN_SWORD.get()), new ItemStack(ModItems.CHOSEN_BOW.get()),
                new ItemStack(ModItems.HERO_HELMET.get()), new ItemStack(ModItems.HERO_CHESTPLATE.get()),
                new ItemStack(ModItems.HERO_LEGGINGS.get()), new ItemStack(ModItems.HERO_BOOTS.get()),
                new ItemStack(Items.ARROW, 64), new ItemStack(Items.NETHERITE_INGOT, 8), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 6),
                new ItemStack(Items.TOTEM_OF_UNDYING, 1), new ItemStack(Items.NETHER_STAR, 2)
        };
        for (int i = 0; i < loot.length; i++) {
            ItemEntity ie = new ItemEntity(level, c.x, c.y + 2, c.z, loot[i]);
            double a = i * Math.PI * 2 / loot.length;
            ie.setDeltaMovement(Math.cos(a) * 0.35, 0.55, Math.sin(a) * 0.35);
            ie.setGlowingTag(true);
            ie.setUnlimitedLifetime();
            ie.setInvulnerable(true);
            level.addFreshEntity(ie);
        }
        ExperienceOrb.award(level, c, 12000);
        // a quiet memorial: the little grey sheep, finally at peace
        Sheep memorial = EntityType.SHEEP.create(level);
        if (memorial != null) {
            memorial.setColor(DyeColor.GRAY);
            memorial.setCustomName(Component.translatable("entity.greatsheep.great_sheep").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            memorial.setPersistenceRequired();
            memorial.moveTo(c.x + 3, getY(), c.z, 0, 0);
            level.addFreshEntity(memorial);
            Fx.p(level, ParticleTypes.END_ROD, memorial.getX(), memorial.getY() + 1, memorial.getZ(), 60, 0.5, 1.5, 0.5, 0.1);
        }
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(this) < 400 * 400)
                Fx.title(sp, Component.translatable("title.greatsheep.victory").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.translatable("title.greatsheep.victory.sub").withStyle(ChatFormatting.WHITE), 10, 100, 40);
        }
        GreatSheepData d = GreatSheepData.get(level.getServer());
        d.state = GreatSheepData.DEFEATED;
        d.boss = null;
        d.setDirty();
        bossEvent.removeAllPlayers();
        discard();
    }

    @Override
    public boolean isAlliedTo(Entity e) { return isAlly(e) || super.isAlliedTo(e); }

    /** Tiny helper so we can delay speech without depending on the Scheduler class cycle. */
    private static class Scheduler2 {
        static void later(int ticks, Runnable r) { com.greatsheep.mod.util.Scheduler.schedule(ticks, r); }
    }
}
