package com.example.professions.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.domain.profession.ProfessionSkillNode;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.resources.ResourceLocation;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class ProfessionDefinitionsLoader {
    private ProfessionDefinitionsLoader() {
    }

    public static void load(Path professionsDir, RuntimeDefinitionRegistry registry, DefinitionLoadReport report) {
        if (!Files.isDirectory(professionsDir)) {
            report.addIssue(professionsDir.toString(), "Professions directory does not exist");
            return;
        }

        try (Stream<Path> stream = Files.list(professionsDir)) {
            stream.filter(path -> path.getFileName().toString().endsWith(".toml"))
                    .sorted()
                    .forEach(path -> loadOne(path, registry, report));
        } catch (Exception e) {
            report.addIssue(professionsDir.toString(), "Failed to list profession files: " + e.getMessage());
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
            String description = getString(config, "description", "");
            String iconType = getString(config, "icon_type", "item");
            String icon = getString(config, "icon", "");
            boolean visible = getBoolean(config, "visible", true);

            if (!isValidId(id)) {
                report.addIssue(path.toString(), "Invalid or missing profession id: " + id);
                return;
            }

            if (registry.hasProfession(id)) {
                report.addIssue(path.toString(), "Duplicate profession id: " + id);
                return;
            }

            List<ProfessionSkillNode> skillNodes = new ArrayList<ProfessionSkillNode>();
            Object skillsValue = config.get("skills");
            if (skillsValue instanceof List) {
                List<?> rawSkills = (List<?>) skillsValue;
                for (Object rawEntry : rawSkills) {
                    if (!(rawEntry instanceof UnmodifiableConfig)) {
                        continue;
                    }

                    UnmodifiableConfig entry = (UnmodifiableConfig) rawEntry;
                    String skillId = getString(entry, "skill_id", "");
                    int x = getInt(entry, "x", 0);
                    int y = getInt(entry, "y", 0);
                    boolean nodeVisible = getBoolean(entry, "visible", true);

                    if (!isValidId(skillId)) {
                        report.addIssue(path.toString(), "Invalid skill_id in profession layout: " + skillId);
                        continue;
                    }

                    if (!registry.hasSkill(skillId)) {
                        report.addIssue(path.toString(), "Profession references missing skill: " + skillId);
                        continue;
                    }

                    skillNodes.add(new ProfessionSkillNode(skillId, x, y, nodeVisible));
                }
            }

            ProfessionDefinition definition = new ProfessionDefinition(
                    id,
                    nameKey,
                    descriptionKey,
                    displayName,
                    description,
                    iconType,
                    icon,
                    visible,
                    skillNodes
            );

            registry.putProfession(definition);
        } catch (Exception e) {
            report.addIssue(path.toString(), "Failed to load profession: " + e.getMessage());
        } finally {
            if (config != null) {
                config.close();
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
}