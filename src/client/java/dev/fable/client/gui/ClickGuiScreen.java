package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.gui.ClickGui;
import dev.fable.client.render.nanovg.NVGRenderer;
import dev.fable.client.util.SoundManager;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;

public final class ClickGuiScreen
extends Screen {
    private final ClickGui gui;
    private final long createdTime = System.currentTimeMillis();

    public ClickGuiScreen(ClickGui gui) {
        super((Component)Component.literal("Fable Client GUI"));
        this.gui = gui;
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        if (this.gui.checkNvgAvailable()) {
            try {
                NVGRenderer vg = NVGRenderer.get();
                float w = this.width;
                float h = this.height;
                float ratio = (float) FableClient.MC.getWindow().getGuiScale();
                vg.beginFrame(w, h, ratio);
                this.gui.renderNvg(vg, mouseX, mouseY, w, h);
                vg.endFrame();
            }
            catch (Throwable t) {
                FableClient.LOGGER.warn("[NanoVG] renderNvg failed \u2014 falling back to DrawContext", t);
                this.gui.disableNvg();
            }
        }
        this.gui.render(context, mouseX, mouseY, delta);
        if (FableClient.TOASTS != null) {
            FableClient.TOASTS.render(context);
        }
    }

    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean handled = this.gui.onMouseClicked(event.x(), event.y(), event.button());
        if (handled) {
            SoundManager.get().click();
        }
        return handled ? true : super.mouseClicked(event, doubleClick);
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        this.gui.onMouseReleased(event.x(), event.y(), event.button());
        return super.mouseReleased(event);
    }

    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (this.gui.onMouseDragged(event.x(), event.y(), event.button(), deltaX, deltaY)) {
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.gui.onMouseScrolled(mouseX, mouseY, verticalAmount)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int scanCode = event.scancode();
        int modifiers = event.modifiers();
        if (this.gui.isBinding()) {
            this.gui.onKeyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        // Configs naming mode captures the keyboard (typing a new config name).
        if (this.gui.isConfigsNaming()) {
            return this.gui.configsNamingKey(keyCode);
        }
        if (keyCode == FableClient.getGuiKey() && System.currentTimeMillis() - this.createdTime < 250L) {
            return true;
        }
        if (keyCode == FableClient.getGuiKey()) {
            this.gui.requestClose();
            return true;
        }
        if (keyCode == 256) {
            // ESC: close the floating settings panel first (it's the topmost
            // overlay), then clear the search query, then close the GUI.
            if (this.gui.isSettingsOpen()) {
                this.gui.closeSettings();
                return true;
            }
            if (!ClickGui.searchQuery.isEmpty()) {
                ClickGui.searchQuery = "";
                return true;
            }
            this.gui.requestClose();
            return true;
        }
        if (keyCode == 259) {
            return this.gui.onSearchKeyPressed(keyCode);
        }
        if (keyCode == 257 && !ClickGui.searchQuery.isEmpty()) {
            ClickGui.searchQuery = "";
            return true;
        }
        return super.keyPressed(event);
    }

    public boolean charTyped(CharacterEvent event) {
        int modifiers;
        char code = (char)event.codepoint();
        if (this.gui.isConfigsNaming()) {
            return this.gui.configsNamingChar(code);
        }
        if (this.gui.charTyped(code, modifiers = event.modifiers())) {
            return true;
        }
        return super.charTyped(event);
    }

    public void onClose() {
        this.gui.saveOnClose();
        FableClient.MC.setScreen(null);
    }

    public void removed() {
        this.gui.saveOnClose();
        super.removed();
    }
}
