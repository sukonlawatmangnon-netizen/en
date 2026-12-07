package com.greatsheep.mod.item;

import com.greatsheep.mod.GreatSheepMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

public enum ModArmorMaterials implements ArmorMaterial {
    HERO("hero", 120, new int[]{5, 9, 12, 5}, 30, 9.0F, 0.3F, SoundEvents.ARMOR_EQUIP_NETHERITE),
    FUTURE("future", 160, new int[]{6, 10, 14, 6}, 40, 12.0F, 0.4F, SoundEvents.ARMOR_EQUIP_NETHERITE);

    private static final int[] BASE = {13, 15, 16, 11}; // boots, legs, chest, helmet
    private final String name;
    private final int mult;
    private final int[] def; // boots, legs, chest, helmet
    private final int ench;
    private final float tough, kb;
    private final SoundEvent sound;

    ModArmorMaterials(String name, int mult, int[] def, int ench, float tough, float kb, SoundEvent sound) {
        this.name = name; this.mult = mult; this.def = def; this.ench = ench; this.tough = tough; this.kb = kb; this.sound = sound;
    }

    private static int idx(ArmorItem.Type t) {
        return switch (t) { case BOOTS -> 0; case LEGGINGS -> 1; case CHESTPLATE -> 2; case HELMET -> 3; };
    }

    @Override public int getDurabilityForType(ArmorItem.Type t) { return BASE[idx(t)] * mult; }
    @Override public int getDefenseForType(ArmorItem.Type t) { return def[idx(t)]; }
    @Override public int getEnchantmentValue() { return ench; }
    @Override public SoundEvent getEquipSound() { return sound; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.NETHER_STAR); }
    @Override public String getName() { return GreatSheepMod.MODID + ":" + name; }
    @Override public float getToughness() { return tough; }
    @Override public float getKnockbackResistance() { return kb; }
}
