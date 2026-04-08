package com.example.professions.domain.permission;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PermissionDefinition {
    private final PermissionType type;

    private final List<String> entityIds;
    private final List<String> entityTags;
    private final List<String> itemIds;
    private final List<String> itemTags;
    private final List<String> blockIds;
    private final List<String> blockTags;

    public PermissionDefinition(PermissionType type,
                                List<String> entityIds,
                                List<String> entityTags,
                                List<String> itemIds,
                                List<String> itemTags,
                                List<String> blockIds,
                                List<String> blockTags) {
        this.type = type;
        this.entityIds = new ArrayList<String>(entityIds);
        this.entityTags = new ArrayList<String>(entityTags);
        this.itemIds = new ArrayList<String>(itemIds);
        this.itemTags = new ArrayList<String>(itemTags);
        this.blockIds = new ArrayList<String>(blockIds);
        this.blockTags = new ArrayList<String>(blockTags);
    }

    public PermissionType getType() {
        return this.type;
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
}