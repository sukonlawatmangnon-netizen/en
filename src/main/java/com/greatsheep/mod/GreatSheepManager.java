package com.greatsheep.mod;

import com.greatsheep.mod.entity.ForgottenBossEntity;
import com.greatsheep.mod.entity.GreatSheepEntity;
import com.greatsheep.mod.util.Fx;
import com.greatsheep.mod.util.Scheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

/** Story logic: companion lifecycle, kill counting, boss spawn, peaceful ending. */
public class GreatSheepManager {
    public static final int KILLS_TO_SNAP = 10;

    private static MinecraftServer srv() { return ServerLifecycleHooks.getCurrentServer(); }

    public static Component sheepName() {
        return Component.translatable("entity.greatsheep.great_sheep").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    public static Component fancyName() {
        return Component.literal("✦ ").withStyle(ChatFormatting.DARK_RED)
                .append(sheepName())
                .append(Component.literal(" ✦").withStyle(ChatFormatting.DARK_RED));
    }

    public static void sheepSay(MinecraftServer s, String key, ChatFormatting color, Object... args) {
        Component msg = Component.empty().append(Component.literal("<").withStyle(ChatFormatting.DARK_GRAY))
                .append(sheepName()).append(Component.literal("> ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable(key, args).withStyle(color));
        s.getPlayerList().broadcastSystemMessage(msg, false);
    }

    // ------------------------------------------------------------------ lookup / spawn
    public static Entity findSheep(MinecraftServer s, GreatSheepData d) {
        if (d.sheep == null) return null;
        for (ServerLevel l : s.getAllLevels()) {
            Entity e = l.getEntity(d.sheep);
            if (e != null) return e;
        }
        return null;
    }

    public static Entity findBoss(MinecraftServer s, GreatSheepData d) {
        if (d.boss == null) return null;
        for (ServerLevel l : s.getAllLevels()) {
            Entity e = l.getEntity(d.boss);
            if (e != null) return e;
        }
        return null;
    }

    public static ServerPlayer pickOwner(MinecraftServer s, GreatSheepData d) {
        ServerPlayer p = d.owner == null ? null : s.getPlayerList().getPlayer(d.owner);
        if (p == null && !s.getPlayerList().getPlayers().isEmpty()) p = s.getPlayerList().getPlayers().get(0);
        return p;
    }

    public static GreatSheepEntity spawnCompanion(MinecraftServer s, ServerPlayer owner, boolean fx) {
        GreatSheepData d = GreatSheepData.get(s);
        Entity old = findSheep(s, d);
        if (old != null && old.isAlive()) old.discard();
        ServerLevel lvl = owner.serverLevel();
        GreatSheepEntity g = ModEntities.GREAT_SHEEP.get().create(lvl);
        if (g == null) return null;
        Vec3 look = owner.getLookAngle();
        g.moveTo(owner.getX() + look.x * 2, owner.getY(), owner.getZ() + look.z * 2, owner.getYRot() + 180, 0);
        g.setCustomName(fancyName());
        g.setOwnerUuid(d.owner != null ? d.owner : owner.getUUID());
        g.setGrudge(d.kills);
        d.sheep = g.getUUID();
        d.setDirty();
        lvl.addFreshEntity(g);
        if (fx) {
            Fx.p(lvl, ParticleTypes.END_ROD, g.getX(), g.getY() + 1, g.getZ(), 40, 0.5, 1, 0.5, 0.1);
            Fx.p(lvl, ParticleTypes.CLOUD, g.getX(), g.getY() + 0.5, g.getZ(), 15, 0.4, 0.3, 0.4, 0.05);
            Fx.sound(lvl, g.getX(), g.getY(), g.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.8F);
        }
        return g;
    }

    public static void startBoss(MinecraftServer s, ServerLevel lvl, Vec3 pos) {
        GreatSheepData d = GreatSheepData.get(s);
        ForgottenBossEntity b = ModEntities.FORGOTTEN_ONE.get().create(lvl);
        if (b == null) return;
        b.moveTo(pos.x, pos.y, pos.z, 0, 0);
        b.beginFight();
        d.state = GreatSheepData.BOSS;
        d.boss = b.getUUID();
        d.sheep = null;
        d.respawn = -1;
        d.setDirty();
        lvl.addFreshEntity(b);
    }

    // ------------------------------------------------------------------ events
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        MinecraftServer s = sp.server;
        GreatSheepData d = GreatSheepData.get(s);
        if (d.state == GreatSheepData.NONE) {
            d.owner = sp.getUUID();
            d.state = GreatSheepData.COMPANION;
            d.setDirty();
            Scheduler.schedule(60, () -> {
                spawnCompanion(s, sp, true);
                sheepSay(s, "greatsheep.say.welcome", ChatFormatting.WHITE);
            });
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer s = e.getServer();
        GreatSheepData d = GreatSheepData.get(s);
        if (d.peaceTimer >= 0) tickPeace(s, d);
        if (s.getTickCount() % 20 != 0) return;
        if (d.state != GreatSheepData.COMPANION) return;
        ServerPlayer owner = pickOwner(s, d);
        if (owner == null) return;
        if (d.respawn >= 0) {
            if (--d.respawn <= 0) {
                d.respawn = -1;
                spawnCompanion(s, owner, true);
                sheepSay(s, "greatsheep.say.respawn" + (d.kills >= 5 ? ".dark" : ""), d.kills >= 5 ? ChatFormatting.RED : ChatFormatting.WHITE);
            }
            d.setDirty();
            return;
        }
        Entity sheep = findSheep(s, d);
        if (sheep == null || !sheep.isAlive()) {
            if (d.sheep == null || sheep == null) spawnCompanion(s, owner, false);
            return;
        }
        if (sheep.level() != owner.level()) {
            spawnCompanion(s, owner, true);
        } else if (sheep.distanceToSqr(owner) > 48 * 48) {
            sheep.teleportTo(owner.getX() + 1.5, owner.getY(), owner.getZ() + 1.5);
        }
    }

    @SubscribeEvent
    public void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide()) return;
        if (e.getEntity() instanceof GreatSheepEntity g) {
            MinecraftServer s = srv();
            if (s == null) return;
            GreatSheepData d = GreatSheepData.get(s);
            if (d.state != GreatSheepData.COMPANION || !g.getUUID().equals(d.sheep)) e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onAttack(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof GreatSheepEntity g) || g.level().isClientSide) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        GreatSheepData d = GreatSheepData.get(p.server);
        int k = Math.min(d.kills, 9);
        p.displayClientMessage(Component.translatable("greatsheep.warn." + k, d.kills, KILLS_TO_SNAP).withStyle(k >= 5 ? ChatFormatting.DARK_RED : ChatFormatting.YELLOW), true);
        g.playSound(SoundEvents.SHEEP_HURT, 1.0F, 0.6F);
        if (k >= 4 && g.level() instanceof ServerLevel sl)
            Fx.p(sl, ParticleTypes.ANGRY_VILLAGER, g.getX(), g.getY() + 1.5, g.getZ(), 3, 0.4, 0.3, 0.4, 0);
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (dead.level().isClientSide) return;
        MinecraftServer s = srv();
        if (s == null) return;
        if (dead instanceof GreatSheepEntity g) sheepDied(s, g, e.getSource());
        else if (dead instanceof EnderDragon) {
            GreatSheepData d = GreatSheepData.get(s);
            if (d.state == GreatSheepData.COMPANION && d.kills == 0 && !d.peaceDone && d.peaceTimer < 0) {
                d.peaceTimer = 20 * 22;
                d.setDirty();
            }
        }
    }

    private void sheepDied(MinecraftServer s, GreatSheepEntity g, DamageSource src) {
        GreatSheepData d = GreatSheepData.get(s);
        if (d.state != GreatSheepData.COMPANION || !g.getUUID().equals(d.sheep)) return;
        ServerLevel lvl = (ServerLevel) g.level();
        Entity killer = src.getEntity();
        boolean byPlayer = killer instanceof Player
                || (src.getDirectEntity() instanceof Projectile pr && pr.getOwner() instanceof Player);
        Vec3 pos = g.position();
        Fx.p(lvl, ParticleTypes.SOUL, pos.x, pos.y + 1, pos.z, 25, 0.4, 0.8, 0.4, 0.05);
        if (!byPlayer) {
            d.respawn = 5;
            d.setDirty();
            return;
        }
        d.kills++;
        d.respawn = 5;
        d.setDirty();
        if (d.kills >= KILLS_TO_SNAP) {
            d.respawn = -1;
            d.state = GreatSheepData.BOSS; // prevents respawn while the cinematic runs
            d.sheep = null;
            d.setDirty();
            sheepSay(s, "greatsheep.death.10", ChatFormatting.DARK_RED);
            Fx.sound(lvl, pos.x, pos.y, pos.z, SoundEvents.WITHER_SPAWN, 2.0F, 0.5F);
            Scheduler.schedule(50, () -> {
                sheepSay(s, "greatsheep.death.10b", ChatFormatting.DARK_RED);
                Fx.p(lvl, ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + 1, pos.z, 60, 0.6, 1, 0.6, 0.2);
            });
            Scheduler.schedule(100, () -> startBoss(s, lvl, pos));
        } else {
            sheepSay(s, "greatsheep.death." + d.kills, d.kills >= 5 ? ChatFormatting.RED : ChatFormatting.GRAY);
            Fx.sound(lvl, pos.x, pos.y, pos.z, SoundEvents.SHEEP_DEATH, 1.5F, 0.5F);
            if (d.kills == 5) {
                for (ServerPlayer sp : lvl.players())
                    Fx.title(sp, Component.translatable("title.greatsheep.half").withStyle(ChatFormatting.DARK_RED),
                            Component.translatable("title.greatsheep.half.sub").withStyle(ChatFormatting.GRAY), 10, 50, 20);
            }
        }
    }

    // ------------------------------------------------------------------ peaceful ending
    public static void startPeace(MinecraftServer s) {
        GreatSheepData d = GreatSheepData.get(s);
        d.peaceTimer = 20 * 8;
        d.setDirty();
    }

    private void tickPeace(MinecraftServer s, GreatSheepData d) {
        d.peaceTimer--;
        int t = d.peaceTimer;
        Entity sheep = findSheep(s, d);
        if (sheep != null && sheep.level() instanceof ServerLevel lvl) {
            if (t > 0 && t % 4 == 0) {
                double h = 1 + (t % 40) * 0.12;
                Fx.p(lvl, Fx.dust2(0.6F, 0.9F, 1.0F, 1.0F, 1.0F, 0.6F, 1.6F), sheep.getX(), sheep.getY() + h, sheep.getZ(), 6, 0.6, 0.2, 0.6, 0);
            }
            if (t == 20 * 18 || t == 20 * 12 || t == 20 * 6 || t == 20 * 3) {
                int line = t == 20 * 18 ? 1 : t == 20 * 12 ? 2 : t == 20 * 6 ? 3 : 4;
                sheepSay(s, "greatsheep.peace." + line, ChatFormatting.AQUA);
                Fx.sound(lvl, sheep.getX(), sheep.getY(), sheep.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, 3.0F, 0.6F + line * 0.15F);
                Fx.ring(lvl, Fx.dust(0.7F, 0.95F, 1.0F, 2.0F), sheep.position(), 2 + line * 1.5, 40, 0.3, 0.08);
            }
            if (t == 20 * 3) {
                for (double y = 0; y < 60; y += 1.5)
                    Fx.p(lvl, ParticleTypes.END_ROD, sheep.getX(), sheep.getY() + y, sheep.getZ(), 2, 0.15, 0, 0.15, 0.01);
                Fx.sound(lvl, sheep.getX(), sheep.getY(), sheep.getZ(), SoundEvents.BEACON_ACTIVATE, 6.0F, 0.6F);
            }
        }
        if (t == 0) {
            d.peaceTimer = -1;
            d.peaceDone = true;
            d.setDirty();
            for (ServerPlayer sp : s.getPlayerList().getPlayers()) {
                give(sp, new ItemStack(ModItems.FUTURE_HELMET.get()));
                give(sp, new ItemStack(ModItems.FUTURE_CHESTPLATE.get()));
                give(sp, new ItemStack(ModItems.FUTURE_LEGGINGS.get()));
                give(sp, new ItemStack(ModItems.FUTURE_BOOTS.get()));
                Fx.title(sp, Component.translatable("title.greatsheep.peace").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                        Component.translatable("title.greatsheep.peace.sub").withStyle(ChatFormatting.WHITE), 10, 100, 30);
                ServerLevel l = sp.serverLevel();
                Fx.p(l, ParticleTypes.FIREWORK, sp.getX(), sp.getY() + 1, sp.getZ(), 80, 1, 1.5, 1, 0.3);
                Fx.sound(l, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 2.0F, 1.0F);
            }
            sheepSay(s, "greatsheep.peace.5", ChatFormatting.AQUA);
        }
    }

    private static void give(ServerPlayer sp, ItemStack st) {
        if (!sp.getInventory().add(st)) sp.drop(st, false);
    }
}
