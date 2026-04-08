package com.example.professions.network.packet;

import com.example.professions.config.ModDefinitionManager;
import com.example.professions.config.ModServerConfig;
import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.domain.skill.SkillDefinition;
import com.example.professions.domain.skill.SkillUnlockType;
import com.example.professions.network.ModNetwork;
import com.example.professions.network.view.ProfessionViewFactory;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.progress.UnlockAvailabilityService;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SBuySkillPacket {
    private final String professionId;
    private final String skillId;

    public C2SBuySkillPacket(String professionId, String skillId) {
        this.professionId = professionId;
        this.skillId = skillId;
    }

    public C2SBuySkillPacket(FriendlyByteBuf buf) {
        this.professionId = buf.readUtf();
        this.skillId = buf.readUtf();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.professionId);
        buf.writeUtf(this.skillId);
    }

    public static void handle(C2SBuySkillPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();

        if (player != null) {
            RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
            ProfessionDefinition profession = registry.getProfession(packet.professionId);
            SkillDefinition skill = registry.getSkill(packet.skillId);

            if (profession != null
                    && skill != null
                    && profession.containsSkill(packet.skillId)
                    && !skill.isDisabled()
                    && skill.getUnlockType() == SkillUnlockType.POINTS
                    && UnlockAvailabilityService.isSkillUnlockable(player, packet.professionId, packet.skillId, registry)
                    && PlayerProfessionService.spendProfessionPoints(player, packet.professionId, skill.getPointCost())) {

                PlayerProfessionService.unlockProfessionSkill(player, packet.professionId, packet.skillId);
                UnlockAvailabilityService.syncUnlockableNotifications(player, registry);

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