package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.gui.HudEditor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;

public final class HudEditorScreen
extends Screen {
    public HudEditorScreen() {
        super((Component)Component.literal("Fable HUD Editor"));
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
    }

    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (HudEditor.onMouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (HudEditor.onMouseDragged(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (HudEditor.onMouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseReleased(event);
    }

    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        if (keyCode == FableClient.HUD_EDIT_KEY || keyCode == 256) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    public void onClose() {
        if (HudEditor.isEditMode()) {
            HudEditor.toggleEditMode();
        }
        FableClient.MC.setScreen(null);
    }

    public void removed() {
        if (HudEditor.isEditMode()) {
            HudEditor.toggleEditMode();
        }
        super.removed();
    }
}
