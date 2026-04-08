package com.example.professions.domain.permission;

public enum PermissionType {
    RECIPE_UNLOCK,
    USE_ITEM,
    EQUIP_ITEM,
    DAMAGE_WITH_ITEM,
    MINE_WITH_ITEM,
    BREAK_BLOCK,
    PLACE_BLOCK,
    INTERACT_BLOCK,
    PLANT_CROP,
    BREED_ENTITY,
    TAME_ENTITY,
    RIDE_ENTITY,
    USE_LEAD,
    USE_SHIELD,
    USE_BOW,
    USE_CROSSBOW;

    public static PermissionType fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Permission type cannot be null");
        }

        String normalized = raw.trim().toUpperCase();
        for (PermissionType value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }

        throw new IllegalArgumentException("Unknown permission type: " + raw);
    }
}