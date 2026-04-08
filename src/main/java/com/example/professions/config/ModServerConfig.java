package com.example.professions.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModServerConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue SHOW_SELECTION_HINT_ON_JOIN;
    public static final ForgeConfigSpec.BooleanValue ALLOW_CLOSE_INITIAL_SELECTION;
    public static final ForgeConfigSpec.BooleanValue RESET_BUTTON_ENABLED;
    public static final ForgeConfigSpec.BooleanValue HIGHLIGHT_UNLOCKABLE_SKILLS;
    public static final ForgeConfigSpec.BooleanValue NOTIFY_UNLOCKABLE_SKILLS;
    public static final ForgeConfigSpec.BooleanValue COUNT_PROGRESS_ONLY_FOR_CURRENT_PROFESSION;
    public static final ForgeConfigSpec.IntValue DENY_MESSAGE_COOLDOWN_TICKS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("general");

        SHOW_SELECTION_HINT_ON_JOIN = builder
                .comment("Show a temporary chat hint on login if player has no active profession yet.")
                .define("showSelectionHintOnJoin", true);

        ALLOW_CLOSE_INITIAL_SELECTION = builder
                .comment("Whether the initial profession selection screen may be closed.")
                .define("allowCloseInitialSelection", true);

        RESET_BUTTON_ENABLED = builder
                .comment("Whether the profession reset button should be available in GUI.")
                .define("resetButtonEnabled", true);

        HIGHLIGHT_UNLOCKABLE_SKILLS = builder
                .comment("Highlight skills that are available for unlocking.")
                .define("highlightUnlockableSkills", true);

        NOTIFY_UNLOCKABLE_SKILLS = builder
                .comment("Send a notification when a skill becomes available for unlocking.")
                .define("notifyUnlockableSkills", true);

        COUNT_PROGRESS_ONLY_FOR_CURRENT_PROFESSION = builder
                .comment("If true, progress is only accumulated for the player's current active profession.")
                .define("countProgressOnlyForCurrentProfession", true);

        DENY_MESSAGE_COOLDOWN_TICKS = builder
                .comment("Cooldown in ticks for repeated deny messages.")
                .defineInRange("denyMessageCooldownTicks", 40, 0, Integer.MAX_VALUE);

        builder.pop();

        SPEC = builder.build();
    }

    private ModServerConfig() {
    }
}