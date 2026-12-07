package com.greatsheep.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/** Per-world state of the Great Sheep story. */
public class GreatSheepData extends SavedData {
    public static final int NONE = 0, COMPANION = 1, BOSS = 2, DEFEATED = 3;

    public UUID owner, sheep, boss;
    public int state = NONE;
    public int kills = 0;
    /** seconds until the companion respawns (-1 = none) */
    public int respawn = -1;
    /** ticks until the peace-ending ceremony (-1 = none) */
    public int peaceTimer = -1;
    public boolean peaceDone = false;

    public static GreatSheepData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(GreatSheepData::load, GreatSheepData::new, "greatsheep_data");
    }

    public static GreatSheepData load(CompoundTag t) {
        GreatSheepData d = new GreatSheepData();
        if (t.hasUUID("owner")) d.owner = t.getUUID("owner");
        if (t.hasUUID("sheep")) d.sheep = t.getUUID("sheep");
        if (t.hasUUID("boss")) d.boss = t.getUUID("boss");
        d.state = t.getInt("state");
        d.kills = t.getInt("kills");
        d.respawn = t.contains("respawn") ? t.getInt("respawn") : -1;
        d.peaceTimer = t.contains("peaceTimer") ? t.getInt("peaceTimer") : -1;
        d.peaceDone = t.getBoolean("peaceDone");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        if (owner != null) t.putUUID("owner", owner);
        if (sheep != null) t.putUUID("sheep", sheep);
        if (boss != null) t.putUUID("boss", boss);
        t.putInt("state", state);
        t.putInt("kills", kills);
        t.putInt("respawn", respawn);
        t.putInt("peaceTimer", peaceTimer);
        t.putBoolean("peaceDone", peaceDone);
        return t;
    }

    public void reset() {
        owner = null; sheep = null; boss = null; state = NONE; kills = 0; respawn = -1; peaceTimer = -1; peaceDone = false;
        setDirty();
    }
}
