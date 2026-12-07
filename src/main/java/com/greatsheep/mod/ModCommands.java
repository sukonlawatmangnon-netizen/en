package com.greatsheep.mod;

import com.greatsheep.mod.entity.ForgottenBossEntity;
import com.greatsheep.mod.entity.GreatSheepEntity;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Test / admin commands:  /greatsheep ... */
public class ModCommands {
    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("greatsheep").requires(s -> s.hasPermission(2))
                .then(Commands.literal("status").executes(c -> {
                    GreatSheepData d = GreatSheepData.get(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("state=" + d.state + " kills=" + d.kills + " respawn=" + d.respawn + " peaceDone=" + d.peaceDone), false);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(c -> {
                    MinecraftServer s = c.getSource().getServer();
                    GreatSheepData d = GreatSheepData.get(s);
                    Entity a = GreatSheepManager.findSheep(s, d);
                    if (a != null) a.discard();
                    Entity b = GreatSheepManager.findBoss(s, d);
                    if (b != null) b.discard();
                    d.reset();
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    d.owner = p.getUUID();
                    d.state = GreatSheepData.COMPANION;
                    d.setDirty();
                    GreatSheepManager.spawnCompanion(s, p, true);
                    c.getSource().sendSuccess(() -> Component.literal("Great Sheep reset & respawned."), true);
                    return 1;
                }))
                .then(Commands.literal("summon").executes(c -> {
                    MinecraftServer s = c.getSource().getServer();
                    GreatSheepData d = GreatSheepData.get(s);
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (d.owner == null) d.owner = p.getUUID();
                    d.state = GreatSheepData.COMPANION;
                    d.respawn = -1;
                    GreatSheepManager.spawnCompanion(s, p, true);
                    return 1;
                }))
                .then(Commands.literal("kills").then(Commands.argument("n", IntegerArgumentType.integer(0, 9)).executes(c -> {
                    MinecraftServer s = c.getSource().getServer();
                    GreatSheepData d = GreatSheepData.get(s);
                    d.kills = IntegerArgumentType.getInteger(c, "n");
                    d.setDirty();
                    Entity a = GreatSheepManager.findSheep(s, d);
                    if (a instanceof GreatSheepEntity g) g.setGrudge(d.kills);
                    c.getSource().sendSuccess(() -> Component.literal("kills = " + d.kills), true);
                    return 1;
                })))
                .then(Commands.literal("boss").then(Commands.argument("phase", IntegerArgumentType.integer(1, 3)).executes(c -> {
                    MinecraftServer s = c.getSource().getServer();
                    GreatSheepData d = GreatSheepData.get(s);
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Entity a = GreatSheepManager.findSheep(s, d);
                    if (a != null) a.discard();
                    Entity old = GreatSheepManager.findBoss(s, d);
                    if (old != null) old.discard();
                    int phase = IntegerArgumentType.getInteger(c, "phase");
                    ForgottenBossEntity b = ModEntities.FORGOTTEN_ONE.get().create(p.serverLevel());
                    b.moveTo(p.getX() + p.getLookAngle().x * 14, p.getY(), p.getZ() + p.getLookAngle().z * 14, 0, 0);
                    if (phase == 1) b.beginFight(); else b.forcePhase(phase);
                    d.state = GreatSheepData.BOSS;
                    d.boss = b.getUUID();
                    d.sheep = null;
                    d.setDirty();
                    p.serverLevel().addFreshEntity(b);
                    return 1;
                })))
                .then(Commands.literal("peace").executes(c -> {
                    GreatSheepData d = GreatSheepData.get(c.getSource().getServer());
                    d.state = GreatSheepData.COMPANION;
                    d.setDirty();
                    GreatSheepManager.startPeace(c.getSource().getServer());
                    return 1;
                }))
        );
    }
}
