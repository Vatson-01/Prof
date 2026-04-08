package com.example.professions.command;

import com.example.professions.config.DefinitionLoadIssue;
import com.example.professions.config.DefinitionLoadReport;
import com.example.professions.config.ModDefinitionManager;
import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.domain.skill.SkillDefinition;
import com.example.professions.domain.skill.SkillUnlockType;
import com.example.professions.permission.RecipeVisibilityService;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.progress.RequirementProgressService;
import com.example.professions.progress.UnlockAvailabilityService;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public final class ProfessionCommands {
    private ProfessionCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("profession")
                        .requires(source -> source.hasPermission(2))

                        .then(Commands.literal("debug")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> debug(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target")
                                        ))))

                        .then(Commands.literal("defs")
                                .executes(ctx -> showDefinitions(ctx.getSource())))

                        .then(Commands.literal("reloaddefs")
                                .executes(ctx -> reloadDefinitions(ctx.getSource())))

                        .then(Commands.literal("available")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("profession_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.PROFESSION_IDS)
                                                .executes(ctx -> showAvailable(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        ResourceLocationArgument.getId(ctx, "profession_id").toString()
                                                )))))

                        .then(Commands.literal("set")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("profession_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.PROFESSION_IDS)
                                                .executes(ctx -> setProfession(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        ResourceLocationArgument.getId(ctx, "profession_id").toString()
                                                )))))

                        .then(Commands.literal("clearcurrent")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> clearCurrent(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target")
                                        ))))

                        .then(Commands.literal("givepoints")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("profession_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.PROFESSION_IDS)
                                                .then(Commands.argument("amount", IntegerArgumentType.integer())
                                                        .executes(ctx -> givePoints(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "target"),
                                                                ResourceLocationArgument.getId(ctx, "profession_id").toString(),
                                                                IntegerArgumentType.getInteger(ctx, "amount")
                                                        ))))))

                        .then(Commands.literal("setprogress")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("profession_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.PROFESSION_IDS)
                                                .then(Commands.argument("skill_id", ResourceLocationArgument.id())
                                                        .suggests(ModSuggestionProviders.skillsForProfession("profession_id"))
                                                        .then(Commands.argument("requirement_id", StringArgumentType.word())
                                                                .suggests(ModSuggestionProviders.requirementsForSkill("skill_id"))
                                                                .then(Commands.argument("value", IntegerArgumentType.integer(0))
                                                                        .executes(ctx -> setProgress(
                                                                                ctx.getSource(),
                                                                                EntityArgument.getPlayer(ctx, "target"),
                                                                                ResourceLocationArgument.getId(ctx, "profession_id").toString(),
                                                                                ResourceLocationArgument.getId(ctx, "skill_id").toString(),
                                                                                StringArgumentType.getString(ctx, "requirement_id"),
                                                                                IntegerArgumentType.getInteger(ctx, "value")
                                                                        ))))))))

                        .then(Commands.literal("claimskill")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("profession_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.PROFESSION_IDS)
                                                .then(Commands.argument("skill_id", ResourceLocationArgument.id())
                                                        .suggests(ModSuggestionProviders.skillsForProfession("profession_id"))
                                                        .executes(ctx -> claimSkill(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "target"),
                                                                ResourceLocationArgument.getId(ctx, "profession_id").toString(),
                                                                ResourceLocationArgument.getId(ctx, "skill_id").toString()
                                                        ))))))

                        .then(Commands.literal("unlockskill")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("profession_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.PROFESSION_IDS)
                                                .then(Commands.argument("skill_id", ResourceLocationArgument.id())
                                                        .suggests(ModSuggestionProviders.skillsForProfession("profession_id"))
                                                        .executes(ctx -> unlockSkill(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "target"),
                                                                ResourceLocationArgument.getId(ctx, "profession_id").toString(),
                                                                ResourceLocationArgument.getId(ctx, "skill_id").toString()
                                                        ))))))

                        .then(Commands.literal("buyskill")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("profession_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.PROFESSION_IDS)
                                                .then(Commands.argument("skill_id", ResourceLocationArgument.id())
                                                        .suggests(ModSuggestionProviders.skillsForProfession("profession_id"))
                                                        .executes(ctx -> buySkill(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "target"),
                                                                ResourceLocationArgument.getId(ctx, "profession_id").toString(),
                                                                ResourceLocationArgument.getId(ctx, "skill_id").toString()
                                                        ))))))

                        .then(Commands.literal("removeskill")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("profession_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.PROFESSION_IDS)
                                                .then(Commands.argument("skill_id", ResourceLocationArgument.id())
                                                        .suggests(ModSuggestionProviders.skillsForProfession("profession_id"))
                                                        .executes(ctx -> removeSkill(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "target"),
                                                                ResourceLocationArgument.getId(ctx, "profession_id").toString(),
                                                                ResourceLocationArgument.getId(ctx, "skill_id").toString()
                                                        ))))))

                        .then(Commands.literal("grantadminskill")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("skill_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.ALL_SKILL_IDS)
                                                .executes(ctx -> grantAdminSkill(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        ResourceLocationArgument.getId(ctx, "skill_id").toString()
                                                )))))

                        .then(Commands.literal("revokeadminskill")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("skill_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.ALL_SKILL_IDS)
                                                .executes(ctx -> revokeAdminSkill(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        ResourceLocationArgument.getId(ctx, "skill_id").toString()
                                                )))))

                        .then(Commands.literal("resetstate")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("profession_id", ResourceLocationArgument.id())
                                                .suggests(ModSuggestionProviders.PROFESSION_IDS)
                                                .executes(ctx -> resetState(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        ResourceLocationArgument.getId(ctx, "profession_id").toString()
                                                )))))
        );
    }

    private static int debug(CommandSourceStack source, ServerPlayer target) {
        String dump = PlayerProfessionService.buildDebugDump(target);
        String[] lines = dump.split("\n");

        for (String line : lines) {
            source.sendSuccess(() -> Component.literal("[Professions] " + line), false);
        }

        return 1;
    }

    private static int showDefinitions(CommandSourceStack source) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        DefinitionLoadReport report = ModDefinitionManager.getLastReport();

        source.sendSuccess(() -> Component.literal(
                "Loaded professions: " + report.getLoadedProfessions() + ", loaded skills: " + report.getLoadedSkills()
        ), false);

        source.sendSuccess(() -> Component.literal(
                "Registry professions: " + registry.getProfessionCount() + ", registry skills: " + registry.getSkillCount()
        ), false);

        if (report.hasIssues()) {
            for (DefinitionLoadIssue issue : report.getIssues()) {
                source.sendFailure(Component.literal(issue.toString()));
            }
        } else {
            source.sendSuccess(() -> Component.literal("No definition issues found."), false);
        }

        return 1;
    }

    private static int reloadDefinitions(CommandSourceStack source) {
        ModDefinitionManager.reload(source.getServer());
        DefinitionLoadReport report = ModDefinitionManager.getLastReport();

        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            RecipeVisibilityService.syncAll(player, ModDefinitionManager.getRegistry());
        }

        source.sendSuccess(() -> Component.literal(
                "Reloaded definitions. Professions=" + report.getLoadedProfessions() + ", skills=" + report.getLoadedSkills()
        ), true);

        if (report.hasIssues()) {
            for (DefinitionLoadIssue issue : report.getIssues()) {
                source.sendFailure(Component.literal(issue.toString()));
            }
        }

        return 1;
    }

    private static int showAvailable(CommandSourceStack source, ServerPlayer target, String professionId) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        if (!registry.hasProfession(professionId)) {
            source.sendFailure(Component.literal("Unknown profession id: " + professionId));
            return 0;
        }

        List<String> unlockable = UnlockAvailabilityService.getUnlockableSkillsForProfession(target, professionId, registry);
        source.sendSuccess(() -> Component.literal("Unlockable skills for " + target.getGameProfile().getName() + " in " + professionId + ": " + unlockable), false);
        return 1;
    }

    private static int setProfession(CommandSourceStack source, ServerPlayer target, String professionId) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        if (!registry.hasProfession(professionId)) {
            source.sendFailure(Component.literal("Unknown profession id: " + professionId));
            return 0;
        }

        PlayerProfessionService.setCurrentProfession(target, professionId);
        UnlockAvailabilityService.syncUnlockableNotifications(target, registry);

        source.sendSuccess(() -> Component.literal("Set current profession of " + target.getGameProfile().getName() + " to " + professionId), true);
        return 1;
    }

    private static int clearCurrent(CommandSourceStack source, ServerPlayer target) {
        PlayerProfessionService.clearCurrentProfession(target);
        source.sendSuccess(() -> Component.literal("Cleared current profession of " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int givePoints(CommandSourceStack source, ServerPlayer target, String professionId, int amount) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        if (!registry.hasProfession(professionId)) {
            source.sendFailure(Component.literal("Unknown profession id: " + professionId));
            return 0;
        }

        PlayerProfessionService.addProfessionPoints(target, professionId, amount);
        UnlockAvailabilityService.syncUnlockableNotifications(target, registry);

        source.sendSuccess(() -> Component.literal("Added " + amount + " points to profession " + professionId + " for " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int setProgress(CommandSourceStack source,
                                   ServerPlayer target,
                                   String professionId,
                                   String skillId,
                                   String requirementId,
                                   int value) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        ProfessionDefinition profession = registry.getProfession(professionId);
        SkillDefinition skill = registry.getSkill(skillId);

        if (profession == null) {
            source.sendFailure(Component.literal("Unknown profession id: " + professionId));
            return 0;
        }

        if (skill == null) {
            source.sendFailure(Component.literal("Unknown skill id: " + skillId));
            return 0;
        }

        if (!profession.containsSkill(skillId)) {
            source.sendFailure(Component.literal("Skill " + skillId + " is not present in profession layout " + professionId));
            return 0;
        }

        PlayerProfessionService.setRequirementProgress(
                target,
                professionId,
                RequirementProgressService.makeProgressKey(skillId, requirementId),
                value
        );
        UnlockAvailabilityService.syncUnlockableNotifications(target, registry);

        source.sendSuccess(() -> Component.literal(
                "Set progress " + skillId + "#" + requirementId + "=" + value + " for " + target.getGameProfile().getName()
        ), true);
        return 1;
    }

    private static int claimSkill(CommandSourceStack source, ServerPlayer target, String professionId, String skillId) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        String error = RequirementProgressService.getActionSkillClaimError(target, professionId, skillId, registry);
        if (error != null) {
            source.sendFailure(Component.literal(error));
            return 0;
        }

        if (!RequirementProgressService.claimActionSkill(target, professionId, skillId, registry)) {
            source.sendFailure(Component.literal("Failed to claim action skill " + skillId));
            return 0;
        }

        source.sendSuccess(() -> Component.literal("Claimed action skill " + skillId + " in profession " + professionId + " for " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int unlockSkill(CommandSourceStack source, ServerPlayer target, String professionId, String skillId) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        ProfessionDefinition profession = registry.getProfession(professionId);

        if (profession == null) {
            source.sendFailure(Component.literal("Unknown profession id: " + professionId));
            return 0;
        }

        if (!registry.hasSkill(skillId)) {
            source.sendFailure(Component.literal("Unknown skill id: " + skillId));
            return 0;
        }

        if (!profession.containsSkill(skillId)) {
            source.sendFailure(Component.literal("Skill " + skillId + " is not present in profession layout " + professionId));
            return 0;
        }

        PlayerProfessionService.unlockProfessionSkill(target, professionId, skillId);
        UnlockAvailabilityService.syncUnlockableNotifications(target, registry);

        source.sendSuccess(() -> Component.literal("Unlocked skill " + skillId + " in profession " + professionId + " for " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int buySkill(CommandSourceStack source, ServerPlayer target, String professionId, String skillId) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        ProfessionDefinition profession = registry.getProfession(professionId);
        SkillDefinition skill = registry.getSkill(skillId);

        if (profession == null) {
            source.sendFailure(Component.literal("Unknown profession id: " + professionId));
            return 0;
        }

        if (skill == null) {
            source.sendFailure(Component.literal("Unknown skill id: " + skillId));
            return 0;
        }

        if (!profession.containsSkill(skillId)) {
            source.sendFailure(Component.literal("Skill " + skillId + " is not present in profession layout " + professionId));
            return 0;
        }

        if (skill.getUnlockType() != SkillUnlockType.POINTS) {
            source.sendFailure(Component.literal("Skill " + skillId + " is not a POINTS skill"));
            return 0;
        }

        if (skill.isDisabled()) {
            source.sendFailure(Component.literal("Skill " + skillId + " is disabled"));
            return 0;
        }

        if (!UnlockAvailabilityService.isSkillUnlockable(target, professionId, skillId, registry)) {
            source.sendFailure(Component.literal("Skill " + skillId + " is not unlockable right now"));
            return 0;
        }

        if (!PlayerProfessionService.spendProfessionPoints(target, professionId, skill.getPointCost())) {
            source.sendFailure(Component.literal("Failed to spend profession points"));
            return 0;
        }

        PlayerProfessionService.unlockProfessionSkill(target, professionId, skillId);
        UnlockAvailabilityService.syncUnlockableNotifications(target, registry);

        source.sendSuccess(() -> Component.literal("Bought skill " + skillId + " in profession " + professionId + " for " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int removeSkill(CommandSourceStack source, ServerPlayer target, String professionId, String skillId) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        ProfessionDefinition profession = registry.getProfession(professionId);

        if (profession == null) {
            source.sendFailure(Component.literal("Unknown profession id: " + professionId));
            return 0;
        }

        if (!registry.hasSkill(skillId)) {
            source.sendFailure(Component.literal("Unknown skill id: " + skillId));
            return 0;
        }

        if (!profession.containsSkill(skillId)) {
            source.sendFailure(Component.literal("Skill " + skillId + " is not present in profession layout " + professionId));
            return 0;
        }

        PlayerProfessionService.removeProfessionSkill(target, professionId, skillId);
        UnlockAvailabilityService.syncUnlockableNotifications(target, registry);

        source.sendSuccess(() -> Component.literal("Removed skill " + skillId + " from profession " + professionId + " for " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int grantAdminSkill(CommandSourceStack source, ServerPlayer target, String skillId) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        if (!registry.hasSkill(skillId)) {
            source.sendFailure(Component.literal("Unknown skill id: " + skillId));
            return 0;
        }

        PlayerProfessionService.grantAdminSkill(target, skillId);
        source.sendSuccess(() -> Component.literal("Granted admin skill " + skillId + " to " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int revokeAdminSkill(CommandSourceStack source, ServerPlayer target, String skillId) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        if (!registry.hasSkill(skillId)) {
            source.sendFailure(Component.literal("Unknown skill id: " + skillId));
            return 0;
        }

        PlayerProfessionService.revokeAdminSkill(target, skillId);
        source.sendSuccess(() -> Component.literal("Revoked admin skill " + skillId + " from " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int resetState(CommandSourceStack source, ServerPlayer target, String professionId) {
        RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
        if (!registry.hasProfession(professionId)) {
            source.sendFailure(Component.literal("Unknown profession id: " + professionId));
            return 0;
        }

        PlayerProfessionService.resetProfessionState(target, professionId);
        UnlockAvailabilityService.syncUnlockableNotifications(target, registry);

        source.sendSuccess(() -> Component.literal("Reset profession state " + professionId + " for " + target.getGameProfile().getName()), true);
        return 1;
    }
}