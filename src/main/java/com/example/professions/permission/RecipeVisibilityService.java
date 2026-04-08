package com.example.professions.permission;

import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class RecipeVisibilityService {
    private RecipeVisibilityService() {
    }

    public static void syncAll(ServerPlayer player, RuntimeDefinitionRegistry registry) {
        syncRecipeBook(player, registry);
        syncCraftingResult(player, registry);
    }

    public static void syncRecipeBook(ServerPlayer player, RuntimeDefinitionRegistry registry) {
        Collection<Recipe<?>> recipes = player.server.getRecipeManager().getRecipes();
        List<Recipe<?>> toAward = new ArrayList<Recipe<?>>();
        List<Recipe<?>> toReset = new ArrayList<Recipe<?>>();

        for (Recipe<?> recipe : recipes) {
            ItemStack result = recipe.getResultItem(player.level().registryAccess());
            if (result.isEmpty()) {
                continue;
            }

            Item item = result.getItem();
            if (!PermissionService.isRecipeVisibilityControlled(registry, item)) {
                continue;
            }

            if (PermissionService.canCraftItem(player, result, registry)) {
                toAward.add(recipe);
            } else {
                toReset.add(recipe);
            }
        }

        if (!toReset.isEmpty()) {
            player.resetRecipes(toReset);
        }

        if (!toAward.isEmpty()) {
            player.awardRecipes(toAward);
        }
    }

    public static void syncCraftingResult(ServerPlayer player, RuntimeDefinitionRegistry registry) {
        AbstractContainerMenu menu = player.containerMenu;
        if (!(menu instanceof InventoryMenu) && !(menu instanceof CraftingMenu)) {
            return;
        }

        if (menu.slots.isEmpty()) {
            return;
        }

        Slot resultSlot = menu.getSlot(0);
        ItemStack result = resultSlot.getItem();
        if (result.isEmpty()) {
            return;
        }

        if (!PermissionService.isRecipeVisibilityControlled(registry, result.getItem())) {
            return;
        }

        if (PermissionService.canCraftItem(player, result, registry)) {
            return;
        }

        resultSlot.set(ItemStack.EMPTY);
        menu.broadcastChanges();
    }
}