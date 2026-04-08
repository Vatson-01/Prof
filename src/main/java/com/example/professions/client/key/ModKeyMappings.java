package com.example.professions.client.key;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.common.util.Lazy;
import org.lwjgl.glfw.GLFW;

public final class ModKeyMappings {
    public static final Lazy<KeyMapping> OPEN_PROFESSION_SCREEN = Lazy.of(() ->
            new KeyMapping(
                    "key.professions.open_screen",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_P,
                    "key.categories.professions"
            )
    );

    private ModKeyMappings() {
    }
}