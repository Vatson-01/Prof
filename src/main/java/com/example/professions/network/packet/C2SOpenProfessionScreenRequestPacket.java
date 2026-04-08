package com.example.professions.network.packet;

import com.example.professions.config.ModDefinitionManager;
import com.example.professions.config.ModServerConfig;
import com.example.professions.domain.profession.ProfessionDefinition;
import com.example.professions.network.ModNetwork;
import com.example.professions.network.view.ProfessionViewFactory;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.registry.RuntimeDefinitionRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SOpenProfessionScreenRequestPacket {
    public C2SOpenProfessionScreenRequestPacket() {
    }

    public C2SOpenProfessionScreenRequestPacket(FriendlyByteBuf buf) {
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public static void handle(C2SOpenProfessionScreenRequestPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();

        if (player != null) {
            RuntimeDefinitionRegistry registry = ModDefinitionManager.getRegistry();
            String currentProfessionId = PlayerProfessionService.getCurrentProfessionId(player);

            if (currentProfessionId == null || currentProfessionId.isEmpty()) {
                ModNetwork.sendToPlayer(player, new S2COpenProfessionSelectionPacket(
                        ProfessionViewFactory.buildProfessionSelectionEntries(registry),
                        ModServerConfig.ALLOW_CLOSE_INITIAL_SELECTION.get()
                ));
            } else {
                ProfessionDefinition profession = registry.getProfession(currentProfessionId);
                String displayName = profession != null ? profession.getResolvedDisplayName() : currentProfessionId;
                String description = profession != null ? profession.getResolvedDisplayDescription() : "";

                ModNetwork.sendToPlayer(player, new S2COpenProfessionTreePacket(
                        currentProfessionId,
                        displayName,
                        description,
                        PlayerProfessionService.getProfessionPoints(player, currentProfessionId),
                        ModServerConfig.RESET_BUTTON_ENABLED.get(),
                        ProfessionViewFactory.buildProfessionTreeSkills(player, currentProfessionId, registry)
                ));
            }
        }

        context.setPacketHandled(true);
    }
}