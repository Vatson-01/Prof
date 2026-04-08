package com.example.professions.player.service;

import com.example.professions.config.ModDefinitionManager;
import com.example.professions.permission.RecipeVisibilityService;
import com.example.professions.player.capability.IPlayerProfessionData;
import com.example.professions.player.capability.ModCapabilities;
import com.example.professions.player.state.ProfessionState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class PlayerProfessionService {
    private PlayerProfessionService() {
    }

    public static IPlayerProfessionData getRequired(Player player) {
        return player.getCapability(ModCapabilities.PLAYER_PROFESSION_DATA)
                .orElseThrow(() -> new IllegalStateException("Missing player profession capability"));
    }

    public static String getCurrentProfessionId(ServerPlayer player) {
        return getRequired(player).getCurrentProfessionId();
    }

    public static void setCurrentProfession(ServerPlayer player, String professionId) {
        IPlayerProfessionData data = getRequired(player);
        data.setCurrentProfessionId(professionId);
        data.getOrCreateProfessionState(professionId);
    }

    public static void clearCurrentProfession(ServerPlayer player) {
        IPlayerProfessionData data = getRequired(player);
        data.setCurrentProfessionId(null);
    }

    public static int getProfessionPoints(ServerPlayer player, String professionId) {
        IPlayerProfessionData data = getRequired(player);
        return data.getOrCreateProfessionState(professionId).getSkillPoints();
    }

    public static boolean isGlobalSkillUnlocked(ServerPlayer player, String skillId) {
        IPlayerProfessionData data = getRequired(player);
        return data.isSkillUnlocked(skillId);
    }

    public static int getRequirementProgress(ServerPlayer player, String professionId, String progressKey) {
        IPlayerProfessionData data = getRequired(player);
        return data.getOrCreateProfessionState(professionId).getRequirementProgress(progressKey);
    }

    public static int addRequirementProgress(ServerPlayer player, String professionId, String progressKey, int delta) {
        IPlayerProfessionData data = getRequired(player);
        return data.getOrCreateProfessionState(professionId).addRequirementProgress(progressKey, delta);
    }

    public static void setRequirementProgress(ServerPlayer player, String professionId, String progressKey, int value) {
        IPlayerProfessionData data = getRequired(player);
        data.getOrCreateProfessionState(professionId).setRequirementProgress(progressKey, value);
    }

    public static void addProfessionPoints(ServerPlayer player, String professionId, int amount) {
        if (amount == 0) {
            return;
        }

        IPlayerProfessionData data = getRequired(player);
        data.getOrCreateProfessionState(professionId).addSkillPoints(amount);
    }

    public static boolean spendProfessionPoints(ServerPlayer player, String professionId, int amount) {
        if (amount < 0) {
            return false;
        }

        IPlayerProfessionData data = getRequired(player);
        return data.getOrCreateProfessionState(professionId).spendSkillPoints(amount);
    }

    public static void unlockProfessionSkill(ServerPlayer player, String professionId, String skillId) {
        IPlayerProfessionData data = getRequired(player);
        ProfessionState state = data.getOrCreateProfessionState(professionId);

        state.unlockSkill(skillId);
        data.unlockGlobalSkill(skillId);
        data.clearUnlockableSkillNotified(skillId);
        state.clearRequirementProgressForSkill(skillId);

        RecipeVisibilityService.syncAll(player, ModDefinitionManager.getRegistry());
    }

    public static void removeProfessionSkill(ServerPlayer player, String professionId, String skillId) {
        IPlayerProfessionData data = getRequired(player);
        ProfessionState state = data.getProfessionStates().get(professionId);
        if (state == null) {
            return;
        }

        state.removeUnlockedSkill(skillId);
        data.clearUnlockableSkillNotified(skillId);

        if (!data.isAdminSkillGranted(skillId) && !isSkillUnlockedInAnyProfession(data, skillId)) {
            data.removeGlobalSkill(skillId);
        }

        RecipeVisibilityService.syncAll(player, ModDefinitionManager.getRegistry());
    }

    public static void grantAdminSkill(ServerPlayer player, String skillId) {
        IPlayerProfessionData data = getRequired(player);
        data.grantAdminSkill(skillId);

        RecipeVisibilityService.syncAll(player, ModDefinitionManager.getRegistry());
    }

    public static void revokeAdminSkill(ServerPlayer player, String skillId) {
        IPlayerProfessionData data = getRequired(player);
        data.revokeAdminSkill(skillId);

        if (!isSkillUnlockedInAnyProfession(data, skillId)) {
            data.removeGlobalSkill(skillId);
        }

        RecipeVisibilityService.syncAll(player, ModDefinitionManager.getRegistry());
    }

    public static void resetProfessionState(ServerPlayer player, String professionId) {
        IPlayerProfessionData data = getRequired(player);
        ProfessionState state = data.getProfessionStates().get(professionId);
        if (state == null) {
            if (professionId.equals(data.getCurrentProfessionId())) {
                data.setCurrentProfessionId(null);
            }
            return;
        }

        Set<String> skillsToRemove = new HashSet<String>(state.getUnlockedSkills());

        data.removeProfessionState(professionId);

        for (String skillId : skillsToRemove) {
            data.clearUnlockableSkillNotified(skillId);

            if (!data.isAdminSkillGranted(skillId) && !isSkillUnlockedInAnyOtherProfession(data, professionId, skillId)) {
                data.removeGlobalSkill(skillId);
            }
        }

        if (professionId.equals(data.getCurrentProfessionId())) {
            data.setCurrentProfessionId(null);
        }

        RecipeVisibilityService.syncAll(player, ModDefinitionManager.getRegistry());
    }

    public static boolean isSkillUnlockedInAnyProfession(IPlayerProfessionData data, String skillId) {
        for (ProfessionState state : data.getProfessionStates().values()) {
            if (state.hasUnlockedSkill(skillId)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSkillUnlockedInAnyOtherProfession(IPlayerProfessionData data, String excludedProfessionId, String skillId) {
        for (Map.Entry<String, ProfessionState> entry : data.getProfessionStates().entrySet()) {
            if (entry.getKey().equals(excludedProfessionId)) {
                continue;
            }

            if (entry.getValue().hasUnlockedSkill(skillId)) {
                return true;
            }
        }
        return false;
    }

    public static String buildDebugDump(ServerPlayer player) {
        IPlayerProfessionData data = getRequired(player);

        StringBuilder builder = new StringBuilder();
        builder.append("currentProfession=").append(data.getCurrentProfessionId()).append('\n');
        builder.append("globalSkills=").append(data.getUnlockedGlobalSkills()).append('\n');
        builder.append("adminSkills=").append(data.getAdminGrantedSkills()).append('\n');
        builder.append("notifiedUnlockable=").append(data.getNotifiedUnlockableSkills()).append('\n');

        for (Map.Entry<String, ProfessionState> entry : data.getProfessionStates().entrySet()) {
            ProfessionState state = entry.getValue();
            builder.append("profession[").append(entry.getKey()).append("]")
                    .append(" points=").append(state.getSkillPoints())
                    .append(" unlocked=").append(state.getUnlockedSkills())
                    .append(" progress=").append(state.getAllRequirementProgress())
                    .append('\n');
        }

        return builder.toString();
    }
}