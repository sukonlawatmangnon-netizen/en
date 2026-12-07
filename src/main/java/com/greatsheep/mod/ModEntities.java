package com.greatsheep.mod;

import com.greatsheep.mod.entity.ForgottenBossEntity;
import com.greatsheep.mod.entity.GreatSheepEntity;
import com.greatsheep.mod.entity.SpiritMinionEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GreatSheepMod.MODID);

    public static final RegistryObject<EntityType<GreatSheepEntity>> GREAT_SHEEP = ENTITIES.register("great_sheep",
            () -> EntityType.Builder.of(GreatSheepEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.3F).clientTrackingRange(10).build("great_sheep"));

    public static final RegistryObject<EntityType<ForgottenBossEntity>> FORGOTTEN_ONE = ENTITIES.register("forgotten_one",
            () -> EntityType.Builder.of(ForgottenBossEntity::new, MobCategory.MONSTER)
                    .sized(1.8F, 2.9F).fireImmune().clientTrackingRange(32).updateInterval(1).build("forgotten_one"));

    public static final RegistryObject<EntityType<SpiritMinionEntity>> SPIRIT_MINION = ENTITIES.register("spirit_minion",
            () -> EntityType.Builder.of(SpiritMinionEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.3F).fireImmune().clientTrackingRange(10).build("spirit_minion"));
}
