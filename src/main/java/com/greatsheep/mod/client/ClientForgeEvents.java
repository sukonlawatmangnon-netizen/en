package com.greatsheep.mod.client;

import com.greatsheep.mod.GreatSheepMod;
import com.greatsheep.mod.item.ArmorSetHandler;
import com.greatsheep.mod.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

@Mod.EventBusSubscriber(modid = GreatSheepMod.MODID, value = Dist.CLIENT)
public class ClientForgeEvents {
    private static final Random RND = new Random();

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ClientBossHooks.shakePower *= 0.9F;
        if (ClientBossHooks.shakePower < 0.005F) ClientBossHooks.shakePower = 0;
        Minecraft mc = Minecraft.getInstance();
        while (ClientSetup.RELEASE_KEY.consumeClick()) {
            if (mc.player != null && ArmorSetHandler.hasSet(mc.player, true))
                ModNetwork.CHANNEL.sendToServer(new ModNetwork.EnergyReleasePacket());
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        float p = ClientBossHooks.shakePower;
        if (p <= 0) return;
        e.setYaw(e.getYaw() + (RND.nextFloat() - 0.5F) * 2.2F * p);
        e.setPitch(e.getPitch() + (RND.nextFloat() - 0.5F) * 2.2F * p);
        e.setRoll(e.getRoll() + (RND.nextFloat() - 0.5F) * 3.0F * p);
    }

    // ------------------------------------------------------------------ custom boss health bar
    @SubscribeEvent
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress e) {
        LerpingBossEvent be = e.getBossEvent();
        if (!(be.getName().getContents() instanceof TranslatableContents tc) || !tc.getKey().startsWith("boss.greatsheep.phase")) return;
        e.setCanceled(true);
        int phase = tc.getKey().charAt(tc.getKey().length() - 1) - '0';
        GuiGraphics g = e.getGuiGraphics();
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int sw = e.getWindow().getGuiScaledWidth();
        int w = 320, h = 12;
        int x = sw / 2 - w / 2;
        int y = e.getY() + 10;
        float prog = Mth.clamp(be.getProgress(), 0, 1);
        float time = (mc.level == null ? 0 : mc.level.getGameTime()) + e.getPartialTick();

        // palette
        int edge, glowA, glowB, back;
        switch (phase) {
            case 3 -> { edge = 0xFFE8B84A; glowA = 0xFFFF2A1A; glowB = 0xFF6B0000; back = 0xFF14040A; }
            case 2 -> { edge = 0xFF9FE8FF; glowA = 0xFF7AF0FF; glowB = 0xFF2A3FD0; back = 0xFF04101C; }
            default -> { edge = 0xFFE8C860; glowA = 0xFFFFD25A; glowB = 0xFFB07A10; back = 0xFF14100A; }
        }

        // title with ornaments
        Component name = be.getName();
        int tw = font.width(name);
        int ty = y - 12;
        g.drawString(font, name, sw / 2 - tw / 2, ty, 0xFFFFFF, true);
        String orn = phase == 3 ? "◆══☠══◆" : phase == 2 ? "✦━━◇━━✦" : "◆───◆";
        g.drawString(font, orn, sw / 2 - tw / 2 - font.width(orn) - 8, ty, edge, true);
        g.drawString(font, orn, sw / 2 + tw / 2 + 8, ty, edge, true);

        // frame + back
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, edge);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF000000);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, back);
        int fillW = (int) (w * prog);
        if (fillW > 0) {
            g.fillGradient(x, y, x + fillW, y + h / 2 + 1, glowA, glowB);
            g.fillGradient(x, y + h / 2, x + fillW, y + h, glowB, mix(glowB, 0xFF000000, 0.5F));
            // moving shimmer
            int sx = x + (int) ((time * 3) % (w + 40)) - 20;
            int a0 = Math.max(x, sx), a1 = Math.min(x + fillW, sx + 18);
            if (a1 > a0) g.fill(a0, y, a1, y + 3, 0x66FFFFFF);
            // bright leading edge
            g.fill(x + fillW - 2, y, x + fillW, y + h, 0xCCFFFFFF);
        }
        // notches
        for (int i = 1; i < 20; i++) g.fill(x + w * i / 20, y, x + w * i / 20 + 1, y + h, 0x55000000);
        // phase-3 ultimate thresholds
        if (phase == 3) for (float th : new float[]{0.75F, 0.45F, 0.2F}) {
            int tx = x + (int) (w * th);
            g.fill(tx - 1, y - 5, tx + 2, y + h + 5, 0xFFFFD25A);
        }
        // horn-like corner ornaments
        for (int s = -1; s <= 1; s += 2) {
            int cx = s < 0 ? x - 4 : x + w + 3;
            g.fill(cx - (s < 0 ? 8 : 0), y - 6, cx + (s > 0 ? 8 : 0), y - 4, edge);
            g.fill(cx - (s < 0 ? 12 : 0), y - 10, cx + (s > 0 ? 12 : 0) - (s < 0 ? 8 : 0), y - 8, edge);
            g.fill(cx - (s < 0 ? 6 : 0), y + h + 4, cx + (s > 0 ? 6 : 0), y + h + 6, edge);
            g.fill(cx - 2 + (s > 0 ? 2 : 0), y - 10, cx + (s > 0 ? 2 : 0), y + h + 6, edge);
        }
        // sub label
        String pct = (int) Math.ceil(prog * 100) + "%";
        String roman = phase == 3 ? "III" : phase == 2 ? "II" : "I";
        g.drawCenteredString(font, Component.literal("PHASE " + roman + "  ·  " + pct), sw / 2, y + h + 5, edge);
        e.setIncrement(44);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, (a >> 16) & 255, (b >> 16) & 255);
        int gr = (int) Mth.lerp(t, (a >> 8) & 255, (b >> 8) & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return 0xFF000000 | (r << 16) | (gr << 8) | bl;
    }
}
