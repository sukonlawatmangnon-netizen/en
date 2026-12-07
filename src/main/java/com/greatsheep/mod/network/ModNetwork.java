package com.greatsheep.mod.network;

import com.greatsheep.mod.GreatSheepMod;
import com.greatsheep.mod.item.ArmorSetHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            GreatSheepMod.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void init() {
        CHANNEL.registerMessage(0, EnergyReleasePacket.class, EnergyReleasePacket::encode, EnergyReleasePacket::decode, EnergyReleasePacket::handle);
    }

    /** Client -> server: "release energy" key pressed (Future armor ability). */
    public static class EnergyReleasePacket {
        public static void encode(EnergyReleasePacket p, FriendlyByteBuf b) { }
        public static EnergyReleasePacket decode(FriendlyByteBuf b) { return new EnergyReleasePacket(); }

        public static void handle(EnergyReleasePacket p, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer sp = c.getSender();
                if (sp != null) ArmorSetHandler.releaseEnergy(sp);
            });
            c.setPacketHandled(true);
        }
    }
}
