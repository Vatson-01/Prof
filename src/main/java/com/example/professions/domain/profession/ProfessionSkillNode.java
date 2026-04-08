package com.example.professions.domain.profession;

public class ProfessionSkillNode {
    private final String skillId;
    private final int x;
    private final int y;
    private final boolean visible;

    public ProfessionSkillNode(String skillId, int x, int y, boolean visible) {
        this.skillId = skillId;
        this.x = x;
        this.y = y;
        this.visible = visible;
    }

    public String getSkillId() {
        return this.skillId;
    }

    public int getX() {
        return this.x;
    }

    public int getY() {
        return this.y;
    }

    public boolean isVisible() {
        return this.visible;
    }
}