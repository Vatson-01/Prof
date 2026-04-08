package com.example.professions.domain.requirement;

public enum RequirementType {
    KILL_ENTITY,
    CRAFT_ITEM,
    MINE_BLOCK,
    OBTAIN_ITEM,
    UNLOCK_SKILL,
    TAME_ENTITY,
    BREAK_BLOCK,
    BREED_ENTITY,
    TILL_BLOCK,
    SWING,
    HIT_ENTITY,
    HIT_PLAYER,
    KILL_PLAYER,
    DEAL_DAMAGE_ENTITY,
    DEAL_DAMAGE_PLAYER;

    public static RequirementType fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Requirement type cannot be null");
        }

        String normalized = raw.trim().toUpperCase();
        for (RequirementType value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }

        throw new IllegalArgumentException("Unknown requirement type: " + raw);
    }
}