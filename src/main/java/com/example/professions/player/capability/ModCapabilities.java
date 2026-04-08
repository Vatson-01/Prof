package com.example.professions.player.capability;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

public final class ModCapabilities {
    public static final Capability<IPlayerProfessionData> PLAYER_PROFESSION_DATA =
            CapabilityManager.get(new CapabilityToken<IPlayerProfessionData>() {});

    private ModCapabilities() {
    }
}