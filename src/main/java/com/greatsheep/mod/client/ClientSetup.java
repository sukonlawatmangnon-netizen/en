package com.greatsheep.mod.client;

import com.greatsheep.mod.GreatSheepMod;
import com.greatsheep.mod.ModEntities;
import com.greatsheep.mod.ModItems;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = GreatSheepMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    public static final KeyMapping RELEASE_KEY = new KeyMapping("key.greatsheep.release", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.greatsheep");

    @SubscribeEvent
    public static void onKeys(RegisterKeyMappingsEvent e) { e.register(RELEASE_KEY); }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(BossModels.Golem.LAYER, BossModels.Golem::createBodyLayer);
        e.registerLayerDefinition(BossModels.Guardian.LAYER, BossModels.Guardian::createBodyLayer);
        e.registerLayerDefinition(BossModels.Colossus.LAYER, BossModels.Colossus::createBodyLayer);
        e.registerLayerDefinition(MinionModel.LAYER, MinionModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.GREAT_SHEEP.get(), GreatSheepRenderer::new);
        e.registerEntityRenderer(ModEntities.FORGOTTEN_ONE.get(), BossRenderer::new);
        e.registerEntityRenderer(ModEntities.SPIRIT_MINION.get(), MinionRenderer::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            ItemProperties.register(ModItems.CHOSEN_BOW.get(), new ResourceLocation("pull"), (stack, level, entity, seed) -> {
                if (entity == null || entity.getUseItem() != stack) return 0.0F;
                return Math.min(1.0F, (stack.getUseDuration() - entity.getUseItemRemainingTicks()) * 3 / 20.0F);
            });
            ItemProperties.register(ModItems.CHOSEN_BOW.get(), new ResourceLocation("pulling"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
        });
    }
}
