package com.example.professions.client.screen;

import com.example.professions.network.ModNetwork;
import com.example.professions.network.packet.C2SBuySkillPacket;
import com.example.professions.network.packet.C2SClaimActionSkillPacket;
import com.example.professions.network.packet.C2SOpenProfessionScreenRequestPacket;
import com.example.professions.network.packet.C2SResetProfessionPacket;
import com.example.professions.network.view.ProfessionTreeSkillView;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProfessionTreeScreen extends Screen {
    private static final int NODE_WIDTH = 90;
    private static final int NODE_HEIGHT = 24;
    private static final int CANVAS_X = 20;
    private static final int CANVAS_Y = 60;
    private static final int DETAILS_WIDTH = 220;
    private static final int SCROLL_STEP = 18;

    private final String professionId;
    private final String professionNameKey;
    private final String professionDescriptionKey;
    private final int skillPoints;
    private final boolean resetEnabled;
    private final List<ProfessionTreeSkillView> skills;
    private final Map<String, ProfessionTreeSkillView> skillById = new HashMap<String, ProfessionTreeSkillView>();

    private String selectedSkillId;
    private Button actionButton;
    private Button resetButton;

    private int panX;
    private int panY;
    private boolean dragging;
    private double lastDragX;
    private double lastDragY;

    public ProfessionTreeScreen(String professionId,
                                String professionNameKey,
                                String professionDescriptionKey,
                                int skillPoints,
                                boolean resetEnabled,
                                List<ProfessionTreeSkillView> skills) {
        super(Component.literal(professionNameKey));
        this.professionId = professionId;
        this.professionNameKey = professionNameKey;
        this.professionDescriptionKey = professionDescriptionKey;
        this.skillPoints = skillPoints;
        this.resetEnabled = resetEnabled;
        this.skills = new ArrayList<ProfessionTreeSkillView>(skills);

        for (ProfessionTreeSkillView skill : this.skills) {
            this.skillById.put(skill.getId(), skill);
        }

        if (!this.skills.isEmpty()) {
            this.selectedSkillId = this.skills.get(0).getId();
        }
    }

    @Override
    protected void init() {
        this.actionButton = this.addRenderableWidget(Button.builder(
                Component.translatable("screen.professions.tree.open_skill"),
                btn -> onActionPressed()
        ).bounds(this.width - DETAILS_WIDTH + 10, this.height - 60, DETAILS_WIDTH - 20, 20).build());

        this.resetButton = this.addRenderableWidget(Button.builder(
                Component.translatable("screen.professions.tree.reset_profession"),
                btn -> ModNetwork.sendToServer(new C2SResetProfessionPacket(this.professionId))
        ).bounds(this.width - DETAILS_WIDTH + 10, this.height - 35, DETAILS_WIDTH - 20, 20).build());

        this.resetButton.visible = this.resetEnabled;
        this.resetButton.active = this.resetEnabled;

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.professions.common.refresh"),
                btn -> ModNetwork.sendToServer(new C2SOpenProfessionScreenRequestPacket())
        ).bounds(100, this.height - 35, 80, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.professions.common.close"),
                btn -> this.onClose()
        ).bounds(10, this.height - 35, 80, 20).build());

        updateActionButton();
    }

    private void onActionPressed() {
        ProfessionTreeSkillView selected = getSelectedSkill();
        if (selected == null || selected.isUnlocked() || !selected.isUnlockable()) {
            return;
        }

        if ("ACTION".equals(selected.getUnlockType())) {
            ModNetwork.sendToServer(new C2SClaimActionSkillPacket(this.professionId, selected.getId()));
        } else if ("POINTS".equals(selected.getUnlockType())) {
            ModNetwork.sendToServer(new C2SBuySkillPacket(this.professionId, selected.getId()));
        }
    }

    private void updateActionButton() {
        ProfessionTreeSkillView selected = getSelectedSkill();
        if (this.actionButton == null) {
            return;
        }

        if (selected == null || selected.isUnlocked() || !selected.isUnlockable()) {
            this.actionButton.visible = false;
            this.actionButton.active = false;
            return;
        }

        this.actionButton.visible = true;
        this.actionButton.active = true;

        if ("ACTION".equals(selected.getUnlockType())) {
            this.actionButton.setMessage(Component.translatable("screen.professions.tree.open_skill"));
        } else if ("POINTS".equals(selected.getUnlockType())) {
            this.actionButton.setMessage(Component.translatable("screen.professions.tree.buy_for_points", selected.getPointCost()));
        } else {
            this.actionButton.visible = false;
            this.actionButton.active = false;
        }
    }

    private ProfessionTreeSkillView getSelectedSkill() {
        if (this.selectedSkillId == null) {
            return null;
        }
        return this.skillById.get(this.selectedSkillId);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        ProfessionTreeSkillView clicked = getSkillAt((int) mouseX, (int) mouseY);
        if (clicked != null) {
            this.selectedSkillId = clicked.getId();
            updateActionButton();
            return true;
        }

        if (button == 0 && isInsideCanvas(mouseX, mouseY)) {
            this.dragging = true;
            this.lastDragX = mouseX;
            this.lastDragY = mouseY;
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.dragging && button == 0) {
            this.panX += (int) (mouseX - this.lastDragX);
            this.panY += (int) (mouseY - this.lastDragY);
            this.lastDragX = mouseX;
            this.lastDragY = mouseY;
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!isInsideCanvas(mouseX, mouseY)) {
            return super.mouseScrolled(mouseX, mouseY, delta);
        }

        if (hasShiftDown()) {
            this.panX += (int) (delta * SCROLL_STEP);
        } else {
            this.panY += (int) (delta * SCROLL_STEP);
        }
        return true;
    }

    private boolean isInsideCanvas(double mouseX, double mouseY) {
        return mouseX >= 0
                && mouseX < this.width - DETAILS_WIDTH
                && mouseY >= 48
                && mouseY < this.height - 42;
    }

    private ProfessionTreeSkillView getSkillAt(int mouseX, int mouseY) {
        for (ProfessionTreeSkillView skill : this.skills) {
            int x = CANVAS_X + this.panX + skill.getX();
            int y = CANVAS_Y + this.panY + skill.getY();

            if (mouseX >= x && mouseX <= x + NODE_WIDTH && mouseY >= y && mouseY <= y + NODE_HEIGHT) {
                return skill;
            }
        }
        return null;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.drawString(this.font, Component.literal(this.professionNameKey), 10, 10, 0xFFFFFF);
        guiGraphics.drawString(this.font, Component.translatable("screen.professions.tree.skill_points", this.skillPoints), 10, 24, 0xFFE082);

        if (!this.professionDescriptionKey.isEmpty()) {
            List<FormattedCharSequence> professionDescription = this.font.split(Component.literal(this.professionDescriptionKey), this.width - DETAILS_WIDTH - 20);
            int y = 36;
            for (FormattedCharSequence line : professionDescription) {
                guiGraphics.drawString(this.font, line, 10, y, 0xAAAAAA);
                y += 10;
                if (y > 48) {
                    break;
                }
            }
        }

        guiGraphics.drawString(this.font, Component.translatable("screen.professions.tree.drag_hint"), 190, this.height - 30, 0xAAAAAA);

        renderConnections(guiGraphics);
        renderNodes(guiGraphics, mouseX, mouseY);
        renderDetailsPanel(guiGraphics, mouseX, mouseY);
    }

    private void renderConnections(GuiGraphics guiGraphics) {
        for (ProfessionTreeSkillView skill : this.skills) {
            int x2 = CANVAS_X + this.panX + skill.getX();
            int y2 = CANVAS_Y + this.panY + skill.getY();

            for (String parentId : skill.getParents()) {
                ProfessionTreeSkillView parent = this.skillById.get(parentId);
                if (parent == null) {
                    continue;
                }

                int x1 = CANVAS_X + this.panX + parent.getX() + NODE_WIDTH;
                int y1 = CANVAS_Y + this.panY + parent.getY() + NODE_HEIGHT / 2;
                int midX = x1 + 8;
                int targetY = y2 + NODE_HEIGHT / 2;

                int color = parent.isUnlocked() ? 0xFF66BB6A : 0xFF777777;

                guiGraphics.hLine(x1, midX, y1, color);
                guiGraphics.vLine(midX, Math.min(y1, targetY), Math.max(y1, targetY), color);
                guiGraphics.hLine(midX, x2, targetY, color);
            }
        }
    }

    private void renderNodes(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        for (ProfessionTreeSkillView skill : this.skills) {
            int x = CANVAS_X + this.panX + skill.getX();
            int y = CANVAS_Y + this.panY + skill.getY();
            int fillColor = getNodeFillColor(skill);
            int borderColor = 0xFF202020;

            guiGraphics.fill(x - 1, y - 1, x + NODE_WIDTH + 1, y + NODE_HEIGHT + 1, borderColor);
            guiGraphics.fill(x, y, x + NODE_WIDTH, y + NODE_HEIGHT, fillColor);

            if (skill.getId().equals(this.selectedSkillId)) {
                guiGraphics.fill(x - 2, y - 2, x + NODE_WIDTH + 2, y - 1, 0xFFFFFFFF);
                guiGraphics.fill(x - 2, y + NODE_HEIGHT + 1, x + NODE_WIDTH + 2, y + NODE_HEIGHT + 2, 0xFFFFFFFF);
                guiGraphics.fill(x - 2, y - 2, x - 1, y + NODE_HEIGHT + 2, 0xFFFFFFFF);
                guiGraphics.fill(x + NODE_WIDTH + 1, y - 2, x + NODE_WIDTH + 2, y + NODE_HEIGHT + 2, 0xFFFFFFFF);
            }

            ItemStack iconStack = IconRenderHelper.resolveStack(skill.getIconType(), skill.getIcon());
            guiGraphics.renderItem(iconStack, x + 4, y + 4);

            String label = skill.getNameKey();
            int textX = x + 24;
            if (this.font.width(label) > NODE_WIDTH - 28) {
                while (label.length() > 3 && this.font.width(label + "...") > NODE_WIDTH - 28) {
                    label = label.substring(0, label.length() - 1);
                }
                label = label + "...";
            }

            guiGraphics.drawString(this.font, label, textX, y + 8, 0xFFFFFF);

            if (mouseX >= x && mouseX <= x + NODE_WIDTH && mouseY >= y && mouseY <= y + NODE_HEIGHT) {
                List<Component> tooltip = buildNodeTooltip(skill);
                guiGraphics.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
            }
        }
    }

    private void renderDetailsPanel(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int x = this.width - DETAILS_WIDTH;
        int y = 0;

        guiGraphics.fill(x, y, this.width, this.height, 0xAA000000);

        ProfessionTreeSkillView selected = getSelectedSkill();
        if (selected == null) {
            guiGraphics.drawString(this.font, Component.translatable("screen.professions.tree.no_skill_selected"), x + 8, 10, 0xFFFFFF);
            return;
        }

        int drawY = 10;
        ItemStack iconStack = IconRenderHelper.resolveStack(selected.getIconType(), selected.getIcon());
        guiGraphics.renderItem(iconStack, x + 8, drawY);
        guiGraphics.drawString(this.font, Component.literal(selected.getNameKey()), x + 28, drawY + 4, 0xFFFFFF);
        drawY += 24;

        guiGraphics.drawString(this.font, getTypeComponent(selected.getUnlockType()), x + 8, drawY, 0xAAAAAA);
        drawY += 12;

        guiGraphics.drawString(this.font, getStatusComponent(selected), x + 8, drawY, 0xAAAAAA);
        drawY += 16;

        List<FormattedCharSequence> descriptionLines = this.font.split(Component.literal(selected.getDescriptionKey()), DETAILS_WIDTH - 16);
        for (FormattedCharSequence line : descriptionLines) {
            guiGraphics.drawString(this.font, line, x + 8, drawY, 0xFFFFFF);
            drawY += 10;
        }

        drawY += 8;
        guiGraphics.drawString(this.font, Component.translatable("screen.professions.tree.requirements"), x + 8, drawY, 0xFFE082);
        drawY += 12;

        for (String line : selected.getRequirementLines()) {
            List<FormattedCharSequence> wrapped = this.font.split(Component.literal(line), DETAILS_WIDTH - 16);
            for (FormattedCharSequence wrappedLine : wrapped) {
                guiGraphics.drawString(this.font, wrappedLine, x + 8, drawY, 0xDDDDDD);
                drawY += 10;
            }
        }
    }

    private List<Component> buildNodeTooltip(ProfessionTreeSkillView skill) {
        List<Component> tooltip = new ArrayList<Component>();
        tooltip.add(Component.literal(skill.getNameKey()));
        if (!skill.getDescriptionKey().isEmpty()) {
            tooltip.add(Component.literal(skill.getDescriptionKey()));
        }
        tooltip.add(getTypeComponent(skill.getUnlockType()));
        tooltip.add(getStatusComponent(skill));

        for (String line : skill.getRequirementLines()) {
            tooltip.add(Component.literal(line));
        }

        return tooltip;
    }

    private Component getTypeComponent(String unlockType) {
        if ("ACTION".equals(unlockType)) {
            return Component.translatable("screen.professions.tree.type.action");
        }
        if ("POINTS".equals(unlockType)) {
            return Component.translatable("screen.professions.tree.type.points");
        }
        if ("ADMIN".equals(unlockType)) {
            return Component.translatable("screen.professions.tree.type.admin");
        }
        return Component.literal(unlockType);
    }

    private Component getStatusComponent(ProfessionTreeSkillView skill) {
        if (skill.isUnlocked()) {
            return Component.translatable("screen.professions.tree.status.unlocked");
        }
        if (skill.isUnlockable()) {
            return Component.translatable("screen.professions.tree.status.available");
        }
        return Component.translatable("screen.professions.tree.status.locked");
    }

    private int getNodeFillColor(ProfessionTreeSkillView skill) {
        if (skill.isUnlocked()) {
            return 0xFF2E7D32;
        }

        if (skill.isUnlockable()) {
            return 0xFFB28704;
        }

        return 0xFF555555;
    }
}