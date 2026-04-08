package com.example.professions.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DefinitionLoadReport {
    private final List<DefinitionLoadIssue> issues = new ArrayList<DefinitionLoadIssue>();
    private int loadedProfessions;
    private int loadedSkills;

    public void addIssue(String source, String message) {
        this.issues.add(new DefinitionLoadIssue(source, message));
    }

    public List<DefinitionLoadIssue> getIssues() {
        return Collections.unmodifiableList(this.issues);
    }

    public boolean hasIssues() {
        return !this.issues.isEmpty();
    }

    public int getLoadedProfessions() {
        return this.loadedProfessions;
    }

    public void setLoadedProfessions(int loadedProfessions) {
        this.loadedProfessions = loadedProfessions;
    }

    public int getLoadedSkills() {
        return this.loadedSkills;
    }

    public void setLoadedSkills(int loadedSkills) {
        this.loadedSkills = loadedSkills;
    }
}