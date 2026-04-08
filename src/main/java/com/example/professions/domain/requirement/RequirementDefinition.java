package com.example.professions.domain.requirement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RequirementDefinition {
    private final String id;
    private final RequirementType type;
    private final int amount;
    private final String displayText;

    private final List<String> entityIds;
    private final List<String> entityTags;
    private final List<String> itemIds;
    private final List<String> itemTags;
    private final List<String> blockIds;
    private final List<String> blockTags;
    private final List<String> skillIds;

    public RequirementDefinition(String id,
                                 RequirementType type,
                                 int amount,
                                 String displayText,
                                 List<String> entityIds,
                                 List<String> entityTags,
                                 List<String> itemIds,
                                 List<String> itemTags,
                                 List<String> blockIds,
                                 List<String> blockTags,
                                 List<String> skillIds) {
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.displayText = displayText;
        this.entityIds = new ArrayList<String>(entityIds);
        this.entityTags = new ArrayList<String>(entityTags);
        this.itemIds = new ArrayList<String>(itemIds);
        this.itemTags = new ArrayList<String>(itemTags);
        this.blockIds = new ArrayList<String>(blockIds);
        this.blockTags = new ArrayList<String>(blockTags);
        this.skillIds = new ArrayList<String>(skillIds);
    }

    public String getId() {
        return this.id;
    }

    public RequirementType getType() {
        return this.type;
    }

    public int getAmount() {
        return this.amount;
    }

    public String getDisplayText() {
        return this.displayText;
    }

    public List<String> getEntityIds() {
        return Collections.unmodifiableList(this.entityIds);
    }

    public List<String> getEntityTags() {
        return Collections.unmodifiableList(this.entityTags);
    }

    public List<String> getItemIds() {
        return Collections.unmodifiableList(this.itemIds);
    }

    public List<String> getItemTags() {
        return Collections.unmodifiableList(this.itemTags);
    }

    public List<String> getBlockIds() {
        return Collections.unmodifiableList(this.blockIds);
    }

    public List<String> getBlockTags() {
        return Collections.unmodifiableList(this.blockTags);
    }

    public List<String> getSkillIds() {
        return Collections.unmodifiableList(this.skillIds);
    }
}