package com.example.professions.player.capability;

import com.example.professions.player.state.ProfessionState;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;

import java.util.Map;
import java.util.Set;

public interface IPlayerProfessionData extends INBTSerializable<CompoundTag> {
    String getCurrentProfessionId();

    void setCurrentProfessionId(String professionId);

    boolean hasCurrentProfession();

    Set<String> getUnlockedGlobalSkills();

    boolean isSkillUnlocked(String skillId);

    void unlockGlobalSkill(String skillId);

    void removeGlobalSkill(String skillId);

    Set<String> getAdminGrantedSkills();

    boolean isAdminSkillGranted(String skillId);

    void grantAdminSkill(String skillId);

    void revokeAdminSkill(String skillId);

    Set<String> getNotifiedUnlockableSkills();

    boolean isUnlockableSkillNotified(String skillId);

    void markUnlockableSkillNotified(String skillId);

    void clearUnlockableSkillNotified(String skillId);

    Map<String, ProfessionState> getProfessionStates();

    ProfessionState getOrCreateProfessionState(String professionId);

    void removeProfessionState(String professionId);

    void clearAll();

    void copyFrom(IPlayerProfessionData other);
}