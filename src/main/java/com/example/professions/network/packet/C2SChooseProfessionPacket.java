package com.example.professions.network.packet;

import com.example.professions.config.ModDefinitionManager;
import com.example.professions.config.ModServerConfig;
import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.network.ModNetwork;
import com.example.professions.network.view.ProfessionViewFactory;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.progress.UnlockAvailabilityService;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SChooseProfessionPacket {
    private final String professionId;

    public C2SChooseProfessionPacket(String professionId) {
        this.professionId = professionId;
    }

    public C2SChooseProfessionPacket(FriendlyByteBuf buf) {
        this.professionId = buf.readUtf();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.professionId);
    }

    public String getProfessionId() {
        return this.professionId;
    }

    public static void handle(C2SChooseProfessionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();

        if (player != null) {
            RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
            if (registry.hasProfession(packet.professionId)) {
                PlayerProfessionService.setCurrentProfession(player, packet.professionId);
                UnlockAvailabilityService.syncUnlockableNotifications(player, registry);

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