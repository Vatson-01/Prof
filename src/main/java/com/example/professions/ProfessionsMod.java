package com.example.professions;

import com.example.professions.config.ModServerConfig;
import com.example.professions.event.ModForgeEvents;
import com.example.professions.network.ModNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(ModConstants.MOD_ID)
public class ProfessionsMod {
    public static final Logger LOGGER = LogUtils.getLogger();

    public ProfessionsMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ModServerConfig.SPEC);
        ModNetwork.init();
        MinecraftForge.EVENT_BUS.register(new ModForgeEvents());

        LOGGER.info("{} initialized", ModConstants.MOD_NAME);
    }
}