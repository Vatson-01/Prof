package com.example.professions.registry;

import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.domain.skill.SkillDefinition;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class RuntimeDefinitionRegistry {
    private final Map<String, ProfessionDefinition> professions = new LinkedHashMap<String, ProfessionDefinition>();
    private final Map<String, SkillDefinition> skills = new LinkedHashMap<String, SkillDefinition>();

    public void clear() {
        this.professions.clear();
        this.skills.clear();
    }

    public void putProfession(ProfessionDefinition definition) {
        this.professions.put(definition.getId(), definition);
    }

    public void putSkill(SkillDefinition definition) {
        this.skills.put(definition.getId(), definition);
    }

    public ProfessionDefinition getProfession(String id) {
        return this.professions.get(id);
    }

    public SkillDefinition getSkill(String id) {
        return this.skills.get(id);
    }

    public boolean hasProfession(String id) {
        return this.professions.containsKey(id);
    }

    public boolean hasSkill(String id) {
        return this.skills.containsKey(id);
    }

    public Collection<ProfessionDefinition> getProfessions() {
        return Collections.unmodifiableCollection(this.professions.values());
    }

    public Collection<SkillDefinition> getSkills() {
        return Collections.unmodifiableCollection(this.skills.values());
    }

    public int getProfessionCount() {
        return this.professions.size();
    }

    public int getSkillCount() {
        return this.skills.size();
    }
}