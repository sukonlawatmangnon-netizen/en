package com.greatsheep.mod;

import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, GreatSheepMod.MODID);

    public static final RegistryObject<SoundEvent> THEME_1 = reg("boss_theme_1");
    public static final RegistryObject<SoundEvent> THEME_2 = reg("boss_theme_2");
    public static final RegistryObject<SoundEvent> THEME_3 = reg("boss_theme_3");

    private static RegistryObject<SoundEvent> reg(String n) {
        return SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(GreatSheepMod.id(n)));
    }
}
