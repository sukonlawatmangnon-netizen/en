package com.greatsheep.mod.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.ChatFormatting;

import java.util.List;

public class LegendArmorItem extends ArmorItem {
    public LegendArmorItem(ArmorMaterial m, Type type, Properties p) { super(m, type, p); }

    public boolean isFuture() { return getMaterial() == ModArmorMaterials.FUTURE; }

    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
        String k = isFuture() ? "tooltip.greatsheep.future." : "tooltip.greatsheep.hero.";
        for (int i = 1; i <= 4; i++) tip.add(Component.translatable(k + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
    }
}
