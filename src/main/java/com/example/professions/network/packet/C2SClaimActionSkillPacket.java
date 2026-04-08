package com.example.professions.network.packet;

import com.example.professions.config.ModDefinitionManager;
import com.example.professions.config.ModServerConfig;
import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.network.ModNetwork;
import com.example.professions.network.view.ProfessionViewFactory;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.progress.RequirementProgressService;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SClaimActionSkillPacket {
    private final String professionId;
    private final String skillId;

    public C2SClaimActionSkillPacket(String professionId, String skillId) {
        this.professionId = professionId;
        this.skillId = skillId;
    }

    public C2SClaimActionSkillPacket(FriendlyByteBuf buf) {
        this.professionId = buf.readUtf();
        this.skillId = buf.readUtf();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.professionId);
        buf.writeUtf(this.skillId);
    }

    public static void handle(C2SClaimActionSkillPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();

        if (player != null) {
            RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
            if (RequirementProgressService.claimActionSkill(player, packet.professionId, packet.skillId, registry)) {
                ProfessionDefinition profession = registry.getProfession(packet.professionId);

                ModNetwork.sendToPlayer(player, new S2COpenProfessionTreePacket(
                        packet.professionId,
                        profession.getResolvedDisplayName(),
                        profession.getResolvedDisplayDescription(),
                        PlayerProfessionService.getProfessionPoints(player, packet.professionId),
                        ModServerConfig.RESET_BUTTON_ENABLED.get(),
                        ProfessionViewFactory.buildProfessionTreeSkills(player, packet.professionId, registry)
                ));
            }
        }

        context.setPacketHandled(true);
    }
}