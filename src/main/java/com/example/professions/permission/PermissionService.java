package com.example.professions.permission;

import com.example.professions.domain.permission.PermissionDefinition;
import com.example.professions.domain.permission.PermissionType;
import com.example.professions.domain.skill.SkillDefinition;
import com.example.professions.player.capability.IPlayerProfessionData;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

public final class PermissionService {
    private PermissionService() {
    }

    public static boolean isRecipeVisibilityControlled(RuntimeDefinitionRegistry registry, Item item) {
        return isRestrictedItem(registry, PermissionType.RECIPE_UNLOCK, item);
    }

    public static boolean canCraftItem(net.minecraft.server.level.ServerPlayer player, ItemStack stack, RuntimeDefinitionRegistry registry) {
        if (stack.isEmpty()) {
            return true;
        }

        return isAllowedItem(player, registry, PermissionType.RECIPE_UNLOCK, stack.getItem());
    }

    public static boolean canUseItem(net.minecraft.server.level.ServerPlayer player, ItemStack stack, RuntimeDefinitionRegistry registry) {
        if (stack.isEmpty()) {
            return true;
        }

        Item item = stack.getItem();

        if (!isAllowedItem(player, registry, PermissionType.USE_ITEM, item)) {
            return false;
        }

        if (item instanceof BowItem && !isAllowedItem(player, registry, PermissionType.USE_BOW, item)) {
            return false;
        }

        if (item instanceof CrossbowItem && !isAllowedItem(player, registry, PermissionType.USE_CROSSBOW, item)) {
            return false;
        }

        if (item instanceof ShieldItem && !isAllowedItem(player, registry, PermissionType.USE_SHIELD, item)) {
            return false;
        }

        return true;
    }

    public static boolean canEquipItem(net.minecraft.server.level.ServerPlayer player, ItemStack stack, RuntimeDefinitionRegistry registry) {
        if (stack.isEmpty()) {
            return true;
        }

        return isAllowedItem(player, registry, PermissionType.EQUIP_ITEM, stack.getItem());
    }

    public static boolean canDamageWithItem(net.minecraft.server.level.ServerPlayer player, ItemStack stack, RuntimeDefinitionRegistry registry) {
        if (stack.isEmpty()) {
            return true;
        }

        return isAllowedItem(player, registry, PermissionType.DAMAGE_WITH_ITEM, stack.getItem());
    }

    public static boolean canMineWithItem(net.minecraft.server.level.ServerPlayer player, ItemStack stack, RuntimeDefinitionRegistry registry) {
        if (stack.isEmpty()) {
            return true;
        }

        return isAllowedItem(player, registry, PermissionType.MINE_WITH_ITEM, stack.getItem());
    }

    public static boolean canBreakBlock(net.minecraft.server.level.ServerPlayer player, BlockState state, RuntimeDefinitionRegistry registry) {
        return isAllowedBlock(player, registry, PermissionType.BREAK_BLOCK, state.getBlock());
    }

    public static boolean canPlaceBlock(net.minecraft.server.level.ServerPlayer player, BlockState state, RuntimeDefinitionRegistry registry) {
        return isAllowedBlock(player, registry, PermissionType.PLACE_BLOCK, state.getBlock());
    }

    public static boolean canInteractBlock(net.minecraft.server.level.ServerPlayer player, BlockState state, RuntimeDefinitionRegistry registry) {
        return isAllowedBlock(player, registry, PermissionType.INTERACT_BLOCK, state.getBlock());
    }

    public static boolean canBreedEntity(net.minecraft.server.level.ServerPlayer player,
                                         EntityType<?> entityType,
                                         RuntimeDefinitionRegistry registry) {
        if (!isRestrictedEntity(registry, PermissionType.BREED_ENTITY, entityType)) {
            return true;
        }

        return hasUnlockedEntityPermission(player, registry, PermissionType.BREED_ENTITY, entityType);
    }

    public static boolean canTameEntity(net.minecraft.server.level.ServerPlayer player,
                                        EntityType<?> entityType,
                                        RuntimeDefinitionRegistry registry) {
        if (!isRestrictedEntity(registry, PermissionType.TAME_ENTITY, entityType)) {
            return true;
        }

        return hasUnlockedEntityPermission(player, registry, PermissionType.TAME_ENTITY, entityType);
    }

    public static boolean canRideEntity(net.minecraft.server.level.ServerPlayer player,
                                        EntityType<?> entityType,
                                        RuntimeDefinitionRegistry registry) {
        if (!isRestrictedEntity(registry, PermissionType.RIDE_ENTITY, entityType)) {
            return true;
        }

        return hasUnlockedEntityPermission(player, registry, PermissionType.RIDE_ENTITY, entityType);
    }

    public static boolean canUseLead(net.minecraft.server.level.ServerPlayer player,
                                     EntityType<?> entityType,
                                     ItemStack stack,
                                     RuntimeDefinitionRegistry registry) {
        if (stack.isEmpty()) {
            return true;
        }

        if (!isRestrictedEntityItem(registry, PermissionType.USE_LEAD, entityType, stack.getItem())) {
            return true;
        }

        return hasUnlockedEntityItemPermission(player, registry, PermissionType.USE_LEAD, entityType, stack.getItem());
    }

    public static boolean isAllowedItem(net.minecraft.server.level.ServerPlayer player,
                                        RuntimeDefinitionRegistry registry,
                                        PermissionType type,
                                        Item item) {
        if (!isRestrictedItem(registry, type, item)) {
            return true;
        }

        return hasUnlockedItemPermission(player, registry, type, item);
    }

    public static boolean isAllowedBlock(net.minecraft.server.level.ServerPlayer player,
                                         RuntimeDefinitionRegistry registry,
                                         PermissionType type,
                                         Block block) {
        if (!isRestrictedBlock(registry, type, block)) {
            return true;
        }

        return hasUnlockedBlockPermission(player, registry, type, block);
    }

    private static boolean isRestrictedItem(RuntimeDefinitionRegistry registry, PermissionType type, Item item) {
        for (SkillDefinition skill : registry.getSkills()) {
            if (skill.isDisabled()) {
                continue;
            }

            for (PermissionDefinition permission : skill.getPermissions()) {
                if (permission.getType() == type
                        && hasNoEntityFilters(permission)
                        && hasNoBlockFilters(permission)
                        && matchesItemFilter(permission, item)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean isRestrictedBlock(RuntimeDefinitionRegistry registry, PermissionType type, Block block) {
        for (SkillDefinition skill : registry.getSkills()) {
            if (skill.isDisabled()) {
                continue;
            }

            for (PermissionDefinition permission : skill.getPermissions()) {
                if (permission.getType() == type
                        && hasNoEntityFilters(permission)
                        && hasNoItemFilters(permission)
                        && matchesBlockFilter(permission, block)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean isRestrictedEntity(RuntimeDefinitionRegistry registry, PermissionType type, EntityType<?> entityType) {
        for (SkillDefinition skill : registry.getSkills()) {
            if (skill.isDisabled()) {
                continue;
            }

            for (PermissionDefinition permission : skill.getPermissions()) {
                if (permission.getType() == type
                        && hasNoItemFilters(permission)
                        && hasNoBlockFilters(permission)
                        && matchesEntityFilter(permission, entityType)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean isRestrictedEntityItem(RuntimeDefinitionRegistry registry,
                                                  PermissionType type,
                                                  EntityType<?> entityType,
                                                  Item item) {
        for (SkillDefinition skill : registry.getSkills()) {
            if (skill.isDisabled()) {
                continue;
            }

            for (PermissionDefinition permission : skill.getPermissions()) {
                if (permission.getType() == type
                        && hasNoBlockFilters(permission)
                        && matchesEntityFilter(permission, entityType)
                        && matchesItemFilter(permission, item)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean hasUnlockedItemPermission(net.minecraft.server.level.ServerPlayer player,
                                                     RuntimeDefinitionRegistry registry,
                                                     PermissionType type,
                                                     Item item) {
        IPlayerProfessionData data = PlayerProfessionService.getRequired(player);

        for (String skillId : data.getUnlockedGlobalSkills()) {
            SkillDefinition skill = registry.getSkill(skillId);
            if (skill == null || skill.isDisabled()) {
                continue;
            }

            for (PermissionDefinition permission : skill.getPermissions()) {
                if (permission.getType() == type
                        && hasNoEntityFilters(permission)
                        && hasNoBlockFilters(permission)
                        && matchesItemFilter(permission, item)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean hasUnlockedBlockPermission(net.minecraft.server.level.ServerPlayer player,
                                                      RuntimeDefinitionRegistry registry,
                                                      PermissionType type,
                                                      Block block) {
        IPlayerProfessionData data = PlayerProfessionService.getRequired(player);

        for (String skillId : data.getUnlockedGlobalSkills()) {
            SkillDefinition skill = registry.getSkill(skillId);
            if (skill == null || skill.isDisabled()) {
                continue;
            }

            for (PermissionDefinition permission : skill.getPermissions()) {
                if (permission.getType() == type
                        && hasNoEntityFilters(permission)
                        && hasNoItemFilters(permission)
                        && matchesBlockFilter(permission, block)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean hasUnlockedEntityPermission(net.minecraft.server.level.ServerPlayer player,
                                                       RuntimeDefinitionRegistry registry,
                                                       PermissionType type,
                                                       EntityType<?> entityType) {
        IPlayerProfessionData data = PlayerProfessionService.getRequired(player);

        for (String skillId : data.getUnlockedGlobalSkills()) {
            SkillDefinition skill = registry.getSkill(skillId);
            if (skill == null || skill.isDisabled()) {
                continue;
            }

            for (PermissionDefinition permission : skill.getPermissions()) {
                if (permission.getType() == type
                        && hasNoItemFilters(permission)
                        && hasNoBlockFilters(permission)
                        && matchesEntityFilter(permission, entityType)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean hasUnlockedEntityItemPermission(net.minecraft.server.level.ServerPlayer player,
                                                           RuntimeDefinitionRegistry registry,
                                                           PermissionType type,
                                                           EntityType<?> entityType,
                                                           Item item) {
        IPlayerProfessionData data = PlayerProfessionService.getRequired(player);

        for (String skillId : data.getUnlockedGlobalSkills()) {
            SkillDefinition skill = registry.getSkill(skillId);
            if (skill == null || skill.isDisabled()) {
                continue;
            }

            for (PermissionDefinition permission : skill.getPermissions()) {
                if (permission.getType() == type
                        && hasNoBlockFilters(permission)
                        && matchesEntityFilter(permission, entityType)
                        && matchesItemFilter(permission, item)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean hasNoItemFilters(PermissionDefinition permission) {
        return permission.getItemIds().isEmpty() && permission.getItemTags().isEmpty();
    }

    private static boolean hasNoBlockFilters(PermissionDefinition permission) {
        return permission.getBlockIds().isEmpty() && permission.getBlockTags().isEmpty();
    }

    private static boolean hasNoEntityFilters(PermissionDefinition permission) {
        return permission.getEntityIds().isEmpty() && permission.getEntityTags().isEmpty();
    }

    private static boolean matchesItemFilter(PermissionDefinition permission, Item item) {
        if (hasNoItemFilters(permission)) {
            return true;
        }

        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(item);
        if (itemId == null) {
            return false;
        }

        for (String rawId : permission.getItemIds()) {
            ResourceLocation candidate = ResourceLocation.tryParse(rawId);
            if (candidate != null && candidate.equals(itemId)) {
                return true;
            }
        }

        for (String rawTag : permission.getItemTags()) {
            ResourceLocation tagId = ResourceLocation.tryParse(rawTag);
            if (tagId != null) {
                TagKey<Item> tagKey = TagKey.create(Registries.ITEM, tagId);
                if (item.builtInRegistryHolder().is(tagKey)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean matchesBlockFilter(PermissionDefinition permission, Block block) {
        if (hasNoBlockFilters(permission)) {
            return true;
        }

        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(block);
        if (blockId == null) {
            return false;
        }

        for (String rawId : permission.getBlockIds()) {
            ResourceLocation candidate = ResourceLocation.tryParse(rawId);
            if (candidate != null && candidate.equals(blockId)) {
                return true;
            }
        }

        for (String rawTag : permission.getBlockTags()) {
            ResourceLocation tagId = ResourceLocation.tryParse(rawTag);
            if (tagId != null) {
                TagKey<Block> tagKey = TagKey.create(Registries.BLOCK, tagId);
                if (block.builtInRegistryHolder().is(tagKey)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean matchesEntityFilter(PermissionDefinition permission, EntityType<?> entityType) {
        if (hasNoEntityFilters(permission)) {
            return true;
        }

        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(entityType);
        if (entityId == null) {
            return false;
        }

        for (String rawId : permission.getEntityIds()) {
            ResourceLocation candidate = ResourceLocation.tryParse(rawId);
            if (candidate != null && candidate.equals(entityId)) {
                return true;
            }
        }

        for (String rawTag : permission.getEntityTags()) {
            ResourceLocation tagId = ResourceLocation.tryParse(rawTag);
            if (tagId != null) {
                TagKey<EntityType<?>> tagKey = TagKey.create(Registries.ENTITY_TYPE, tagId);
                if (entityType.builtInRegistryHolder().is(tagKey)) {
                    return true;
                }
            }
        }

        return false;
    }
}