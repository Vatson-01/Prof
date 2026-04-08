package com.example.professions.progress;

import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.domain.profession.ProfessionSkillNode;
import com.example.professions.domain.requirement.RequirementDefinition;
import com.example.professions.domain.requirement.RequirementType;
import com.example.professions.domain.skill.SkillDefinition;
import com.example.professions.domain.skill.SkillUnlockType;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

public final class RequirementProgressService {
    private RequirementProgressService() {
    }

    public static String makeProgressKey(String skillId, String requirementId) {
        return skillId + "#" + requirementId;
    }

    public static void incrementKillEntityProgress(ServerPlayer player, EntityType<?> entityType, int amount, RuntimeDefinitionRegistry registry) {
        processEntityRequirement(player, entityType, amount, registry, RequirementType.KILL_ENTITY);
    }

    public static void incrementKillPlayerProgress(ServerPlayer player, int amount, RuntimeDefinitionRegistry registry) {
        processFlatRequirement(player, amount, registry, RequirementType.KILL_PLAYER);
    }

    public static void incrementCraftItemProgress(ServerPlayer player, Item item, int amount, RuntimeDefinitionRegistry registry) {
        processItemRequirement(player, item, amount, registry, RequirementType.CRAFT_ITEM);
    }

    public static void incrementObtainItemProgress(ServerPlayer player, Item item, int amount, RuntimeDefinitionRegistry registry) {
        processItemRequirement(player, item, amount, registry, RequirementType.OBTAIN_ITEM);
    }

    public static void incrementBreakBlockProgress(ServerPlayer player, Block block, int amount, RuntimeDefinitionRegistry registry) {
        processBlockRequirement(player, block, amount, registry, RequirementType.BREAK_BLOCK);
    }

    public static void incrementTillBlockProgress(ServerPlayer player, Block block, int amount, RuntimeDefinitionRegistry registry) {
        processBlockRequirement(player, block, amount, registry, RequirementType.TILL_BLOCK);
    }

    public static void incrementHitEntityProgress(ServerPlayer player, EntityType<?> entityType, int amount, RuntimeDefinitionRegistry registry) {
        processEntityRequirement(player, entityType, amount, registry, RequirementType.HIT_ENTITY);
    }

    public static void incrementHitPlayerProgress(ServerPlayer player, int amount, RuntimeDefinitionRegistry registry) {
        processFlatRequirement(player, amount, registry, RequirementType.HIT_PLAYER);
    }

    public static void incrementDealDamageEntityProgress(ServerPlayer player, EntityType<?> entityType, float amount, RuntimeDefinitionRegistry registry) {
        processEntityRequirement(player, entityType, Math.max(1, Math.round(amount)), registry, RequirementType.DEAL_DAMAGE_ENTITY);
    }

    public static void incrementDealDamagePlayerProgress(ServerPlayer player, float amount, RuntimeDefinitionRegistry registry) {
        processFlatRequirement(player, Math.max(1, Math.round(amount)), registry, RequirementType.DEAL_DAMAGE_PLAYER);
    }

    public static void incrementSwingProgress(ServerPlayer player, Item itemInMainHand, int amount, RuntimeDefinitionRegistry registry) {
        processItemRequirement(player, itemInMainHand, amount, registry, RequirementType.SWING);
    }

    public static String getActionSkillClaimError(ServerPlayer player,
                                                  String professionId,
                                                  String skillId,
                                                  RuntimeDefinitionRegistry registry) {
        if (!UnlockAvailabilityService.isSkillUnlockable(player, professionId, skillId, registry)) {
            ProfessionDefinition profession = registry.getProfession(professionId);
            if (profession == null) {
                return "Unknown profession id: " + professionId;
            }

            if (!profession.containsSkill(skillId)) {
                return "Skill " + skillId + " is not present in profession layout " + professionId;
            }

            SkillDefinition skill = registry.getSkill(skillId);
            if (skill == null) {
                return "Unknown skill id: " + skillId;
            }

            if (skill.isDisabled()) {
                return "Skill " + skillId + " is disabled";
            }

            if (skill.getUnlockType() != SkillUnlockType.ACTION) {
                return "Skill " + skillId + " is not an ACTION skill";
            }

            if (PlayerProfessionService.isGlobalSkillUnlocked(player, skillId)) {
                return "Skill " + skillId + " is already unlocked";
            }

            for (String parentId : skill.getParents()) {
                if (!PlayerProfessionService.isGlobalSkillUnlocked(player, parentId)) {
                    return "Missing parent skill: " + parentId;
                }
            }

            for (RequirementDefinition requirement : skill.getRequirements()) {
                if (!isRequirementSatisfied(player, professionId, requirement, skillId)) {
                    return "Requirement not completed: " + requirement.getId();
                }
            }

            return "Skill " + skillId + " is not unlockable";
        }

        return null;
    }

    public static boolean claimActionSkill(ServerPlayer player,
                                           String professionId,
                                           String skillId,
                                           RuntimeDefinitionRegistry registry) {
        String error = getActionSkillClaimError(player, professionId, skillId, registry);
        if (error != null) {
            return false;
        }

        SkillDefinition skill = registry.getSkill(skillId);
        PlayerProfessionService.unlockProfessionSkill(player, professionId, skillId);

        if (skill != null && skill.getPointsReward() > 0) {
            PlayerProfessionService.addProfessionPoints(player, professionId, skill.getPointsReward());
        }

        UnlockAvailabilityService.syncUnlockableNotifications(player, registry);
        return true;
    }

    public static boolean isRequirementSatisfied(ServerPlayer player,
                                                 String professionId,
                                                 RequirementDefinition requirement,
                                                 String skillId) {
        if (requirement.getType() == RequirementType.UNLOCK_SKILL) {
            for (String requiredSkillId : requirement.getSkillIds()) {
                if (!PlayerProfessionService.isGlobalSkillUnlocked(player, requiredSkillId)) {
                    return false;
                }
            }
            return true;
        }

        int progress = PlayerProfessionService.getRequirementProgress(
                player,
                professionId,
                makeProgressKey(skillId, requirement.getId())
        );

        return progress >= requirement.getAmount();
    }

    private static void processFlatRequirement(ServerPlayer player,
                                               int amount,
                                               RuntimeDefinitionRegistry registry,
                                               RequirementType targetType) {
        String professionId = PlayerProfessionService.getCurrentProfessionId(player);
        if (professionId == null) {
            return;
        }

        ProfessionDefinition profession = registry.getProfession(professionId);
        if (profession == null) {
            return;
        }

        for (ProfessionSkillNode node : profession.getSkills()) {
            SkillDefinition skill = registry.getSkill(node.getSkillId());
            if (skill == null || skill.isDisabled() || skill.getUnlockType() != SkillUnlockType.ACTION) {
                continue;
            }

            if (PlayerProfessionService.isGlobalSkillUnlocked(player, skill.getId())) {
                continue;
            }

            for (RequirementDefinition requirement : skill.getRequirements()) {
                if (requirement.getType() == targetType) {
                    PlayerProfessionService.addRequirementProgress(
                            player,
                            professionId,
                            makeProgressKey(skill.getId(), requirement.getId()),
                            amount
                    );
                }
            }
        }
    }

    private static void processEntityRequirement(ServerPlayer player,
                                                 EntityType<?> entityType,
                                                 int amount,
                                                 RuntimeDefinitionRegistry registry,
                                                 RequirementType targetType) {
        String professionId = PlayerProfessionService.getCurrentProfessionId(player);
        if (professionId == null) {
            return;
        }

        ProfessionDefinition profession = registry.getProfession(professionId);
        if (profession == null) {
            return;
        }

        for (ProfessionSkillNode node : profession.getSkills()) {
            SkillDefinition skill = registry.getSkill(node.getSkillId());
            if (skill == null || skill.isDisabled() || skill.getUnlockType() != SkillUnlockType.ACTION) {
                continue;
            }

            if (PlayerProfessionService.isGlobalSkillUnlocked(player, skill.getId())) {
                continue;
            }

            for (RequirementDefinition requirement : skill.getRequirements()) {
                if (requirement.getType() != targetType) {
                    continue;
                }

                if (matchesEntityRequirement(entityType, requirement)) {
                    PlayerProfessionService.addRequirementProgress(
                            player,
                            professionId,
                            makeProgressKey(skill.getId(), requirement.getId()),
                            amount
                    );
                }
            }
        }
    }

    private static void processItemRequirement(ServerPlayer player,
                                               Item item,
                                               int amount,
                                               RuntimeDefinitionRegistry registry,
                                               RequirementType targetType) {
        String professionId = PlayerProfessionService.getCurrentProfessionId(player);
        if (professionId == null) {
            return;
        }

        ProfessionDefinition profession = registry.getProfession(professionId);
        if (profession == null) {
            return;
        }

        for (ProfessionSkillNode node : profession.getSkills()) {
            SkillDefinition skill = registry.getSkill(node.getSkillId());
            if (skill == null || skill.isDisabled() || skill.getUnlockType() != SkillUnlockType.ACTION) {
                continue;
            }

            if (PlayerProfessionService.isGlobalSkillUnlocked(player, skill.getId())) {
                continue;
            }

            for (RequirementDefinition requirement : skill.getRequirements()) {
                if (requirement.getType() != targetType) {
                    continue;
                }

                if (matchesItemRequirement(item, requirement)) {
                    PlayerProfessionService.addRequirementProgress(
                            player,
                            professionId,
                            makeProgressKey(skill.getId(), requirement.getId()),
                            amount
                    );
                }
            }
        }
    }

    private static void processBlockRequirement(ServerPlayer player,
                                                Block block,
                                                int amount,
                                                RuntimeDefinitionRegistry registry,
                                                RequirementType targetType) {
        String professionId = PlayerProfessionService.getCurrentProfessionId(player);
        if (professionId == null) {
            return;
        }

        ProfessionDefinition profession = registry.getProfession(professionId);
        if (profession == null) {
            return;
        }

        for (ProfessionSkillNode node : profession.getSkills()) {
            SkillDefinition skill = registry.getSkill(node.getSkillId());
            if (skill == null || skill.isDisabled() || skill.getUnlockType() != SkillUnlockType.ACTION) {
                continue;
            }

            if (PlayerProfessionService.isGlobalSkillUnlocked(player, skill.getId())) {
                continue;
            }

            for (RequirementDefinition requirement : skill.getRequirements()) {
                if (requirement.getType() != targetType) {
                    continue;
                }

                if (matchesBlockRequirement(block, requirement)) {
                    PlayerProfessionService.addRequirementProgress(
                            player,
                            professionId,
                            makeProgressKey(skill.getId(), requirement.getId()),
                            amount
                    );
                }
            }
        }
    }

    private static boolean matchesEntityRequirement(EntityType<?> entityType, RequirementDefinition requirement) {
        if (requirement.getEntityIds().isEmpty() && requirement.getEntityTags().isEmpty()) {
            return true;
        }

        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(entityType);
        if (entityId != null) {
            for (String rawId : requirement.getEntityIds()) {
                ResourceLocation candidate = ResourceLocation.tryParse(rawId);
                if (candidate != null && candidate.equals(entityId)) {
                    return true;
                }
            }

            for (String rawTag : requirement.getEntityTags()) {
                ResourceLocation tagId = ResourceLocation.tryParse(rawTag);
                if (tagId != null) {
                    TagKey<EntityType<?>> tagKey = TagKey.create(Registries.ENTITY_TYPE, tagId);
                    if (entityType.builtInRegistryHolder().is(tagKey)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private static boolean matchesItemRequirement(Item item, RequirementDefinition requirement) {
        if (requirement.getItemIds().isEmpty() && requirement.getItemTags().isEmpty()) {
            return true;
        }

        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(item);
        if (itemId != null) {
            for (String rawId : requirement.getItemIds()) {
                ResourceLocation candidate = ResourceLocation.tryParse(rawId);
                if (candidate != null && candidate.equals(itemId)) {
                    return true;
                }
            }

            for (String rawTag : requirement.getItemTags()) {
                ResourceLocation tagId = ResourceLocation.tryParse(rawTag);
                if (tagId != null) {
                    TagKey<Item> tagKey = TagKey.create(Registries.ITEM, tagId);
                    if (item.builtInRegistryHolder().is(tagKey)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private static boolean matchesBlockRequirement(Block block, RequirementDefinition requirement) {
        if (requirement.getBlockIds().isEmpty() && requirement.getBlockTags().isEmpty()) {
            return true;
        }

        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(block);
        if (blockId != null) {
            for (String rawId : requirement.getBlockIds()) {
                ResourceLocation candidate = ResourceLocation.tryParse(rawId);
                if (candidate != null && candidate.equals(blockId)) {
                    return true;
                }
            }

            for (String rawTag : requirement.getBlockTags()) {
                ResourceLocation tagId = ResourceLocation.tryParse(rawTag);
                if (tagId != null) {
                    TagKey<Block> tagKey = TagKey.create(Registries.BLOCK, tagId);
                    if (block.builtInRegistryHolder().is(tagKey)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }
}