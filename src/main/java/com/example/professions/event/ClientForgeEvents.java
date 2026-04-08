package com.example.professions.client.event;

import com.example.professions.ModConstants;
import com.example.professions.client.key.ModKeyMappings;
import com.example.professions.network.ModNetwork;
import com.example.professions.network.packet.C2SOpenProfessionScreenRequestPacket;
import com.example.professions.network.packet.C2SSwingProgressPacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ModConstants.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientForgeEvents {
    private ClientForgeEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        while (ModKeyMappings.OPEN_PROFESSION_SCREEN.get().consumeClick()) {
            ModNetwork.sendToServer(new C2SOpenProfessionScreenRequestPacket());
        }
    }

    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        ModNetwork.sendToServer(new C2SSwingProgressPacket());
    }
}