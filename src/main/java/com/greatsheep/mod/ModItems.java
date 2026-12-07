package com.greatsheep.mod;

import com.greatsheep.mod.item.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GreatSheepMod.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GreatSheepMod.MODID);

    private static Item.Properties epic() { return new Item.Properties().rarity(Rarity.EPIC).fireResistant(); }

    public static final RegistryObject<Item> JUDGMENT = ITEMS.register("judgment",
            () -> new JudgmentItem(ModTiers.LEGENDARY, 0, -2.2F, epic().stacksTo(1)));
    public static final RegistryObject<Item> CHOSEN_SWORD = ITEMS.register("chosen_sword",
            () -> new ChosenSwordItem(ModTiers.LEGENDARY, 0, -2.0F, epic().stacksTo(1)));
    public static final RegistryObject<Item> CHOSEN_BOW = ITEMS.register("chosen_bow",
            () -> new ChosenBowItem(epic().stacksTo(1)));

    public static final RegistryObject<Item> HERO_HELMET = ITEMS.register("hero_helmet",
            () -> new LegendArmorItem(ModArmorMaterials.HERO, ArmorItem.Type.HELMET, epic()));
    public static final RegistryObject<Item> HERO_CHESTPLATE = ITEMS.register("hero_chestplate",
            () -> new LegendArmorItem(ModArmorMaterials.HERO, ArmorItem.Type.CHESTPLATE, epic()));
    public static final RegistryObject<Item> HERO_LEGGINGS = ITEMS.register("hero_leggings",
            () -> new LegendArmorItem(ModArmorMaterials.HERO, ArmorItem.Type.LEGGINGS, epic()));
    public static final RegistryObject<Item> HERO_BOOTS = ITEMS.register("hero_boots",
            () -> new LegendArmorItem(ModArmorMaterials.HERO, ArmorItem.Type.BOOTS, epic()));

    public static final RegistryObject<Item> FUTURE_HELMET = ITEMS.register("future_helmet",
            () -> new LegendArmorItem(ModArmorMaterials.FUTURE, ArmorItem.Type.HELMET, epic()));
    public static final RegistryObject<Item> FUTURE_CHESTPLATE = ITEMS.register("future_chestplate",
            () -> new LegendArmorItem(ModArmorMaterials.FUTURE, ArmorItem.Type.CHESTPLATE, epic()));
    public static final RegistryObject<Item> FUTURE_LEGGINGS = ITEMS.register("future_leggings",
            () -> new LegendArmorItem(ModArmorMaterials.FUTURE, ArmorItem.Type.LEGGINGS, epic()));
    public static final RegistryObject<Item> FUTURE_BOOTS = ITEMS.register("future_boots",
            () -> new LegendArmorItem(ModArmorMaterials.FUTURE, ArmorItem.Type.BOOTS, epic()));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.greatsheep"))
            .icon(() -> new ItemStack(JUDGMENT.get()))
            .displayItems((params, out) -> {
                out.accept(JUDGMENT.get());
                out.accept(CHOSEN_SWORD.get());
                out.accept(CHOSEN_BOW.get());
                out.accept(HERO_HELMET.get()); out.accept(HERO_CHESTPLATE.get());
                out.accept(HERO_LEGGINGS.get()); out.accept(HERO_BOOTS.get());
                out.accept(FUTURE_HELMET.get()); out.accept(FUTURE_CHESTPLATE.get());
                out.accept(FUTURE_LEGGINGS.get()); out.accept(FUTURE_BOOTS.get());
            }).build());
}
