package com.example.professions.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.example.professions.domain.permission.PermissionDefinition;
import com.example.professions.domain.permission.PermissionType;
import com.example.professions.domain.requirement.RequirementDefinition;
import com.example.professions.domain.requirement.RequirementType;
import com.example.professions.domain.skill.SkillDefinition;
import com.example.professions.domain.skill.SkillUnlockType;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.resources.ResourceLocation;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class SkillDefinitionsLoader {
    private SkillDefinitionsLoader() {
    }

    public static void load(Path skillsDir, RuntimeDefinitionRegistry registry, DefinitionLoadReport report) {
        if (!Files.isDirectory(skillsDir)) {
            report.addIssue(skillsDir.toString(), "Skills directory does not exist");
            return;
        }

        try (Stream<Path> stream = Files.list(skillsDir)) {
            stream.filter(path -> path.getFileName().toString().endsWith(".toml"))
                    .sorted()
                    .forEach(path -> loadOne(path, registry, report));
        } catch (Exception e) {
            report.addIssue(skillsDir.toString(), "Failed to list skill files: " + e.getMessage());
        }
    }

    private static void loadOne(Path path, RuntimeDefinitionRegistry registry, DefinitionLoadReport report) {
        CommentedFileConfig config = null;
        try {
            config = CommentedFileConfig.builder(path).sync().preserveInsertionOrder().build();
            config.load();

            String id = getString(config, "id", "");
            String nameKey = getString(config, "name_key", "");
            String descriptionKey = getString(config, "description_key", "");
            String displayName = getString(config, "display_name", "");
            String displayDescription = getString(config, "description", "");
            String iconType = getString(config, "icon_type", "item");
            String icon = getString(config, "icon", "");
            String unlockTypeRaw = getString(config, "unlock_type", "ACTION");
            int pointCost = getInt(config, "point_cost", 0);
            int pointsReward = getInt(config, "points_reward", 0);
            boolean disabled = getBoolean(config, "disabled", false);
            List<String> parents = getStringList(config, "parents");

            if (!isValidId(id)) {
                report.addIssue(path.toString(), "Invalid or missing skill id: " + id);
                return;
            }

            if (registry.hasSkill(id)) {
                report.addIssue(path.toString(), "Duplicate skill id: " + id);
                return;
            }

            for (String parentId : parents) {
                if (!isValidId(parentId)) {
                    report.addIssue(path.toString(), "Invalid parent skill id: " + parentId);
                }
            }

            SkillUnlockType unlockType;
            try {
                unlockType = SkillUnlockType.fromString(unlockTypeRaw);
            } catch (IllegalArgumentException e) {
                report.addIssue(path.toString(), e.getMessage());
                return;
            }

            List<RequirementDefinition> requirements = readRequirements(config, path, report);
            List<PermissionDefinition> permissions = readPermissions(config, path, report);

            SkillDefinition definition = new SkillDefinition(
                    id,
                    nameKey,
                    descriptionKey,
                    displayName,
                    displayDescription,
                    iconType,
                    icon,
                    unlockType,
                    pointCost,
                    pointsReward,
                    disabled,
                    parents,
                    requirements,
                    permissions
            );

            registry.putSkill(definition);
        } catch (Exception e) {
            report.addIssue(path.toString(), "Failed to load skill: " + e.getMessage());
        } finally {
            if (config != null) {
                config.close();
            }
        }
    }

    private static List<RequirementDefinition> readRequirements(UnmodifiableConfig config, Path path, DefinitionLoadReport report) {
        List<RequirementDefinition> result = new ArrayList<RequirementDefinition>();
        Object rawRequirements = config.get("requirements");
        if (!(rawRequirements instanceof List)) {
            return result;
        }

        List<?> entries = (List<?>) rawRequirements;
        for (Object entryObject : entries) {
            if (!(entryObject instanceof UnmodifiableConfig)) {
                continue;
            }

            UnmodifiableConfig entry = (UnmodifiableConfig) entryObject;

            String id = getString(entry, "id", "");
            String typeRaw = getString(entry, "type", "");
            int amount = getInt(entry, "amount", 1);
            String displayText = getString(entry, "display_text", "");

            if (id.isEmpty()) {
                report.addIssue(path.toString(), "Requirement without id");
                continue;
            }

            RequirementType type;
            try {
                type = RequirementType.fromString(typeRaw);
            } catch (IllegalArgumentException e) {
                report.addIssue(path.toString(), e.getMessage());
                continue;
            }

            List<String> entityIds = getStringList(entry, "entity_ids");
            List<String> entityTags = getStringList(entry, "entity_tags");
            List<String> itemIds = getStringList(entry, "item_ids");
            List<String> itemTags = getStringList(entry, "item_tags");
            List<String> blockIds = getStringList(entry, "block_ids");
            List<String> blockTags = getStringList(entry, "block_tags");
            List<String> skillIds = getStringList(entry, "skill_ids");

            validateResourceList(path, report, "requirement.entity_ids", entityIds);
            validateResourceList(path, report, "requirement.entity_tags", entityTags);
            validateResourceList(path, report, "requirement.item_ids", itemIds);
            validateResourceList(path, report, "requirement.item_tags", itemTags);
            validateResourceList(path, report, "requirement.block_ids", blockIds);
            validateResourceList(path, report, "requirement.block_tags", blockTags);
            validateResourceList(path, report, "requirement.skill_ids", skillIds);

            result.add(new RequirementDefinition(
                    id,
                    type,
                    amount,
                    displayText,
                    entityIds,
                    entityTags,
                    itemIds,
                    itemTags,
                    blockIds,
                    blockTags,
                    skillIds
            ));
        }

        return result;
    }

    private static List<PermissionDefinition> readPermissions(UnmodifiableConfig config, Path path, DefinitionLoadReport report) {
        List<PermissionDefinition> result = new ArrayList<PermissionDefinition>();
        Object rawPermissions = config.get("permissions");
        if (!(rawPermissions instanceof List)) {
            return result;
        }

        List<?> entries = (List<?>) rawPermissions;
        for (Object entryObject : entries) {
            if (!(entryObject instanceof UnmodifiableConfig)) {
                continue;
            }

            UnmodifiableConfig entry = (UnmodifiableConfig) entryObject;

            String typeRaw = getString(entry, "type", "");
            PermissionType type;
            try {
                type = PermissionType.fromString(typeRaw);
            } catch (IllegalArgumentException e) {
                report.addIssue(path.toString(), e.getMessage());
                continue;
            }

            List<String> entityIds = getStringList(entry, "entity_ids");
            List<String> entityTags = getStringList(entry, "entity_tags");
            List<String> itemIds = getStringList(entry, "item_ids");
            List<String> itemTags = getStringList(entry, "item_tags");
            List<String> blockIds = getStringList(entry, "block_ids");
            List<String> blockTags = getStringList(entry, "block_tags");

            validateResourceList(path, report, "permission.entity_ids", entityIds);
            validateResourceList(path, report, "permission.entity_tags", entityTags);
            validateResourceList(path, report, "permission.item_ids", itemIds);
            validateResourceList(path, report, "permission.item_tags", itemTags);
            validateResourceList(path, report, "permission.block_ids", blockIds);
            validateResourceList(path, report, "permission.block_tags", blockTags);

            result.add(new PermissionDefinition(
                    type,
                    entityIds,
                    entityTags,
                    itemIds,
                    itemTags,
                    blockIds,
                    blockTags
            ));
        }

        return result;
    }

    private static void validateResourceList(Path path, DefinitionLoadReport report, String fieldName, List<String> values) {
        for (String value : values) {
            if (!isValidId(value)) {
                report.addIssue(path.toString(), "Invalid " + fieldName + " entry: " + value);
            }
        }
    }

    private static boolean isValidId(String id) {
        return id != null && !id.isEmpty() && ResourceLocation.tryParse(id) != null;
    }

    private static String getString(UnmodifiableConfig config, String key, String defaultValue) {
        Object value = config.get(key);
        return value instanceof String ? (String) value : defaultValue;
    }

    private static int getInt(UnmodifiableConfig config, String key, int defaultValue) {
        Object value = config.get(key);
        return value instanceof Number ? ((Number) value).intValue() : defaultValue;
    }

    private static boolean getBoolean(UnmodifiableConfig config, String key, boolean defaultValue) {
        Object value = config.get(key);
        return value instanceof Boolean ? ((Boolean) value).booleanValue() : defaultValue;
    }

    private static List<String> getStringList(UnmodifiableConfig config, String key) {
        List<String> result = new ArrayList<String>();
        Object value = config.get(key);
        if (value instanceof List) {
            List<?> rawList = (List<?>) value;
            for (Object entry : rawList) {
                if (entry instanceof String) {
                    result.add((String) entry);
                }
            }
        }
        return result;
    }
}