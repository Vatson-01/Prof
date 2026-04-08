package com.example.professions.network.packet;

import com.example.professions.client.ClientPacketHandlers;
import com.example.professions.network.view.ProfessionTreeSkillView;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class S2COpenProfessionTreePacket {
    private final String professionId;
    private final String professionNameKey;
    private final String professionDescriptionKey;
    private final int skillPoints;
    private final boolean resetEnabled;
    private final List<ProfessionTreeSkillView> skills;

    public S2COpenProfessionTreePacket(String professionId,
                                       String professionNameKey,
                                       String professionDescriptionKey,
                                       int skillPoints,
                                       boolean resetEnabled,
                                       List<ProfessionTreeSkillView> skills) {
        this.professionId = professionId;
        this.professionNameKey = professionNameKey;
        this.professionDescriptionKey = professionDescriptionKey;
        this.skillPoints = skillPoints;
        this.resetEnabled = resetEnabled;
        this.skills = new ArrayList<ProfessionTreeSkillView>(skills);
    }

    public S2COpenProfessionTreePacket(FriendlyByteBuf buf) {
        this.professionId = buf.readUtf();
        this.professionNameKey = buf.readUtf();
        this.professionDescriptionKey = buf.readUtf();
        this.skillPoints = buf.readInt();
        this.resetEnabled = buf.readBoolean();

        int size = buf.readInt();
        List<ProfessionTreeSkillView> readSkills = new ArrayList<ProfessionTreeSkillView>();
        for (int i = 0; i < size; i++) {
            readSkills.add(ProfessionTreeSkillView.read(buf));
        }
        this.skills = readSkills;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.professionId != null ? this.professionId : "");
        buf.writeUtf(this.professionNameKey != null ? this.professionNameKey : "");
        buf.writeUtf(this.professionDescriptionKey != null ? this.professionDescriptionKey : "");
        buf.writeInt(this.skillPoints);
        buf.writeBoolean(this.resetEnabled);

        buf.writeInt(this.skills.size());
        for (ProfessionTreeSkillView skill : this.skills) {
            skill.write(buf);
        }
    }

    public String getProfessionId() {
        return this.professionId;
    }

    public String getProfessionNameKey() {
        return this.professionNameKey;
    }

    public String getProfessionDescriptionKey() {
        return this.professionDescriptionKey;
    }

    public int getSkillPoints() {
        return this.skillPoints;
    }

    public boolean isResetEnabled() {
        return this.resetEnabled;
    }

    public List<ProfessionTreeSkillView> getSkills() {
        return Collections.unmodifiableList(this.skills);
    }

    public static void handle(final S2COpenProfessionTreePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, new Supplier<Runnable>() {
            @Override
            public Runnable get() {
                return new Runnable() {
                    @Override
                    public void run() {
                        ClientPacketHandlers.openProfessionTree(packet);
                    }
                };
            }
        });
        context.setPacketHandled(true);
    }
}