package com.example.professions.network.view;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ProfessionRequirementView {
    private final String type;
    private final int progress;
    private final int amount;
    private final List<String> entityIds;
    private final List<String> entityTags;
    private final List<String> itemIds;
    private final List<String> itemTags;
    private final List<String> blockIds;
    private final List<String> blockTags;
    private final List<String> skillIds;

    public ProfessionRequirementView(String type,
                                     int progress,
                                     int amount,
                                     List<String> entityIds,
                                     List<String> entityTags,
                                     List<String> itemIds,
                                     List<String> itemTags,
                                     List<String> blockIds,
                                     List<String> blockTags,
                                     List<String> skillIds) {
        this.type = type;
        this.progress = progress;
        this.amount = amount;
        this.entityIds = new ArrayList<String>(entityIds);
        this.entityTags = new ArrayList<String>(entityTags);
        this.itemIds = new ArrayList<String>(itemIds);
        this.itemTags = new ArrayList<String>(itemTags);
        this.blockIds = new ArrayList<String>(blockIds);
        this.blockTags = new ArrayList<String>(blockTags);
        this.skillIds = new ArrayList<String>(skillIds);
    }

    public String getType() {
        return this.type;
    }

    public int getProgress() {
        return this.progress;
    }

    public int getAmount() {
        return this.amount;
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

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.type);
        buf.writeInt(this.progress);
        buf.writeInt(this.amount);

        writeStringList(buf, this.entityIds);
        writeStringList(buf, this.entityTags);
        writeStringList(buf, this.itemIds);
        writeStringList(buf, this.itemTags);
        writeStringList(buf, this.blockIds);
        writeStringList(buf, this.blockTags);
        writeStringList(buf, this.skillIds);
    }

    public static ProfessionRequirementView read(FriendlyByteBuf buf) {
        return new ProfessionRequirementView(
                buf.readUtf(),
                buf.readInt(),
                buf.readInt(),
                readStringList(buf),
                readStringList(buf),
                readStringList(buf),
                readStringList(buf),
                readStringList(buf),
                readStringList(buf),
                readStringList(buf)
        );
    }

    private static void writeStringList(FriendlyByteBuf buf, List<String> values) {
        buf.writeInt(values.size());
        for (String value : values) {
            buf.writeUtf(value);
        }
    }

    private static List<String> readStringList(FriendlyByteBuf buf) {
        int size = buf.readInt();
        List<String> result = new ArrayList<String>();
        for (int i = 0; i < size; i++) {
            result.add(buf.readUtf());
        }
        return result;
    }
}