package com.example.professions.player.capability;

import com.example.professions.player.state.ProfessionState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class PlayerProfessionDataImpl implements IPlayerProfessionData {
    private String currentProfessionId;
    private final Set<String> unlockedGlobalSkills = new HashSet<String>();
    private final Set<String> adminGrantedSkills = new HashSet<String>();
    private final Set<String> notifiedUnlockableSkills = new HashSet<String>();
    private final Map<String, ProfessionState> professionStates = new HashMap<String, ProfessionState>();

    @Override
    public String getCurrentProfessionId() {
        return this.currentProfessionId;
    }

    @Override
    public void setCurrentProfessionId(String professionId) {
        if (professionId == null || professionId.isEmpty()) {
            this.currentProfessionId = null;
        } else {
            this.currentProfessionId = professionId;
        }
    }

    @Override
    public boolean hasCurrentProfession() {
        return this.currentProfessionId != null && !this.currentProfessionId.isEmpty();
    }

    @Override
    public Set<String> getUnlockedGlobalSkills() {
        return Collections.unmodifiableSet(this.unlockedGlobalSkills);
    }

    @Override
    public boolean isSkillUnlocked(String skillId) {
        return this.unlockedGlobalSkills.contains(skillId);
    }

    @Override
    public void unlockGlobalSkill(String skillId) {
        if (skillId != null && !skillId.isEmpty()) {
            this.unlockedGlobalSkills.add(skillId);
        }
    }

    @Override
    public void removeGlobalSkill(String skillId) {
        this.unlockedGlobalSkills.remove(skillId);
    }

    @Override
    public Set<String> getAdminGrantedSkills() {
        return Collections.unmodifiableSet(this.adminGrantedSkills);
    }

    @Override
    public boolean isAdminSkillGranted(String skillId) {
        return this.adminGrantedSkills.contains(skillId);
    }

    @Override
    public void grantAdminSkill(String skillId) {
        if (skillId != null && !skillId.isEmpty()) {
            this.adminGrantedSkills.add(skillId);
            this.unlockedGlobalSkills.add(skillId);
        }
    }

    @Override
    public void revokeAdminSkill(String skillId) {
        this.adminGrantedSkills.remove(skillId);
    }

    @Override
    public Set<String> getNotifiedUnlockableSkills() {
        return Collections.unmodifiableSet(this.notifiedUnlockableSkills);
    }

    @Override
    public boolean isUnlockableSkillNotified(String skillId) {
        return this.notifiedUnlockableSkills.contains(skillId);
    }

    @Override
    public void markUnlockableSkillNotified(String skillId) {
        if (skillId != null && !skillId.isEmpty()) {
            this.notifiedUnlockableSkills.add(skillId);
        }
    }

    @Override
    public void clearUnlockableSkillNotified(String skillId) {
        this.notifiedUnlockableSkills.remove(skillId);
    }

    @Override
    public Map<String, ProfessionState> getProfessionStates() {
        return Collections.unmodifiableMap(this.professionStates);
    }

    @Override
    public ProfessionState getOrCreateProfessionState(String professionId) {
        ProfessionState state = this.professionStates.get(professionId);
        if (state == null) {
            state = new ProfessionState();
            this.professionStates.put(professionId, state);
        }
        return state;
    }

    @Override
    public void removeProfessionState(String professionId) {
        this.professionStates.remove(professionId);
    }

    @Override
    public void clearAll() {
        this.currentProfessionId = null;
        this.unlockedGlobalSkills.clear();
        this.adminGrantedSkills.clear();
        this.notifiedUnlockableSkills.clear();
        this.professionStates.clear();
    }

    @Override
    public void copyFrom(IPlayerProfessionData other) {
        clearAll();

        this.currentProfessionId = other.getCurrentProfessionId();
        this.unlockedGlobalSkills.addAll(other.getUnlockedGlobalSkills());
        this.adminGrantedSkills.addAll(other.getAdminGrantedSkills());
        this.notifiedUnlockableSkills.addAll(other.getNotifiedUnlockableSkills());

        for (Map.Entry<String, ProfessionState> entry : other.getProfessionStates().entrySet()) {
            this.professionStates.put(entry.getKey(), entry.getValue().copy());
        }
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();

        if (this.currentProfessionId != null && !this.currentProfessionId.isEmpty()) {
            tag.putString("current_profession_id", this.currentProfessionId);
        }

        tag.put("unlocked_global_skills", writeStringSet(this.unlockedGlobalSkills));
        tag.put("admin_granted_skills", writeStringSet(this.adminGrantedSkills));
        tag.put("notified_unlockable_skills", writeStringSet(this.notifiedUnlockableSkills));

        ListTag professionStatesTag = new ListTag();
        for (Map.Entry<String, ProfessionState> entry : this.professionStates.entrySet()) {
            CompoundTag stateEntry = new CompoundTag();
            stateEntry.putString("profession_id", entry.getKey());
            stateEntry.put("state", entry.getValue().save());
            professionStatesTag.add(stateEntry);
        }
        tag.put("profession_states", professionStatesTag);

        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        clearAll();

        if (tag.contains("current_profession_id", Tag.TAG_STRING)) {
            this.currentProfessionId = tag.getString("current_profession_id");
            if (this.currentProfessionId.isEmpty()) {
                this.currentProfessionId = null;
            }
        }

        readStringSet(tag.getList("unlocked_global_skills", Tag.TAG_STRING), this.unlockedGlobalSkills);
        readStringSet(tag.getList("admin_granted_skills", Tag.TAG_STRING), this.adminGrantedSkills);
        readStringSet(tag.getList("notified_unlockable_skills", Tag.TAG_STRING), this.notifiedUnlockableSkills);

        ListTag professionStatesTag = tag.getList("profession_states", Tag.TAG_COMPOUND);
        for (int i = 0; i < professionStatesTag.size(); i++) {
            CompoundTag stateEntry = professionStatesTag.getCompound(i);
            String professionId = stateEntry.getString("profession_id");
            CompoundTag stateTag = stateEntry.getCompound("state");

            if (!professionId.isEmpty()) {
                this.professionStates.put(professionId, ProfessionState.load(stateTag));
            }
        }
    }

    private static ListTag writeStringSet(Set<String> values) {
        ListTag list = new ListTag();
        for (String value : values) {
            list.add(StringTag.valueOf(value));
        }
        return list;
    }

    private static void readStringSet(ListTag list, Set<String> output) {
        for (int i = 0; i < list.size(); i++) {
            output.add(list.getString(i));
        }
    }
}