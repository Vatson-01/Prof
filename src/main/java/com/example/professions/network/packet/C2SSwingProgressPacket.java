package com.example.professions.network.packet;

import com.example.professions.config.ModDefinitionManager;
import com.example.professions.progress.RequirementProgressService;
import com.example.professions.progress.UnlockAvailabilityService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SSwingProgressPacket {
    public C2SSwingProgressPacket() {
    }

    public C2SSwingProgressPacket(FriendlyByteBuf buf) {
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public static void handle(C2SSwingProgressPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();

        if (player != null && player.getAttackStrengthScale(0.5F) >= 1.0F) {
            ItemStack mainHand = player.getMainHandItem();

            RequirementProgressService.incrementSwingProgress(
                    player,
                    mainHand.getItem(),
                    1,
                    ModDefinitionManager.getRegistry()
            );

            player.resetAttackStrengthTicker();
            UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());
        }

        context.setPacketHandled(true);
    }
}