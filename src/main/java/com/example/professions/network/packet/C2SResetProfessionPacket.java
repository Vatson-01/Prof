package com.example.professions.network.packet;

import com.example.professions.config.ModDefinitionManager;
import com.example.professions.config.ModServerConfig;
import com.example.professions.network.ModNetwork;
import com.example.professions.network.view.ProfessionViewFactory;
import com.example.professions.player.service.PlayerProfessionService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SResetProfessionPacket {
    private final String professionId;

    public C2SResetProfessionPacket(String professionId) {
        this.professionId = professionId;
    }

    public C2SResetProfessionPacket(FriendlyByteBuf buf) {
        this.professionId = buf.readUtf();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.professionId);
    }

    public static void handle(C2SResetProfessionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();

        if (player != null) {
            PlayerProfessionService.resetProfessionState(player, packet.professionId);

            ModNetwork.sendToPlayer(player, new S2COpenProfessionSelectionPacket(
                    ProfessionViewFactory.buildProfessionSelectionEntries(ModDefinitionManager.getRegistry()),
                    ModServerConfig.ALLOW_CLOSE_INITIAL_SELECTION.get()
            ));
        }

        context.setPacketHandled(true);
    }
}