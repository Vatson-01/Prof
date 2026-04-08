package com.example.professions.network.view;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ProfessionTreeSkillView {
    private final String id;
    private final String nameKey;
    private final String descriptionKey;
    private final String iconType;
    private final String icon;
    private final String unlockType;
    private final int pointCost;
    private final int pointsReward;
    private final int x;
    private final int y;
    private final boolean unlocked;
    private final boolean unlockable;
    private final List<String> parents;
    private final List<String> requirementLines;

    public ProfessionTreeSkillView(String id,
                                   String nameKey,
                                   String descriptionKey,
                                   String iconType,
                                   String icon,
                                   String unlockType,
                                   int pointCost,
                                   int pointsReward,
                                   int x,
                                   int y,
                                   boolean unlocked,
                                   boolean unlockable,
                                   List<String> parents,
                                   List<String> requirementLines) {
        this.id = id;
        this.nameKey = nameKey;
        this.descriptionKey = descriptionKey;
        this.iconType = iconType;
        this.icon = icon;
        this.unlockType = unlockType;
        this.pointCost = pointCost;
        this.pointsReward = pointsReward;
        this.x = x;
        this.y = y;
        this.unlocked = unlocked;
        this.unlockable = unlockable;
        this.parents = new ArrayList<String>(parents);
        this.requirementLines = new ArrayList<String>(requirementLines);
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

    public String getIconType() {
        return this.iconType;
    }

    public String getIcon() {
        return this.icon;
    }

    public String getUnlockType() {
        return this.unlockType;
    }

    public int getPointCost() {
        return this.pointCost;
    }

    public int getPointsReward() {
        return this.pointsReward;
    }

    public int getX() {
        return this.x;
    }

    public int getY() {
        return this.y;
    }

    public boolean isUnlocked() {
        return this.unlocked;
    }

    public boolean isUnlockable() {
        return this.unlockable;
    }

    public List<String> getParents() {
        return Collections.unmodifiableList(this.parents);
    }

    public List<String> getRequirementLines() {
        return Collections.unmodifiableList(this.requirementLines);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.id != null ? this.id : "");
        buf.writeUtf(this.nameKey != null ? this.nameKey : "");
        buf.writeUtf(this.descriptionKey != null ? this.descriptionKey : "");
        buf.writeUtf(this.iconType != null ? this.iconType : "item");
        buf.writeUtf(this.icon != null ? this.icon : "");
        buf.writeUtf(this.unlockType != null ? this.unlockType : "");
        buf.writeInt(this.pointCost);
        buf.writeInt(this.pointsReward);
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeBoolean(this.unlocked);
        buf.writeBoolean(this.unlockable);

        buf.writeInt(this.parents.size());
        for (String parent : this.parents) {
            buf.writeUtf(parent != null ? parent : "");
        }

        buf.writeInt(this.requirementLines.size());
        for (String line : this.requirementLines) {
            buf.writeUtf(line != null ? line : "");
        }
    }

    public static ProfessionTreeSkillView read(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        String nameKey = buf.readUtf();
        String descriptionKey = buf.readUtf();
        String iconType = buf.readUtf();
        String icon = buf.readUtf();
        String unlockType = buf.readUtf();
        int pointCost = buf.readInt();
        int pointsReward = buf.readInt();
        int x = buf.readInt();
        int y = buf.readInt();
        boolean unlocked = buf.readBoolean();
        boolean unlockable = buf.readBoolean();

        int parentCount = buf.readInt();
        List<String> parents = new ArrayList<String>();
        for (int i = 0; i < parentCount; i++) {
            parents.add(buf.readUtf());
        }

        int lineCount = buf.readInt();
        List<String> requirementLines = new ArrayList<String>();
        for (int i = 0; i < lineCount; i++) {
            requirementLines.add(buf.readUtf());
        }

        return new ProfessionTreeSkillView(
                id,
                nameKey,
                descriptionKey,
                iconType,
                icon,
                unlockType,
                pointCost,
                pointsReward,
                x,
                y,
                unlocked,
                unlockable,
                parents,
                requirementLines
        );
    }
}