package com.example.professions.permission;

import com.example.professions.config.ModServerConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DenyMessageService {
    private static final Map<UUID, Map<String, Long>> LAST_MESSAGES = new HashMap<UUID, Map<String, Long>>();

    private DenyMessageService() {
    }

    public static void sendDenied(ServerPlayer player, String key, String message) {
        long now = player.serverLevel().getGameTime();
        long cooldown = ModServerConfig.DENY_MESSAGE_COOLDOWN_TICKS.get().longValue();

        Map<String, Long> playerMap = LAST_MESSAGES.get(player.getUUID());
        if (playerMap == null) {
            playerMap = new HashMap<String, Long>();
            LAST_MESSAGES.put(player.getUUID(), playerMap);
        }

        Long last = playerMap.get(key);
        if (last != null && now - last.longValue() < cooldown) {
            return;
        }

        playerMap.put(key, Long.valueOf(now));
        player.sendSystemMessage(Component.literal(message));
    }

    public static void clearPlayer(ServerPlayer player) {
        LAST_MESSAGES.remove(player.getUUID());
    }
}