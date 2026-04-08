package com.example.professions.network.view;

import net.minecraft.network.FriendlyByteBuf;

public class ProfessionSelectionEntry {
    private final String id;
    private final String nameKey;
    private final String descriptionKey;
    private final String iconType;
    private final String icon;

    public ProfessionSelectionEntry(String id, String nameKey, String descriptionKey, String iconType, String icon) {
        this.id = id;
        this.nameKey = nameKey;
        this.descriptionKey = descriptionKey;
        this.iconType = iconType;
        this.icon = icon;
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

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.id != null ? this.id : "");
        buf.writeUtf(this.nameKey != null ? this.nameKey : "");
        buf.writeUtf(this.descriptionKey != null ? this.descriptionKey : "");
        buf.writeUtf(this.iconType != null ? this.iconType : "item");
        buf.writeUtf(this.icon != null ? this.icon : "");
    }

    public static ProfessionSelectionEntry read(FriendlyByteBuf buf) {
        return new ProfessionSelectionEntry(
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf()
        );
    }
}