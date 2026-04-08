package com.example.professions.config;

import com.example.professions.ModConstants;
import com.example.professions.ProfessionsMod;
import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.domain.requirement.RequirementDefinition;
import com.example.professions.domain.requirement.RequirementType;
import com.example.professions.domain.skill.SkillDefinition;
import com.example.professions.domain.skill.SkillUnlockType;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public final class ModDefinitionManager {
    private static final RuntimeDefinitionRegistry REGISTRY = new RuntimeDefinitionRegistry();
    private static DefinitionLoadReport lastReport = new DefinitionLoadReport();

    private ModDefinitionManager() {
    }

    public static synchronized void reload(MinecraftServer server) {
        Path worldRoot = server.getWorldPath(LevelResource.ROOT);
        Path rootDir = worldRoot.resolve("serverconfig").resolve(ModConstants.DEFINITIONS_ROOT_DIR);
        Path professionsDir = rootDir.resolve(ModConstants.PROFESSIONS_DIR);
        Path skillsDir = rootDir.resolve(ModConstants.SKILLS_DIR);

        ensureDirectories(rootDir, professionsDir, skillsDir);
        ensureExampleFiles(professionsDir, skillsDir);

        RuntimeDefinitionRegistry nextRegistry = new RuntimeDefinitionRegistry();
        DefinitionLoadReport report = new DefinitionLoadReport();

        SkillDefinitionsLoader.load(skillsDir, nextRegistry, report);
        ProfessionDefinitionsLoader.load(professionsDir, nextRegistry, report);

        validateSkills(nextRegistry, report);
        validateParentCycles(nextRegistry, report);

        report.setLoadedSkills(nextRegistry.getSkillCount());
        report.setLoadedProfessions(nextRegistry.getProfessionCount());

        REGISTRY.clear();
        for (SkillDefinition skill : nextRegistry.getSkills()) {
            REGISTRY.putSkill(skill);
        }
        for (ProfessionDefinition profession : nextRegistry.getProfessions()) {
            REGISTRY.putProfession(profession);
        }

        lastReport = report;

        ProfessionsMod.LOGGER.info(
                "Loaded {} professions and {} skills",
                Integer.valueOf(report.getLoadedProfessions()),
                Integer.valueOf(report.getLoadedSkills())
        );

        for (DefinitionLoadIssue issue : report.getIssues()) {
            ProfessionsMod.LOGGER.warn("Definition issue: {}", issue.toString());
        }
    }

    public static synchronized RuntimeDefinitionRegistry getRegistry() {
        return REGISTRY;
    }

    public static synchronized DefinitionLoadReport getLastReport() {
        return lastReport;
    }

    private static void validateSkills(RuntimeDefinitionRegistry registry, DefinitionLoadReport report) {
        for (SkillDefinition skill : registry.getSkills()) {
            if (skill.getUnlockType() == SkillUnlockType.POINTS && skill.getPointCost() <= 0) {
                report.addIssue(skill.getId(), "POINTS skill should have point_cost > 0");
            }

            if (skill.getUnlockType() == SkillUnlockType.ADMIN && skill.getPointCost() > 0) {
                report.addIssue(skill.getId(), "ADMIN skill should not use point_cost");
            }

            for (String parentId : skill.getParents()) {
                if (!registry.hasSkill(parentId)) {
                    report.addIssue(skill.getId(), "Missing parent skill: " + parentId);
                }
            }

            for (RequirementDefinition requirement : skill.getRequirements()) {
                if (requirement.getType() == RequirementType.UNLOCK_SKILL) {
                    for (String requiredSkillId : requirement.getSkillIds()) {
                        if (!registry.hasSkill(requiredSkillId)) {
                            report.addIssue(skill.getId(), "unlock_skill requirement references missing skill: " + requiredSkillId);
                        }
                    }
                }
            }
        }
    }

    private static void validateParentCycles(RuntimeDefinitionRegistry registry, DefinitionLoadReport report) {
        Set<String> visited = new HashSet<String>();
        Set<String> recursion = new HashSet<String>();

        for (SkillDefinition skill : registry.getSkills()) {
            if (detectCycle(skill.getId(), registry, visited, recursion)) {
                report.addIssue(skill.getId(), "Parent dependency cycle detected");
            }
        }
    }

    private static boolean detectCycle(String skillId,
                                       RuntimeDefinitionRegistry registry,
                                       Set<String> visited,
                                       Set<String> recursion) {
        if (recursion.contains(skillId)) {
            return true;
        }

        if (visited.contains(skillId)) {
            return false;
        }

        visited.add(skillId);
        recursion.add(skillId);

        SkillDefinition definition = registry.getSkill(skillId);
        if (definition != null) {
            for (String parentId : definition.getParents()) {
                if (registry.hasSkill(parentId) && detectCycle(parentId, registry, visited, recursion)) {
                    return true;
                }
            }
        }

        recursion.remove(skillId);
        return false;
    }

    private static void ensureDirectories(Path rootDir, Path professionsDir, Path skillsDir) {
        try {
            Files.createDirectories(rootDir);
            Files.createDirectories(professionsDir);
            Files.createDirectories(skillsDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create definition directories", e);
        }
    }

    private static void ensureExampleFiles(Path professionsDir, Path skillsDir) {
        writeIfAbsent(skillsDir.resolve("copper_tools.toml"), buildCopperToolsSkill());
        writeIfAbsent(skillsDir.resolve("iron_tools.toml"), buildIronToolsSkill());
        writeIfAbsent(professionsDir.resolve("blacksmith.toml"), buildBlacksmithProfession());

        writeIfAbsent(skillsDir.resolve("test_intro.toml"), buildTestIntroSkill());
        writeIfAbsent(skillsDir.resolve("test_points_demo.toml"), buildTestPointsDemoSkill());
        writeIfAbsent(skillsDir.resolve("test_admin_demo.toml"), buildTestAdminDemoSkill());

        writeIfAbsent(skillsDir.resolve("test_req_kill_entity.toml"), buildActionRequirementSkill(
                "skills:test_req_kill_entity",
                "Тест - KILL_ENTITY",
                "Пример требования на убийство сущности.",
                "minecraft:iron_sword",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"kill_cows\"\n" +
                        "display_text = \"Убить коров\"\n" +
                        "type = \"KILL_ENTITY\"\n" +
                        "amount = 10\n" +
                        "entity_ids = [\"minecraft:cow\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_craft_item.toml"), buildActionRequirementSkill(
                "skills:test_req_craft_item",
                "Тест - CRAFT_ITEM",
                "Пример требования на крафт предмета.",
                "minecraft:crafting_table",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"craft_stone_pickaxe\"\n" +
                        "display_text = \"Скрафтить каменную кирку\"\n" +
                        "type = \"CRAFT_ITEM\"\n" +
                        "amount = 1\n" +
                        "item_ids = [\"minecraft:stone_pickaxe\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_mine_block.toml"), buildActionRequirementSkill(
                "skills:test_req_mine_block",
                "Тест - MINE_BLOCK",
                "Пример требования на добычу блока.",
                "minecraft:stone",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"mine_stone\"\n" +
                        "display_text = \"Добыть камень\"\n" +
                        "type = \"MINE_BLOCK\"\n" +
                        "amount = 16\n" +
                        "block_ids = [\"minecraft:stone\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_obtain_item.toml"), buildActionRequirementSkill(
                "skills:test_req_obtain_item",
                "Тест - OBTAIN_ITEM",
                "Пример требования на получение предмета.",
                "minecraft:iron_ingot",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"obtain_iron\"\n" +
                        "display_text = \"Получить железные слитки\"\n" +
                        "type = \"OBTAIN_ITEM\"\n" +
                        "amount = 8\n" +
                        "item_ids = [\"minecraft:iron_ingot\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_unlock_skill.toml"), buildActionRequirementSkill(
                "skills:test_req_unlock_skill",
                "Тест - UNLOCK_SKILL",
                "Пример требования на открытие другого навыка.",
                "minecraft:book",
                arrayOf(),
                "[[requirements]]\n" +
                        "id = \"unlock_intro\"\n" +
                        "display_text = \"Открыть навык Тест - старт\"\n" +
                        "type = \"UNLOCK_SKILL\"\n" +
                        "amount = 1\n" +
                        "skill_ids = [\"skills:test_intro\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_tame_entity.toml"), buildActionRequirementSkill(
                "skills:test_req_tame_entity",
                "Тест - TAME_ENTITY",
                "Пример требования на приручение сущности.",
                "minecraft:bone",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"tame_wolf\"\n" +
                        "display_text = \"Приручить волка\"\n" +
                        "type = \"TAME_ENTITY\"\n" +
                        "amount = 1\n" +
                        "entity_ids = [\"minecraft:wolf\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_break_block.toml"), buildActionRequirementSkill(
                "skills:test_req_break_block",
                "Тест - BREAK_BLOCK",
                "Пример требования на разрушение блока.",
                "minecraft:oak_log",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"break_logs\"\n" +
                        "display_text = \"Разрушить брёвна\"\n" +
                        "type = \"BREAK_BLOCK\"\n" +
                        "amount = 16\n" +
                        "block_tags = [\"minecraft:logs\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_breed_entity.toml"), buildActionRequirementSkill(
                "skills:test_req_breed_entity",
                "Тест - BREED_ENTITY",
                "Пример требования на разведение животных.",
                "minecraft:wheat",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"breed_cows\"\n" +
                        "display_text = \"Развести коров\"\n" +
                        "type = \"BREED_ENTITY\"\n" +
                        "amount = 4\n" +
                        "entity_ids = [\"minecraft:cow\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_till_block.toml"), buildActionRequirementSkill(
                "skills:test_req_till_block",
                "Тест - TILL_BLOCK",
                "Пример требования на вспашку земли.",
                "minecraft:iron_hoe",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"till_dirt\"\n" +
                        "display_text = \"Вспахать землю\"\n" +
                        "type = \"TILL_BLOCK\"\n" +
                        "amount = 16\n" +
                        "block_ids = [\"minecraft:dirt\", \"minecraft:grass_block\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_swing.toml"), buildActionRequirementSkill(
                "skills:test_req_swing",
                "Тест - SWING",
                "Пример требования на взмах рукой.",
                "minecraft:stick",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"swing_hand\"\n" +
                        "display_text = \"Сделать взмах рукой\"\n" +
                        "type = \"SWING\"\n" +
                        "amount = 25\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_hit_entity.toml"), buildActionRequirementSkill(
                "skills:test_req_hit_entity",
                "Тест - HIT_ENTITY",
                "Пример требования на удар по сущности.",
                "minecraft:stone_sword",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"hit_zombies\"\n" +
                        "display_text = \"Ударить зомби\"\n" +
                        "type = \"HIT_ENTITY\"\n" +
                        "amount = 5\n" +
                        "entity_ids = [\"minecraft:zombie\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_hit_player.toml"), buildActionRequirementSkill(
                "skills:test_req_hit_player",
                "Тест - HIT_PLAYER",
                "Пример требования на удар по игроку.",
                "minecraft:golden_sword",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"hit_players\"\n" +
                        "display_text = \"Ударить игроков\"\n" +
                        "type = \"HIT_PLAYER\"\n" +
                        "amount = 3\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_kill_player.toml"), buildActionRequirementSkill(
                "skills:test_req_kill_player",
                "Тест - KILL_PLAYER",
                "Пример требования на убийство игрока.",
                "minecraft:diamond_sword",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"kill_players\"\n" +
                        "display_text = \"Убить игроков\"\n" +
                        "type = \"KILL_PLAYER\"\n" +
                        "amount = 1\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_deal_damage_entity.toml"), buildActionRequirementSkill(
                "skills:test_req_deal_damage_entity",
                "Тест - DEAL_DAMAGE_ENTITY",
                "Пример требования на нанесение урона сущности.",
                "minecraft:spider_eye",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"damage_spiders\"\n" +
                        "display_text = \"Нанести урон паукам\"\n" +
                        "type = \"DEAL_DAMAGE_ENTITY\"\n" +
                        "amount = 20\n" +
                        "entity_ids = [\"minecraft:spider\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_req_deal_damage_player.toml"), buildActionRequirementSkill(
                "skills:test_req_deal_damage_player",
                "Тест - DEAL_DAMAGE_PLAYER",
                "Пример требования на нанесение урона игрокам.",
                "minecraft:player_head",
                arrayOf("skills:test_intro"),
                "[[requirements]]\n" +
                        "id = \"damage_players\"\n" +
                        "display_text = \"Нанести урон игрокам\"\n" +
                        "type = \"DEAL_DAMAGE_PLAYER\"\n" +
                        "amount = 20\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_recipe_unlock.toml"), buildPointsPermissionSkill(
                "skills:test_perm_recipe_unlock",
                "Тест - RECIPE_UNLOCK",
                "Пример permission для открытия рецепта.",
                "minecraft:iron_pickaxe",
                "RECIPE_UNLOCK",
                "item_ids = [\"minecraft:iron_pickaxe\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_use_item.toml"), buildPointsPermissionSkill(
                "skills:test_perm_use_item",
                "Тест - USE_ITEM",
                "Пример permission на использование предмета.",
                "minecraft:flint_and_steel",
                "USE_ITEM",
                "item_ids = [\"minecraft:flint_and_steel\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_use_bow.toml"), buildPointsPermissionSkill(
                "skills:test_perm_use_bow",
                "Тест - USE_BOW",
                "Пример permission на использование лука.",
                "minecraft:bow",
                "USE_BOW",
                "item_ids = [\"minecraft:bow\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_use_crossbow.toml"), buildPointsPermissionSkill(
                "skills:test_perm_use_crossbow",
                "Тест - USE_CROSSBOW",
                "Пример permission на использование арбалета.",
                "minecraft:crossbow",
                "USE_CROSSBOW",
                "item_ids = [\"minecraft:crossbow\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_use_shield.toml"), buildPointsPermissionSkill(
                "skills:test_perm_use_shield",
                "Тест - USE_SHIELD",
                "Пример permission на использование щита.",
                "minecraft:shield",
                "USE_SHIELD",
                "item_ids = [\"minecraft:shield\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_equip_item.toml"), buildPointsPermissionSkill(
                "skills:test_perm_equip_item",
                "Тест - EQUIP_ITEM",
                "Пример permission на экипировку предмета.",
                "minecraft:iron_chestplate",
                "EQUIP_ITEM",
                "item_ids = [\"minecraft:iron_chestplate\", \"minecraft:iron_helmet\", \"minecraft:iron_leggings\", \"minecraft:iron_boots\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_damage_with_item.toml"), buildPointsPermissionSkill(
                "skills:test_perm_damage_with_item",
                "Тест - DAMAGE_WITH_ITEM",
                "Пример permission на нанесение урона оружием.",
                "minecraft:iron_sword",
                "DAMAGE_WITH_ITEM",
                "item_ids = [\"minecraft:iron_sword\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_mine_with_item.toml"), buildPointsPermissionSkill(
                "skills:test_perm_mine_with_item",
                "Тест - MINE_WITH_ITEM",
                "Пример permission на добычу инструментом.",
                "minecraft:iron_pickaxe",
                "MINE_WITH_ITEM",
                "item_ids = [\"minecraft:iron_pickaxe\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_break_block.toml"), buildPointsPermissionSkill(
                "skills:test_perm_break_block",
                "Тест - BREAK_BLOCK permission",
                "Пример permission на ломание блока.",
                "minecraft:anvil",
                "BREAK_BLOCK",
                "block_ids = [\"minecraft:anvil\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_place_block.toml"), buildPointsPermissionSkill(
                "skills:test_perm_place_block",
                "Тест - PLACE_BLOCK",
                "Пример permission на установку блока.",
                "minecraft:anvil",
                "PLACE_BLOCK",
                "block_ids = [\"minecraft:anvil\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_interact_block.toml"), buildPointsPermissionSkill(
                "skills:test_perm_interact_block",
                "Тест - INTERACT_BLOCK",
                "Пример permission на взаимодействие с блоком.",
                "minecraft:smithing_table",
                "INTERACT_BLOCK",
                "block_ids = [\"minecraft:anvil\", \"minecraft:smithing_table\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_breed_entity.toml"), buildPointsPermissionSkill(
                "skills:test_perm_breed_entity",
                "Тест - BREED_ENTITY permission",
                "Пример permission на разведение животных.",
                "minecraft:wheat",
                "BREED_ENTITY",
                "entity_ids = [\"minecraft:cow\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_tame_entity.toml"), buildPointsPermissionSkill(
                "skills:test_perm_tame_entity",
                "Тест - TAME_ENTITY permission",
                "Пример permission на приручение сущности.",
                "minecraft:bone",
                "TAME_ENTITY",
                "entity_ids = [\"minecraft:wolf\", \"minecraft:horse\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_ride_entity.toml"), buildPointsPermissionSkill(
                "skills:test_perm_ride_entity",
                "Тест - RIDE_ENTITY",
                "Пример permission на езду верхом.",
                "minecraft:saddle",
                "RIDE_ENTITY",
                "entity_ids = [\"minecraft:horse\"]\n"
        ));

        writeIfAbsent(skillsDir.resolve("test_perm_use_lead.toml"), buildPointsPermissionSkill(
                "skills:test_perm_use_lead",
                "Тест - USE_LEAD",
                "Пример permission на использование поводка.",
                "minecraft:lead",
                "USE_LEAD",
                "entity_ids = [\"minecraft:cow\"]\n" +
                        "item_ids = [\"minecraft:lead\"]\n"
        ));

        writeIfAbsent(professionsDir.resolve("test_all_features.toml"), buildTestAllFeaturesProfession());
    }

    private static String buildCopperToolsSkill() {
        return "id = \"skills:copper_tools\"\n" +
                "display_name = \"Медные инструменты\"\n" +
                "description = \"Базовый кузнечный навык. Открывает путь дальше по ветке инструментов и даёт очки профессии.\"\n" +
                "name_key = \"skill.professions.copper_tools\"\n" +
                "description_key = \"skill.professions.copper_tools.desc\"\n" +
                "icon_type = \"item\"\n" +
                "icon = \"minecraft:copper_ingot\"\n" +
                "unlock_type = \"ACTION\"\n" +
                "point_cost = 0\n" +
                "points_reward = 1\n" +
                "disabled = false\n" +
                "parents = []\n" +
                "\n" +
                "[[requirements]]\n" +
                "id = \"kill_cows\"\n" +
                "display_text = \"Убить коров\"\n" +
                "type = \"KILL_ENTITY\"\n" +
                "amount = 10\n" +
                "entity_ids = [\"minecraft:cow\"]\n" +
                "\n" +
                "[[permissions]]\n" +
                "type = \"RECIPE_UNLOCK\"\n" +
                "item_ids = [\"minecraft:stone_pickaxe\"]\n";
    }

    private static String buildIronToolsSkill() {
        return "id = \"skills:iron_tools\"\n" +
                "display_name = \"Железные инструменты\"\n" +
                "description = \"Продвинутая ступень ветки кузнеца. Даёт доступ к более качественным рецептам инструментов.\"\n" +
                "name_key = \"skill.professions.iron_tools\"\n" +
                "description_key = \"skill.professions.iron_tools.desc\"\n" +
                "icon_type = \"item\"\n" +
                "icon = \"minecraft:iron_ingot\"\n" +
                "unlock_type = \"POINTS\"\n" +
                "point_cost = 2\n" +
                "points_reward = 0\n" +
                "disabled = false\n" +
                "parents = [\"skills:copper_tools\"]\n" +
                "\n" +
                "[[permissions]]\n" +
                "type = \"RECIPE_UNLOCK\"\n" +
                "item_ids = [\"minecraft:iron_pickaxe\", \"minecraft:iron_axe\"]\n";
    }

    private static String buildBlacksmithProfession() {
        return "id = \"professions:blacksmith\"\n" +
                "display_name = \"Кузнец\"\n" +
                "description = \"Ремесленник, работающий с инструментами, оружием, бронёй и кузнечным делом.\"\n" +
                "name_key = \"profession.professions.blacksmith\"\n" +
                "description_key = \"profession.professions.blacksmith.desc\"\n" +
                "icon_type = \"item\"\n" +
                "icon = \"minecraft:anvil\"\n" +
                "visible = true\n" +
                "\n" +
                "[[skills]]\n" +
                "skill_id = \"skills:copper_tools\"\n" +
                "x = 20\n" +
                "y = 40\n" +
                "visible = true\n" +
                "\n" +
                "[[skills]]\n" +
                "skill_id = \"skills:iron_tools\"\n" +
                "x = 120\n" +
                "y = 40\n" +
                "visible = true\n";
    }

    private static String buildTestIntroSkill() {
        return "id = \"skills:test_intro\"\n" +
                "display_name = \"Тест - старт\"\n" +
                "description = \"Стартовый навык тестовой профессии. Показывает ACTION-навык и даёт много очков для проверки веток за очки.\"\n" +
                "name_key = \"skill.test_intro\"\n" +
                "description_key = \"skill.test_intro.desc\"\n" +
                "icon_type = \"item\"\n" +
                "icon = \"minecraft:book\"\n" +
                "unlock_type = \"ACTION\"\n" +
                "point_cost = 0\n" +
                "points_reward = 25\n" +
                "disabled = false\n" +
                "parents = []\n" +
                "\n" +
                "[[requirements]]\n" +
                "id = \"intro_swing\"\n" +
                "display_text = \"Сделать 1 взмах рукой\"\n" +
                "type = \"SWING\"\n" +
                "amount = 1\n";
    }

    private static String buildTestPointsDemoSkill() {
        return "id = \"skills:test_points_demo\"\n" +
                "display_name = \"Тест - ветка очков\"\n" +
                "description = \"Промежуточный POINTS-навык. От него идут все примеры permissions.\"\n" +
                "name_key = \"skill.test_points_demo\"\n" +
                "description_key = \"skill.test_points_demo.desc\"\n" +
                "icon_type = \"item\"\n" +
                "icon = \"minecraft:emerald\"\n" +
                "unlock_type = \"POINTS\"\n" +
                "point_cost = 1\n" +
                "points_reward = 0\n" +
                "disabled = false\n" +
                "parents = [\"skills:test_intro\"]\n";
    }

    private static String buildTestAdminDemoSkill() {
        return "id = \"skills:test_admin_demo\"\n" +
                "display_name = \"Тест - ADMIN навык\"\n" +
                "description = \"Пример ADMIN-навыка. Открывается только админ-командой.\"\n" +
                "name_key = \"skill.test_admin_demo\"\n" +
                "description_key = \"skill.test_admin_demo.desc\"\n" +
                "icon_type = \"item\"\n" +
                "icon = \"minecraft:command_block\"\n" +
                "unlock_type = \"ADMIN\"\n" +
                "point_cost = 0\n" +
                "points_reward = 0\n" +
                "disabled = false\n" +
                "parents = [\"skills:test_intro\"]\n";
    }

    private static String buildActionRequirementSkill(String id,
                                                      String displayName,
                                                      String description,
                                                      String icon,
                                                      String[] parents,
                                                      String requirementBlock) {
        return "id = \"" + id + "\"\n" +
                "display_name = \"" + displayName + "\"\n" +
                "description = \"" + description + "\"\n" +
                "name_key = \"" + id.replace(':', '.') + "\"\n" +
                "description_key = \"" + id.replace(':', '.') + ".desc\"\n" +
                "icon_type = \"item\"\n" +
                "icon = \"" + icon + "\"\n" +
                "unlock_type = \"ACTION\"\n" +
                "point_cost = 0\n" +
                "points_reward = 0\n" +
                "disabled = false\n" +
                "parents = " + toTomlArray(parents) + "\n" +
                "\n" +
                requirementBlock;
    }

    private static String buildPointsPermissionSkill(String id,
                                                     String displayName,
                                                     String description,
                                                     String icon,
                                                     String permissionType,
                                                     String permissionBody) {
        return "id = \"" + id + "\"\n" +
                "display_name = \"" + displayName + "\"\n" +
                "description = \"" + description + "\"\n" +
                "name_key = \"" + id.replace(':', '.') + "\"\n" +
                "description_key = \"" + id.replace(':', '.') + ".desc\"\n" +
                "icon_type = \"item\"\n" +
                "icon = \"" + icon + "\"\n" +
                "unlock_type = \"POINTS\"\n" +
                "point_cost = 1\n" +
                "points_reward = 0\n" +
                "disabled = false\n" +
                "parents = [\"skills:test_points_demo\"]\n" +
                "\n" +
                "[[permissions]]\n" +
                "type = \"" + permissionType + "\"\n" +
                permissionBody;
    }

    private static String buildTestAllFeaturesProfession() {
        return "id = \"professions:test_all_features\"\n" +
                "display_name = \"Тест - все возможности\"\n" +
                "description = \"Демонстрационная профессия со всеми типами навыков, требований и разрешений. Появляется по умолчанию.\"\n" +
                "name_key = \"profession.test_all_features\"\n" +
                "description_key = \"profession.test_all_features.desc\"\n" +
                "icon_type = \"item\"\n" +
                "icon = \"minecraft:debug_stick\"\n" +
                "visible = true\n" +
                "\n" +
                "[[skills]]\nskill_id = \"skills:test_intro\"\nx = 20\ny = 20\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_points_demo\"\nx = 160\ny = 20\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_admin_demo\"\nx = 300\ny = 20\nvisible = true\n" +

                "[[skills]]\nskill_id = \"skills:test_req_kill_entity\"\nx = 20\ny = 120\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_craft_item\"\nx = 160\ny = 120\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_mine_block\"\nx = 300\ny = 120\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_obtain_item\"\nx = 440\ny = 120\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_unlock_skill\"\nx = 580\ny = 120\nvisible = true\n" +

                "[[skills]]\nskill_id = \"skills:test_req_tame_entity\"\nx = 20\ny = 240\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_break_block\"\nx = 160\ny = 240\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_breed_entity\"\nx = 300\ny = 240\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_till_block\"\nx = 440\ny = 240\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_swing\"\nx = 580\ny = 240\nvisible = true\n" +

                "[[skills]]\nskill_id = \"skills:test_req_hit_entity\"\nx = 20\ny = 360\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_hit_player\"\nx = 160\ny = 360\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_kill_player\"\nx = 300\ny = 360\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_deal_damage_entity\"\nx = 440\ny = 360\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_req_deal_damage_player\"\nx = 580\ny = 360\nvisible = true\n" +

                "[[skills]]\nskill_id = \"skills:test_perm_recipe_unlock\"\nx = 20\ny = 520\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_use_item\"\nx = 160\ny = 520\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_use_bow\"\nx = 300\ny = 520\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_use_crossbow\"\nx = 440\ny = 520\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_use_shield\"\nx = 580\ny = 520\nvisible = true\n" +

                "[[skills]]\nskill_id = \"skills:test_perm_equip_item\"\nx = 20\ny = 640\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_damage_with_item\"\nx = 160\ny = 640\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_mine_with_item\"\nx = 300\ny = 640\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_break_block\"\nx = 440\ny = 640\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_place_block\"\nx = 580\ny = 640\nvisible = true\n" +

                "[[skills]]\nskill_id = \"skills:test_perm_interact_block\"\nx = 20\ny = 760\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_breed_entity\"\nx = 160\ny = 760\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_tame_entity\"\nx = 300\ny = 760\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_ride_entity\"\nx = 440\ny = 760\nvisible = true\n" +
                "[[skills]]\nskill_id = \"skills:test_perm_use_lead\"\nx = 580\ny = 760\nvisible = true\n";
    }

    private static String toTomlArray(String[] values) {
        if (values == null || values.length == 0) {
            return "[]";
        }

        StringBuilder builder = new StringBuilder();
        builder.append("[");

        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append("\"").append(values[i]).append("\"");
        }

        builder.append("]");
        return builder.toString();
    }

    private static String[] arrayOf(String... values) {
        return values;
    }

    private static void writeIfAbsent(Path path, String content) {
        if (Files.exists(path)) {
            return;
        }

        try {
            Files.write(path, content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new RuntimeException("Failed to write example definition file: " + path, e);
        }
    }
}