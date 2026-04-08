package com.example.professions.domain.profession;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ProfessionDefinition {
    private final String id;
    private final String nameKey;
    private final String descriptionKey;
    private final String displayName;
    private final String displayDescription;
    private final String iconType;
    private final String icon;
    private final boolean visible;
    private final List<ProfessionSkillNode> skills;

    public ProfessionDefinition(String id,
                                String nameKey,
                                String descriptionKey,
                                String displayName,
                                String displayDescription,
                                String iconType,
                                String icon,
                                boolean visible,
                                List<ProfessionSkillNode> skills) {
        this.id = id;
        this.nameKey = nameKey;
        this.descriptionKey = descriptionKey;
        this.displayName = displayName;
        this.displayDescription = displayDescription;
        this.iconType = iconType;
        this.icon = icon;
        this.visible = visible;
        this.skills = new ArrayList<ProfessionSkillNode>(skills);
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

    public boolean isVisible() {
        return this.visible;
    }

    public List<ProfessionSkillNode> getSkills() {
        return Collections.unmodifiableList(this.skills);
    }

    public boolean containsSkill(String skillId) {
        for (ProfessionSkillNode node : this.skills) {
            if (node.getSkillId().equals(skillId)) {
                return true;
            }
        }
        return false;
    }
}