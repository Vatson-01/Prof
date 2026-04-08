package com.example.professions.progress;

import com.example.professions.config.ModServerConfig;
import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.domain.profession.ProfessionSkillNode;
import com.example.professions.domain.requirement.RequirementDefinition;
import com.example.professions.domain.skill.SkillDefinition;
import com.example.professions.domain.skill.SkillUnlockType;
import com.example.professions.player.capability.IPlayerProfessionData;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class UnlockAvailabilityService {
    private UnlockAvailabilityService() {
    }

    public static boolean isSkillUnlockable(ServerPlayer player,
                                            String professionId,
                                            String skillId,
                                            RuntimeDefinitionRegistry registry) {
        ProfessionDefinition profession = registry.getProfession(professionId);
        if (profession == null || !profession.containsSkill(skillId)) {
            return false;
        }

        SkillDefinition skill = registry.getSkill(skillId);
        if (skill == null || skill.isDisabled()) {
            return false;
        }

        if (PlayerProfessionService.isGlobalSkillUnlocked(player, skillId)) {
            return false;
        }

        if (skill.getUnlockType() == SkillUnlockType.ADMIN) {
            return false;
        }

        for (String parentId : skill.getParents()) {
            if (!PlayerProfessionService.isGlobalSkillUnlocked(player, parentId)) {
                return false;
            }
        }

        if (skill.getUnlockType() == SkillUnlockType.POINTS) {
            return PlayerProfessionService.getProfessionPoints(player, professionId) >= skill.getPointCost();
        }

        for (RequirementDefinition requirement : skill.getRequirements()) {
            if (!RequirementProgressService.isRequirementSatisfied(player, professionId, requirement, skillId)) {
                return false;
            }
        }

        return true;
    }

    public static List<String> getUnlockableSkillsForProfession(ServerPlayer player,
                                                                String professionId,
                                                                RuntimeDefinitionRegistry registry) {
        List<String> result = new ArrayList<String>();
        ProfessionDefinition profession = registry.getProfession(professionId);
        if (profession == null) {
            return result;
        }

        for (ProfessionSkillNode node : profession.getSkills()) {
            if (isSkillUnlockable(player, professionId, node.getSkillId(), registry)) {
                result.add(node.getSkillId());
            }
        }

        return result;
    }

    public static void syncUnlockableNotifications(ServerPlayer player, RuntimeDefinitionRegistry registry) {
        String professionId = PlayerProfessionService.getCurrentProfessionId(player);
        if (professionId == null) {
            return;
        }

        ProfessionDefinition profession = registry.getProfession(professionId);
        if (profession == null) {
            return;
        }

        IPlayerProfessionData data = PlayerProfessionService.getRequired(player);
        Set<String> currentlyUnlockable = new HashSet<String>(getUnlockableSkillsForProfession(player, professionId, registry));

        for (ProfessionSkillNode node : profession.getSkills()) {
            String skillId = node.getSkillId();
            boolean unlockable = currentlyUnlockable.contains(skillId);
            boolean notified = data.isUnlockableSkillNotified(skillId);

            if (unlockable && !notified) {
                if (ModServerConfig.NOTIFY_UNLOCKABLE_SKILLS.get()) {
                    SkillDefinition skill = registry.getSkill(skillId);
                    if (skill != null) {
                        player.sendSystemMessage(Component.translatable(
                                "message.professions.skill_unlockable",
                                Component.literal(skill.getResolvedDisplayName())
                        ));
                    } else {
                        player.sendSystemMessage(Component.literal("Навык доступен для открытия: " + skillId));
                    }
                }
                data.markUnlockableSkillNotified(skillId);
            } else if (!unlockable && notified) {
                data.clearUnlockableSkillNotified(skillId);
            }
        }
    }
}