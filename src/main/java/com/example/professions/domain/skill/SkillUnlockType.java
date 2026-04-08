package com.example.professions.domain.skill;

public enum SkillUnlockType {
    ACTION,
    POINTS,
    ADMIN;

    public static SkillUnlockType fromString(String raw) {
        if (raw == null) {
            return ACTION;
        }

        String normalized = raw.trim().toUpperCase();
        for (SkillUnlockType value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }

        throw new IllegalArgumentException("Unknown unlock type: " + raw);
    }
}