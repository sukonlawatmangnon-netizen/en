package com.greatsheep.mod.item;

import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Items;

public class ModTiers {
    public static final Tier LEGENDARY = new Tier() {
        @Override public int getUses() { return 0; }
        @Override public float getSpeed() { return 12.0F; }
        @Override public float getAttackDamageBonus() { return 0; }
        @Override public int getLevel() { return 5; }
        @Override public int getEnchantmentValue() { return 30; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.NETHER_STAR); }
    };
}
