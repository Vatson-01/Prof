package com.example.professions.command;

import com.example.professions.config.ModDefinitionManager;
import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.domain.profession.ProfessionSkillNode;
import com.example.professions.domain.requirement.RequirementDefinition;
import com.example.professions.domain.skill.SkillDefinition;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;

import java.util.ArrayList;
import java.util.List;

public final class ModSuggestionProviders {
    public static final SuggestionProvider<CommandSourceStack> PROFESSION_IDS = (context, builder) -> {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        List<String> ids = new ArrayList<String>();

        for (ProfessionDefinition definition : registry.getProfessions()) {
            ids.add(definition.getId());
        }

        return SharedSuggestionProvider.suggest(ids, builder);
    };

    public static final SuggestionProvider<CommandSourceStack> ALL_SKILL_IDS = (context, builder) -> {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        List<String> ids = new ArrayList<String>();

        for (SkillDefinition definition : registry.getSkills()) {
            ids.add(definition.getId());
        }

        return SharedSuggestionProvider.suggest(ids, builder);
    };

    private ModSuggestionProviders() {
    }

    public static SuggestionProvider<CommandSourceStack> skillsForProfession(final String professionArgumentName) {
        return (context, builder) -> {
            RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
            String professionId = getResourceLocationArgument(context, professionArgumentName);
            if (professionId == null) {
                return ALL_SKILL_IDS.getSuggestions(context, builder);
            }

            ProfessionDefinition profession = registry.getProfession(professionId);
            if (profession == null) {
                return ALL_SKILL_IDS.getSuggestions(context, builder);
            }

            List<String> ids = new ArrayList<String>();
            for (ProfessionSkillNode node : profession.getSkills()) {
                ids.add(node.getSkillId());
            }

            return SharedSuggestionProvider.suggest(ids, builder);
        };
    }

    public static SuggestionProvider<CommandSourceStack> requirementsForSkill(final String skillArgumentName) {
        return (context, builder) -> {
            RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
            String skillId = getResourceLocationArgument(context, skillArgumentName);
            if (skillId == null) {
                return SharedSuggestionProvider.suggest(new ArrayList<String>(), builder);
            }

            SkillDefinition skill = registry.getSkill(skillId);
            if (skill == null) {
                return SharedSuggestionProvider.suggest(new ArrayList<String>(), builder);
            }

            List<String> ids = new ArrayList<String>();
            for (RequirementDefinition requirement : skill.getRequirements()) {
                ids.add(requirement.getId());
            }

            return SharedSuggestionProvider.suggest(ids, builder);
        };
    }

    private static String getResourceLocationArgument(CommandContext<CommandSourceStack> context, String name) {
        try {
            return ResourceLocationArgument.getId(context, name).toString();
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @SuppressWarnings("unused")
    private static String getStringArgument(CommandContext<CommandSourceStack> context, String name) {
        try {
            return StringArgumentType.getString(context, name);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}