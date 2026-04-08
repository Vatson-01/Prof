package com.example.professions.network;

import com.example.professions.ModConstants;
import com.example.professions.network.packet.C2SBuySkillPacket;
import com.example.professions.network.packet.C2SChooseProfessionPacket;
import com.example.professions.network.packet.C2SClaimActionSkillPacket;
import com.example.professions.network.packet.C2SOpenProfessionScreenRequestPacket;
import com.example.professions.network.packet.C2SResetProfessionPacket;
import com.example.professions.network.packet.C2SSwingProgressPacket;
import com.example.professions.network.packet.S2COpenProfessionSelectionPacket;
import com.example.professions.network.packet.S2COpenProfessionTreePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;
    private static boolean initialized = false;

    private ModNetwork() {
    }

    public static void init() {
        if (initialized) {
            return;
        }

        initialized = true;

        CHANNEL.messageBuilder(C2SOpenProfessionScreenRequestPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(C2SOpenProfessionScreenRequestPacket::new)
                .encoder(C2SOpenProfessionScreenRequestPacket::encode)
                .consumerMainThread(C2SOpenProfessionScreenRequestPacket::handle)
                .add();

        CHANNEL.messageBuilder(C2SChooseProfessionPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(C2SChooseProfessionPacket::new)
                .encoder(C2SChooseProfessionPacket::encode)
                .consumerMainThread(C2SChooseProfessionPacket::handle)
                .add();

        CHANNEL.messageBuilder(C2SClaimActionSkillPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(C2SClaimActionSkillPacket::new)
                .encoder(C2SClaimActionSkillPacket::encode)
                .consumerMainThread(C2SClaimActionSkillPacket::handle)
                .add();

        CHANNEL.messageBuilder(C2SBuySkillPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(C2SBuySkillPacket::new)
                .encoder(C2SBuySkillPacket::encode)
                .consumerMainThread(C2SBuySkillPacket::handle)
                .add();

        CHANNEL.messageBuilder(C2SSwingProgressPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(C2SSwingProgressPacket::new)
                .encoder(C2SSwingProgressPacket::encode)
                .consumerMainThread(C2SSwingProgressPacket::handle)
                .add();

        CHANNEL.messageBuilder(C2SResetProfessionPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(C2SResetProfessionPacket::new)
                .encoder(C2SResetProfessionPacket::encode)
                .consumerMainThread(C2SResetProfessionPacket::handle)
                .add();

        CHANNEL.messageBuilder(S2COpenProfessionSelectionPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(S2COpenProfessionSelectionPacket::new)
                .encoder(S2COpenProfessionSelectionPacket::encode)
                .consumerMainThread(S2COpenProfessionSelectionPacket::handle)
                .add();

        CHANNEL.messageBuilder(S2COpenProfessionTreePacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(S2COpenProfessionTreePacket::new)
                .encoder(S2COpenProfessionTreePacket::encode)
                .consumerMainThread(S2COpenProfessionTreePacket::handle)
                .add();
    }

    private static int nextId() {
        return packetId++;
    }

    public static <T> void sendToPlayer(ServerPlayer player, T packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static <T> void sendToServer(T packet) {
        CHANNEL.sendToServer(packet);
    }
}