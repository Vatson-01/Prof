package com.example.professions.player.state;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class ProfessionState {
    private int skillPoints;
    private final Set<String> unlockedSkills = new HashSet<String>();
    private final Map<String, Integer> requirementProgress = new HashMap<String, Integer>();

    public int getSkillPoints() {
        return this.skillPoints;
    }

    public void setSkillPoints(int skillPoints) {
        this.skillPoints = Math.max(0, skillPoints);
    }

    public void addSkillPoints(int delta) {
        setSkillPoints(this.skillPoints + delta);
    }

    public boolean spendSkillPoints(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0");
        }

        if (this.skillPoints < amount) {
            return false;
        }

        this.skillPoints -= amount;
        return true;
    }

    public Set<String> getUnlockedSkills() {
        return Collections.unmodifiableSet(this.unlockedSkills);
    }

    public boolean hasUnlockedSkill(String skillId) {
        return this.unlockedSkills.contains(skillId);
    }

    public void unlockSkill(String skillId) {
        if (skillId != null && !skillId.isEmpty()) {
            this.unlockedSkills.add(skillId);
        }
    }

    public void removeUnlockedSkill(String skillId) {
        this.unlockedSkills.remove(skillId);
    }

    public int getRequirementProgress(String progressKey) {
        Integer value = this.requirementProgress.get(progressKey);
        return value == null ? 0 : value.intValue();
    }

    public Map<String, Integer> getAllRequirementProgress() {
        return Collections.unmodifiableMap(this.requirementProgress);
    }

    public void setRequirementProgress(String progressKey, int value) {
        if (progressKey == null || progressKey.isEmpty()) {
            return;
        }

        if (value <= 0) {
            this.requirementProgress.remove(progressKey);
        } else {
            this.requirementProgress.put(progressKey, Integer.valueOf(value));
        }
    }

    public int addRequirementProgress(String progressKey, int delta) {
        if (progressKey == null || progressKey.isEmpty()) {
            return 0;
        }

        int next = getRequirementProgress(progressKey) + delta;
        setRequirementProgress(progressKey, next);
        return getRequirementProgress(progressKey);
    }

    public void clearRequirementProgressForSkill(String skillId) {
        if (skillId == null || skillId.isEmpty()) {
            return;
        }

        String prefix = skillId + "#";
        Iterator<Map.Entry<String, Integer>> iterator = this.requirementProgress.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Integer> entry = iterator.next();
            if (entry.getKey().startsWith(prefix)) {
                iterator.remove();
            }
        }
    }

    public void clear() {
        this.skillPoints = 0;
        this.unlockedSkills.clear();
        this.requirementProgress.clear();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("skill_points", this.skillPoints);

        ListTag unlockedSkillsTag = new ListTag();
        for (String skillId : this.unlockedSkills) {
            unlockedSkillsTag.add(StringTag.valueOf(skillId));
        }
        tag.put("unlocked_skills", unlockedSkillsTag);

        ListTag progressTag = new ListTag();
        for (Map.Entry<String, Integer> entry : this.requirementProgress.entrySet()) {
            CompoundTag progressEntry = new CompoundTag();
            progressEntry.putString("key", entry.getKey());
            progressEntry.putInt("value", entry.getValue().intValue());
            progressTag.add(progressEntry);
        }
        tag.put("requirement_progress", progressTag);

        return tag;
    }

    public static ProfessionState load(CompoundTag tag) {
        ProfessionState state = new ProfessionState();
        state.setSkillPoints(tag.getInt("skill_points"));

        ListTag unlockedSkillsTag = tag.getList("unlocked_skills", Tag.TAG_STRING);
        for (int i = 0; i < unlockedSkillsTag.size(); i++) {
            state.unlockSkill(unlockedSkillsTag.getString(i));
        }

        ListTag progressTag = tag.getList("requirement_progress", Tag.TAG_COMPOUND);
        for (int i = 0; i < progressTag.size(); i++) {
            CompoundTag progressEntry = progressTag.getCompound(i);
            state.setRequirementProgress(progressEntry.getString("key"), progressEntry.getInt("value"));
        }

        return state;
    }

    public ProfessionState copy() {
        ProfessionState copy = new ProfessionState();
        copy.skillPoints = this.skillPoints;
        copy.unlockedSkills.addAll(this.unlockedSkills);
        copy.requirementProgress.putAll(this.requirementProgress);
        return copy;
    }
}