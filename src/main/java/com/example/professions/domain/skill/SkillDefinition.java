package com.example.professions.domain.skill;

import com.example.professions.domain.permission.PermissionDefinition;
import com.example.professions.domain.requirement.RequirementDefinition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SkillDefinition {
    private final String id;
    private final String nameKey;
    private final String descriptionKey;
    private final String displayName;
    private final String displayDescription;
    private final String iconType;
    private final String icon;
    private final SkillUnlockType unlockType;
    private final int pointCost;
    private final int pointsReward;
    private final boolean disabled;
    private final List<String> parents;
    private final List<RequirementDefinition> requirements;
    private final List<PermissionDefinition> permissions;

    public SkillDefinition(String id,
                           String nameKey,
                           String descriptionKey,
                           String displayName,
                           String displayDescription,
                           String iconType,
                           String icon,
                           SkillUnlockType unlockType,
                           int pointCost,
                           int pointsReward,
                           boolean disabled,
                           List<String> parents,
                           List<RequirementDefinition> requirements,
                           List<PermissionDefinition> permissions) {
        this.id = id;
        this.nameKey = nameKey;
        this.descriptionKey = descriptionKey;
        this.displayName = displayName;
        this.displayDescription = displayDescription;
        this.iconType = iconType;
        this.icon = icon;
        this.unlockType = unlockType;
        this.pointCost = pointCost;
        this.pointsReward = pointsReward;
        this.disabled = disabled;
        this.parents = new ArrayList<String>(parents);
        this.requirements = new ArrayList<RequirementDefinition>(requirements);
        this.permissions = new ArrayList<PermissionDefinition>(permissions);
    }

    public String getId() {
        return this.id;
    }

    public String getNameKey() {
        return this.nameKey;
    }

    public String getDescriptionKey() {
        return this.descriptionKey;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public String getDisplayDescription() {
        return this.displayDescription;
    }

    public String getResolvedDisplayName() {
        if (this.displayName != null && !this.displayName.isEmpty()) {
            return this.displayName;
        }
        if (this.nameKey != null && !this.nameKey.isEmpty()) {
            return this.nameKey;
        }
        return this.id;
    }

    public String getResolvedDisplayDescription() {
        if (this.displayDescription != null && !this.displayDescription.isEmpty()) {
            return this.displayDescription;
        }
        if (this.descriptionKey != null && !this.descriptionKey.isEmpty()) {
            return this.descriptionKey;
        }
        return "";
    }

    public String getIconType() {
        return this.iconType;
    }

    public String getIcon() {
        return this.icon;
    }

    public SkillUnlockType getUnlockType() {
        return this.unlockType;
    }

    public int getPointCost() {
        return this.pointCost;
    }

    public int getPointsReward() {
        return this.pointsReward;
    }

    public boolean isDisabled() {
        return this.disabled;
    }

    public List<String> getParents() {
        return Collections.unmodifiableList(this.parents);
    }

    public List<RequirementDefinition> getRequirements() {
        return Collections.unmodifiableList(this.requirements);
    }

    public List<PermissionDefinition> getPermissions() {
        return Collections.unmodifiableList(this.permissions);
    }
}