package com.example.professions.client;

import com.example.professions.client.screen.ProfessionSelectionScreen;
import com.example.professions.client.screen.ProfessionTreeScreen;
import com.example.professions.network.packet.S2COpenProfessionSelectionPacket;
import com.example.professions.network.packet.S2COpenProfessionTreePacket;
import net.minecraft.client.Minecraft;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {
    }

    public static void openProfessionSelection(S2COpenProfessionSelectionPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new ProfessionSelectionScreen(packet.getEntries(), packet.canClose()));
    }

    public static void openProfessionTree(S2COpenProfessionTreePacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new ProfessionTreeScreen(
                packet.getProfessionId(),
                packet.getProfessionNameKey(),
                packet.getProfessionDescriptionKey(),
                packet.getSkillPoints(),
                packet.isResetEnabled(),
                packet.getSkills()
        ));
    }
}