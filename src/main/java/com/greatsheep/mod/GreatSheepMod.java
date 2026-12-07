package com.greatsheep.mod;

import com.greatsheep.mod.entity.ForgottenBossEntity;
import com.greatsheep.mod.entity.GreatSheepEntity;
import com.greatsheep.mod.entity.SpiritMinionEntity;
import com.greatsheep.mod.item.ArmorSetHandler;
import com.greatsheep.mod.item.CombatEvents;
import com.greatsheep.mod.network.ModNetwork;
import com.greatsheep.mod.util.Scheduler;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(GreatSheepMod.MODID)
public class GreatSheepMod {
    public static final String MODID = "greatsheep";

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    public GreatSheepMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        ModItems.TABS.register(bus);
        ModSounds.SOUNDS.register(bus);
        bus.addListener(this::onAttributes);
        ModNetwork.init();
        MinecraftForge.EVENT_BUS.register(new GreatSheepManager());
        MinecraftForge.EVENT_BUS.register(new ArmorSetHandler());
        MinecraftForge.EVENT_BUS.register(new CombatEvents());
        MinecraftForge.EVENT_BUS.register(Scheduler.class);
        MinecraftForge.EVENT_BUS.register(ModCommands.class);
    }

    private void onAttributes(EntityAttributeCreationEvent e) {
        e.put(ModEntities.GREAT_SHEEP.get(), GreatSheepEntity.createCompanionAttributes().build());
        e.put(ModEntities.FORGOTTEN_ONE.get(), ForgottenBossEntity.createBossAttributes().build());
        e.put(ModEntities.SPIRIT_MINION.get(), SpiritMinionEntity.createMinionAttributes().build());
    }
}
