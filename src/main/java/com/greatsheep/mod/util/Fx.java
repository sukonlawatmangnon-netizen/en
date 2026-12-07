package com.greatsheep.mod.util;

import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Visual / audio helpers. */
public class Fx {
    public static DustParticleOptions dust(float r, float g, float b, float size) {
        return new DustParticleOptions(new Vector3f(r, g, b), size);
    }

    public static DustColorTransitionOptions dust2(float r, float g, float b, float r2, float g2, float b2, float size) {
        return new DustColorTransitionOptions(new Vector3f(r, g, b), new Vector3f(r2, g2, b2), size);
    }

    /** Long-distance particle (visible far away). */
    public static void p(ServerLevel level, ParticleOptions o, double x, double y, double z, int count,
                         double dx, double dy, double dz, double speed) {
        for (ServerPlayer sp : level.players()) {
            double d = sp.distanceToSqr(x, y, z);
            if (d < 200 * 200) level.sendParticles(sp, o, true, x, y, z, count, dx, dy, dz, speed);
        }
    }

    public static void ring(ServerLevel level, ParticleOptions o, Vec3 c, double r, int points, double yOff, double vy) {
        double off = level.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < points; i++) {
            double a = off + i * (Math.PI * 2 / points);
            p(level, o, c.x + Math.cos(a) * r, c.y + yOff, c.z + Math.sin(a) * r, 0, 0, vy, 0, 1.0);
        }
    }

    public static void line(ServerLevel level, ParticleOptions o, Vec3 a, Vec3 b, double step, double spread) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.01) return;
        Vec3 n = d.scale(1.0 / len);
        for (double t = 0; t < len; t += step) {
            Vec3 q = a.add(n.scale(t));
            p(level, o, q.x, q.y, q.z, 1, spread, spread, spread, 0);
        }
    }

    public static void sound(ServerLevel level, double x, double y, double z, SoundEvent s, float vol, float pitch) {
        level.playSound(null, x, y, z, s, SoundSource.HOSTILE, vol, pitch);
    }

    public static void title(ServerPlayer p, Component title, Component sub, int in, int stay, int out) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
