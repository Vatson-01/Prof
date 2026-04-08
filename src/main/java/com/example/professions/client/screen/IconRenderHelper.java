package com.example.professions.client.screen;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public final class IconRenderHelper {
    private IconRenderHelper() {
    }

    public static ItemStack resolveStack(String iconType, String icon) {
        if (iconType == null || icon == null || icon.isEmpty()) {
            return new ItemStack(Items.BARRIER);
        }

        if ("item".equalsIgnoreCase(iconType)) {
            ResourceLocation id = ResourceLocation.tryParse(icon);
            if (id != null) {
                Item item = ForgeRegistries.ITEMS.getValue(id);
                if (item != null && item != Items.AIR) {
                    return new ItemStack(item);
                }
            }
        }

        return new ItemStack(Items.BARRIER);
    }
}