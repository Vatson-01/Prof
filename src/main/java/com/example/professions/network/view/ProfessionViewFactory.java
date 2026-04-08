package com.example.professions.network.view;

import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.domain.profession.ProfessionSkillNode;
import com.example.professions.domain.requirement.RequirementDefinition;
import com.example.professions.domain.requirement.RequirementType;
import com.example.professions.domain.skill.SkillDefinition;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.progress.RequirementProgressService;
import com.example.professions.progress.UnlockAvailabilityService;
import com.example.professions.registry.RuntimeDefinitionRegistry;

import java.util.ArrayList;
import java.util.List;

public final class ProfessionViewFactory {
    private ProfessionViewFactory() {
    }

    public static List<ProfessionSelectionEntry> buildProfessionSelectionEntries(RuntimeDefinitionRegistry registry) {
        List<ProfessionSelectionEntry> result = new ArrayList<ProfessionSelectionEntry>();

        for (ProfessionDefinition profession : registry.getProfessions()) {
            if (!profession.isVisible()) {
                continue;
            }

            result.add(new ProfessionSelectionEntry(
                    profession.getId(),
                    profession.getResolvedDisplayName(),
                    profession.getResolvedDisplayDescription(),
                    profession.getIconType(),
                    profession.getIcon()
            ));
        }

        return result;
    }

    public static List<ProfessionTreeSkillView> buildProfessionTreeSkills(net.minecraft.server.level.ServerPlayer player,
                                                                          String professionId,
                                                                          RuntimeDefinitionRegistry registry) {
        List<ProfessionTreeSkillView> result = new ArrayList<ProfessionTreeSkillView>();
        ProfessionDefinition profession = registry.getProfession(professionId);
        if (profession == null) {
            return result;
        }

        for (ProfessionSkillNode node : profession.getSkills()) {
            SkillDefinition skill = registry.getSkill(node.getSkillId());
            if (skill == null) {
                continue;
            }

            boolean unlocked = PlayerProfessionService.isGlobalSkillUnlocked(player, skill.getId());
            boolean unlockable = UnlockAvailabilityService.isSkillUnlockable(player, professionId, skill.getId(), registry);

            result.add(new ProfessionTreeSkillView(
                    skill.getId(),
                    skill.getResolvedDisplayName(),
                    skill.getResolvedDisplayDescription(),
                    skill.getIconType(),
                    skill.getIcon(),
                    skill.getUnlockType().name(),
                    skill.getPointCost(),
                    skill.getPointsReward(),
                    node.getX(),
                    node.getY(),
                    unlocked,
                    unlockable,
                    skill.getParents(),
                    buildRequirementLines(player, professionId, skill, registry)
            ));
        }

        return result;
    }

    private static List<String> buildRequirementLines(net.minecraft.server.level.ServerPlayer player,
                                                      String professionId,
                                                      SkillDefinition skill,
                                                      RuntimeDefinitionRegistry registry) {
        List<String> result = new ArrayList<String>();

        if (!skill.getParents().isEmpty()) {
            List<String> parentNames = new ArrayList<String>();
            for (String parentId : skill.getParents()) {
                SkillDefinition parent = registry.getSkill(parentId);
                parentNames.add(parent != null ? parent.getResolvedDisplayName() : parentId);
            }
            result.add("Требуются навыки: " + joinList(parentNames));
        }

        for (RequirementDefinition requirement : skill.getRequirements()) {
            if (requirement.getType() == RequirementType.UNLOCK_SKILL) {
                int done = 0;
                List<String> requirementSkillNames = new ArrayList<String>();

                for (String linkedSkillId : requirement.getSkillIds()) {
                    if (PlayerProfessionService.isGlobalSkillUnlocked(player, linkedSkillId)) {
                        done++;
                    }

                    SkillDefinition linkedSkill = registry.getSkill(linkedSkillId);
                    requirementSkillNames.add(linkedSkill != null ? linkedSkill.getResolvedDisplayName() : linkedSkillId);
                }

                String label = resolveRequirementDisplayText(requirement);
                result.add(label + ": " + done + "/" + requirement.getSkillIds().size() + " (" + joinList(requirementSkillNames) + ")");
            } else {
                int progress = PlayerProfessionService.getRequirementProgress(
                        player,
                        professionId,
                        RequirementProgressService.makeProgressKey(skill.getId(), requirement.getId())
                );

                String label = resolveRequirementDisplayText(requirement);
                result.add(label + ": " + progress + "/" + requirement.getAmount());
            }
        }

        if ("POINTS".equals(skill.getUnlockType().name())) {
            result.add("Нужно очков: " + skill.getPointCost());
        }

        if (skill.getPointsReward() > 0) {
            result.add("Награда: " + skill.getPointsReward() + " очк.");
        }

        return result;
    }

    private static String resolveRequirementDisplayText(RequirementDefinition requirement) {
        if (requirement.getDisplayText() != null && !requirement.getDisplayText().isEmpty()) {
            return requirement.getDisplayText();
        }

        switch (requirement.getType()) {
            case KILL_ENTITY:
                return "Убить " + joinTargets(requirement.getEntityIds(), requirement.getEntityTags());
            case CRAFT_ITEM:
                return "Скрафтить " + joinTargets(requirement.getItemIds(), requirement.getItemTags());
            case MINE_BLOCK:
                return "Добыть " + joinTargets(requirement.getBlockIds(), requirement.getBlockTags());
            case OBTAIN_ITEM:
                return "Получить " + joinTargets(requirement.getItemIds(), requirement.getItemTags());
            case UNLOCK_SKILL:
                return "Открыть навыки";
            case TAME_ENTITY:
                return "Приручить " + joinTargets(requirement.getEntityIds(), requirement.getEntityTags());
            case BREAK_BLOCK:
                return "Разрушить " + joinTargets(requirement.getBlockIds(), requirement.getBlockTags());
            case BREED_ENTITY:
                return "Развести " + joinTargets(requirement.getEntityIds(), requirement.getEntityTags());
            case TILL_BLOCK:
                return "Вспахать " + joinTargets(requirement.getBlockIds(), requirement.getBlockTags());
            case SWING:
                return "Сделать взмах";
            case HIT_ENTITY:
                return "Ударить " + joinTargets(requirement.getEntityIds(), requirement.getEntityTags());
            case HIT_PLAYER:
                return "Ударить игроков";
            case KILL_PLAYER:
                return "Убить игроков";
            case DEAL_DAMAGE_ENTITY:
                return "Нанести урон " + joinTargets(requirement.getEntityIds(), requirement.getEntityTags());
            case DEAL_DAMAGE_PLAYER:
                return "Нанести урон игрокам";
            default:
                return requirement.getId();
        }
    }

    private static String joinTargets(List<String> ids, List<String> tags) {
        List<String> parts = new ArrayList<String>();

        for (String id : ids) {
            parts.add(humanizeId(id));
        }

        for (String tag : tags) {
            parts.add("#" + humanizeId(tag));
        }

        if (parts.isEmpty()) {
            return "объекты";
        }

        return joinList(parts);
    }

    private static String joinList(List<String> values) {
        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(values.get(i));
        }

        return builder.toString();
    }

    private static String humanizeId(String id) {
        int colonIndex = id.indexOf(':');
        String path = colonIndex >= 0 ? id.substring(colonIndex + 1) : id;
        return path.replace('_', ' ');
    }
}