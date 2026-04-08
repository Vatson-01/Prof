package com.example.professions.client.screen;

import com.example.professions.network.ModNetwork;
import com.example.professions.network.packet.C2SChooseProfessionPacket;
import com.example.professions.network.view.ProfessionSelectionEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ProfessionSelectionScreen extends Screen {
    private final List<ProfessionSelectionEntry> entries;
    private final boolean canClose;
    private final List<ButtonEntry> buttons = new ArrayList<ButtonEntry>();

    public ProfessionSelectionScreen(List<ProfessionSelectionEntry> entries, boolean canClose) {
        super(Component.translatable("screen.professions.selection.title"));
        this.entries = new ArrayList<ProfessionSelectionEntry>(entries);
        this.canClose = canClose;
    }

    @Override
    protected void init() {
        this.buttons.clear();

        int buttonWidth = 240;
        int buttonHeight = 24;
        int startX = this.width / 2 - buttonWidth / 2;
        int startY = 50;

        for (int i = 0; i < this.entries.size(); i++) {
            ProfessionSelectionEntry entry = this.entries.get(i);
            int y = startY + i * 30;

            Button button = Button.builder(
                    Component.literal(entry.getNameKey()),
                    btn -> ModNetwork.sendToServer(new C2SChooseProfessionPacket(entry.getId()))
            ).bounds(startX, y, buttonWidth, buttonHeight).build();

            this.addRenderableWidget(button);
            this.buttons.add(new ButtonEntry(button, entry));
        }

        if (this.canClose) {
            this.addRenderableWidget(Button.builder(
                    Component.translatable("screen.professions.common.close"),
                    btn -> this.onClose()
            ).bounds(this.width / 2 - 50, this.height - 35, 100, 20).build());
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return this.canClose;
    }

    @Override
    public void onClose() {
        if (this.canClose) {
            super.onClose();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFFFF);
        guiGraphics.drawCenteredString(
                this.font,
                Component.translatable("screen.professions.selection.subtitle"),
                this.width / 2,
                30,
                0xAAAAAA
        );

        for (ButtonEntry entry : this.buttons) {
            ItemStack iconStack = IconRenderHelper.resolveStack(entry.entry.getIconType(), entry.entry.getIcon());
            guiGraphics.renderItem(iconStack, entry.button.getX() + 4, entry.button.getY() + 4);

            if (entry.button.isHoveredOrFocused()) {
                List<Component> tooltip = new ArrayList<Component>();
                tooltip.add(Component.literal(entry.entry.getNameKey()));
                if (!entry.entry.getDescriptionKey().isEmpty()) {
                    tooltip.add(Component.literal(entry.entry.getDescriptionKey()));
                }
                guiGraphics.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
                break;
            }
        }
    }

    private static class ButtonEntry {
        private final Button button;
        private final ProfessionSelectionEntry entry;

        private ButtonEntry(Button button, ProfessionSelectionEntry entry) {
            this.button = button;
            this.entry = entry;
        }
    }
}