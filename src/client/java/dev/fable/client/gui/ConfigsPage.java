/*
 * Fable Client — Configs page (ClickGUI page 2). The reference UI the owner
 * pointed at (named setups as image cards, "In use" badge, Save / Save as new
 * / Undo, Import, New config) rebuilt on our real multi-profile store —
 * see ConfigProfiles. Nothing here touches the network; import/export are
 * plain files under config/.
 */
package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.toast.Toast;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.ConfigProfiles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

public final class ConfigsPage {
    private static final Identifier[] CARD_ART = {
            Identifier.fromNamespaceAndPath("fable", "textures/gui/config_cards/nebula.png"),
            Identifier.fromNamespaceAndPath("fable", "textures/gui/config_cards/planet.png"),
            Identifier.fromNamespaceAndPath("fable", "textures/gui/config_cards/aurora.png"),
            Identifier.fromNamespaceAndPath("fable", "textures/gui/config_cards/pharmacy.png"),
    };
    private static final int TEX_W = 384;
    private static final int TEX_H = 258;
    private static final int CARD_H = 116;
    private static final int CARD_IMG_H = 66;
    private static final int GAP = 10;

    private double scrollOffset;
    private double scrollTarget;
    private boolean naming;
    private String nameInput = "";
    private long caretNanos;
    private String deleteArmedFor;
    private long deleteArmedUntil;
    // Layout rects (recomputed every render).
    private int[] btnImport, btnNew;
    private int[] btnUndo, btnSaveAsNew, btnSave;
    private final List<CardRect> cards = new ArrayList<CardRect>();
    private int[] emptyCreateRect;
    private int[] namingCreateRect;
    private int gridTop, gridBottom;

    private static final class CardRect {
        final String name;
        final int x, y, w, h;
        final int exportX, deleteX, cornerY;
        CardRect(String name, int x, int y, int w, int h) {
            this.name = name; this.x = x; this.y = y; this.w = w; this.h = h;
            this.exportX = x + w - 40;
            this.deleteX = x + w - 21;
            this.cornerY = y + 6;
        }
    }

    // =============================================================== render

    public void render(GuiGraphics ctx, int sw, int sh, double alpha, int mouseX, int mouseY, String searchQuery) {
        if (this.deleteArmedFor != null && System.currentTimeMillis() > this.deleteArmedUntil) {
            this.deleteArmedFor = null;
        }
        int top = 46;
        double a = alpha;
        this.cards.clear();

        // --- Header: title + subtitle, right-aligned Import / New config buttons
        int titleW = (int) (FableClient.MC.font.width("CONFIGS") * 1.55f);
        UiKit.textScaled(ctx, "CONFIGS", 16 + titleW / 2, top, 1.55f, ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
        ctx.drawString(FableClient.MC.font, "Save your setups and switch between them — stored on this machine",
                16, top + 22, ColorUtil.withAlpha(ClickGui.DIM, alpha), false);

        int btnH = 17;
        int btnWNew = 96, btnWImport = 60;
        int btnNewX = sw - 16 - btnWNew;
        int btnImportX = btnNewX - 8 - btnWImport;
        this.btnNew = new int[] { btnNewX, top, btnWNew, btnH };
        this.btnImport = new int[] { btnImportX, top, btnWImport, btnH };
        this.drawButton(ctx, this.btnImport, "IMPORT", false, mouseX, mouseY, alpha, false);
        this.drawButton(ctx, this.btnNew, "+ NEW CONFIG", true, mouseX, mouseY, alpha, false);

        // --- Current setup bar (or the naming row while creating)
        int barY = top + 36;
        int barH = 46;
        if (this.naming) {
            this.renderNamingRow(ctx, 16, barY, sw - 32, barH, a, mouseX, mouseY);
        } else {
            this.renderCurrentBar(ctx, 16, barY, sw - 32, barH, a, mouseX, mouseY);
        }

        // --- Card grid
        List<ConfigProfiles.Profile> profiles = ConfigProfiles.list();
        String active = ConfigProfiles.getActive();
        String q = searchQuery == null ? "" : searchQuery.trim().toLowerCase(java.util.Locale.ROOT);
        List<ConfigProfiles.Profile> visible = new ArrayList<ConfigProfiles.Profile>();
        for (ConfigProfiles.Profile p : profiles) {
            if (q.isEmpty() || p.name.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                visible.add(p);
            }
        }

        int gridY = barY + barH + 10;
        this.gridTop = gridY;
        this.gridBottom = sh - 18;
        if (visible.isEmpty()) {
            this.renderEmptyState(ctx, 16, gridY, sw - 32, this.gridBottom - gridY, a, q.isEmpty(), mouseX, mouseY);
            this.scrollOffset = 0;
            this.scrollTarget = 0;
            return;
        }

        int availW = sw - 32;
        int cols = Math.max(1, availW / 158);
        int cardW = (availW - (cols - 1) * GAP) / cols;
        int rows = (visible.size() + cols - 1) / cols;
        int contentH = rows * CARD_H + (rows - 1) * GAP;
        int areaH = this.gridBottom - gridY;
        int maxScroll = Math.max(0, contentH - areaH);
        this.scrollTarget = Math.max(0, Math.min(this.scrollTarget, maxScroll));
        this.scrollOffset += (this.scrollTarget - this.scrollOffset) * 0.25;
        if (Math.abs(this.scrollTarget - this.scrollOffset) < 0.4) {
            this.scrollOffset = this.scrollTarget;
        }

        ctx.enableScissor(16, gridY, sw - 16, this.gridBottom);
        try {
            int startY = gridY - (int) Math.round(this.scrollOffset);
            for (int i = 0; i < visible.size(); i++) {
                int col = i % cols;
                int row = i / cols;
                int ix = 16 + col * (cardW + GAP);
                int iy = startY + row * (CARD_H + GAP);
                if (iy + CARD_H < gridY - 2 || iy > this.gridBottom + 2) {
                    continue;
                }
                this.renderCard(ctx, visible.get(i), active, ix, iy, cardW, a, mouseX, mouseY);
            }
        } finally {
            ctx.disableScissor();
        }
        // Scrollbar (when needed).
        if (maxScroll > 0) {
            int trackX = sw - 8;
            int trackH = areaH;
            ClickGui.fillRoundedRect(ctx, trackX, gridY, 3, trackH, 1, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.4));
            double frac = this.scrollOffset / (double) maxScroll;
            int thumbH = Math.max(22, (int) (trackH * ((double) areaH / (double) contentH)));
            int thumbY = gridY + (int) ((trackH - thumbH) * frac);
            ClickGui.fillRoundedRect(ctx, trackX, thumbY, 3, thumbH, 1, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.8));
        }
    }

    private void renderCurrentBar(GuiGraphics ctx, int x, int y, int w, int h, double alpha, int mouseX, int mouseY) {
        ClickGui.fillRoundedRect(ctx, x, y, w, h, 12, ColorUtil.withAlpha(ClickGui.PANEL, alpha * 0.94));
        ClickGui.strokeRoundedRect(ctx, x, y, w, h, 12, ColorUtil.withAlpha(ClickGui.LINE, alpha));
        int thumb = h - 12;
        // Thumbnail: the pharmacy art doubles as the "current setup" slot.
        ctx.enableScissor(x + 6, y + 6, x + 6 + thumb, y + 6 + thumb);
        try {
            UiKit.drawStretch(ctx, CARD_ART[3], x + 6, y + 6, thumb, thumb, TEX_W, TEX_H);
        } finally {
            ctx.disableScissor();
        }
        ClickGui.strokeRoundedRect(ctx, x + 6, y + 6, thumb, thumb, 6, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.7));

        String active = ConfigProfiles.getActive();
        int dirty = ConfigProfiles.dirtyCount();
        int textX = x + 6 + thumb + 10;
        String name = active == null ? "Custom setup" : active;
        ctx.drawString(FableClient.MC.font, UiKit.ellipsize(name, w / 3), textX, y + 8,
                ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
        String sub;
        int subColor;
        if (active == null) {
            sub = "Not saved to any config yet — Save as new to keep it";
            subColor = ClickGui.DIM;
        } else if (dirty == 0) {
            sub = "In use · everything saved";
            subColor = ClickGui.MUTED;
        } else {
            sub = "In use · " + dirty + " change" + (dirty == 1 ? "" : "s") + " not saved";
            subColor = ClickGui.CREAM;
        }
        // Status dot.
        int dotColor = active == null ? ClickGui.DIM : (dirty == 0 ? 0xFF7BD88F : ClickGui.CREAM);
        ctx.fill(textX, y + 26, textX + 6, y + 32, ColorUtil.withAlpha(dotColor, alpha));
        ctx.drawString(FableClient.MC.font, sub, textX + 10, y + 25,
                ColorUtil.withAlpha(subColor, alpha), false);

        // Right-side buttons: Undo / Save as new / Save
        int bh = 17;
        int by = y + (h - bh) / 2;
        int btnSaveW = 48, btnSaveAsNewW = 74, btnUndoW = 46;
        int gap = 6;
        int undoX = x + w - 10 - btnSaveW - gap - btnSaveAsNewW - gap - btnUndoW;
        int saveAsNewX = undoX + btnUndoW + gap;
        int saveX = saveAsNewX + btnSaveAsNewW + gap;
        this.btnUndo = new int[] { undoX, by, btnUndoW, bh };
        this.btnSaveAsNew = new int[] { saveAsNewX, by, btnSaveAsNewW, bh };
        this.btnSave = new int[] { saveX, by, btnSaveW, bh };
        boolean undoEnabled = active != null && dirty > 0;
        this.drawButton(ctx, this.btnUndo, "UNDO", false, mouseX, mouseY, alpha, !undoEnabled);
        this.drawButton(ctx, this.btnSaveAsNew, "SAVE AS NEW", false, mouseX, mouseY, alpha, false);
        this.drawButton(ctx, this.btnSave, "SAVE", true, mouseX, mouseY, alpha, false);
    }

    private void renderNamingRow(GuiGraphics ctx, int x, int y, int w, int h, double alpha, int mouseX, int mouseY) {
        ClickGui.fillRoundedRect(ctx, x, y, w, h, 12, ColorUtil.withAlpha(ClickGui.PANEL, alpha * 0.97));
        ClickGui.strokeRoundedRect(ctx, x, y, w, h, 12, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.55));
        ctx.drawString(FableClient.MC.font, "NEW CONFIG", x + 12, y + 6,
                ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
        int boxX = x + 12;
        int boxY = y + 16;
        int boxW = (int) (w * 0.42);
        int boxH = 18;
        ClickGui.fillRoundedRect(ctx, boxX, boxY, boxW, boxH, 6, ColorUtil.withAlpha(ClickGui.BG, alpha));
        ClickGui.strokeRoundedRect(ctx, boxX, boxY, boxW, boxH, 6, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.5));
        String display = this.nameInput;
        int tw = FableClient.MC.font.width(display);
        int textX = boxX + 7;
        ctx.drawString(FableClient.MC.font, display, textX, boxY + 5,
                ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
        // Blinking caret.
        if ((System.nanoTime() - this.caretNanos) % 1000000000L < 500000000L) {
            ctx.fill(textX + tw + 1, boxY + 4, textX + tw + 2, boxY + boxH - 4, ColorUtil.withAlpha(ClickGui.CREAM, alpha));
        }
        // Create button.
        int btnW = 64;
        int btnX = boxX + boxW + 8;
        this.namingCreateRect = new int[] { btnX, boxY, btnW, boxH };
        this.drawButton(ctx, this.namingCreateRect, "CREATE", true, mouseX, mouseY, alpha, this.nameInput.trim().isEmpty());
        ctx.drawString(FableClient.MC.font, "Enter to save · Esc to cancel",
                btnX + btnW + 10, boxY + 5, ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
    }

    private void renderEmptyState(GuiGraphics ctx, int x, int y, int w, int h, double alpha, boolean trulyEmpty,
                                  int mouseX, int mouseY) {
        int cx = x + w / 2;
        int cy = y + h / 2 - 30;
        UiKit.drawEmblem(ctx, cx, cy, 26, ClickGui.CREAM, alpha * 0.8);
        String title = trulyEmpty ? "No configs yet" : "No configs match that search";
        UiKit.textScaled(ctx, title, cx, cy + 36, 1.25f, ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
        String sub = trulyEmpty
                ? "Your current setup can be your first config"
                : "Try a different name";
        int sw = FableClient.MC.font.width(sub);
        ctx.drawString(FableClient.MC.font, sub, cx - sw / 2, cy + 52,
                ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
        if (trulyEmpty) {
            int btnW = 176;
            int btnH = 18;
            int btnX = cx - btnW / 2;
            int btnY = cy + 68;
            this.emptyCreateRect = new int[] { btnX, btnY, btnW, btnH };
            this.drawButton(ctx, this.emptyCreateRect, "CREATE FROM CURRENT", true, mouseX, mouseY, alpha, false);
        } else {
            this.emptyCreateRect = null;
        }
    }

    private void renderCard(GuiGraphics ctx, ConfigProfiles.Profile profile, String active,
                            int ix, int iy, int cardW, double alpha, int mouseX, int mouseY) {
        boolean isActive = active != null && active.equalsIgnoreCase(profile.name);
        boolean hovered = mouseX >= ix && mouseX <= ix + cardW && mouseY >= iy && mouseY <= iy + CARD_H;
        boolean confirm = this.deleteArmedFor != null && this.deleteArmedFor.equalsIgnoreCase(profile.name);

        // Base panel + image.
        ClickGui.fillRoundedRect(ctx, ix, iy, cardW, CARD_H, 12, ColorUtil.withAlpha(ClickGui.PANEL, alpha * 0.94));
        ctx.enableScissor(ix, iy, ix + cardW, iy + CARD_IMG_H);
        try {
            Identifier art = CARD_ART[Math.floorMod(profile.name.hashCode(), CARD_ART.length)];
            UiKit.drawCover(ctx, art, ix, iy, cardW, CARD_IMG_H, TEX_W, TEX_H);
        } finally {
            ctx.disableScissor();
        }
        // Darken the image a touch so the badge/button pops.
        ctx.fill(ix, iy, ix + cardW, iy + CARD_IMG_H, ColorUtil.withAlpha(0xFF05070C, alpha * 0.25));

        // Border: accent when in use, hover-brightened line otherwise.
        int border = isActive
                ? ClickGui.CREAM
                : UiKit.lerpColor(ClickGui.LINE, ClickGui.CREAM, hovered ? 0.45 : 0.0);
        ClickGui.strokeRoundedRect(ctx, ix, iy, cardW, CARD_H, 12, ColorUtil.withAlpha(border, alpha * (isActive ? 0.95 : 1.0)));

        // "IN USE" pill (top-left).
        if (isActive) {
            String pill = "IN USE";
            int pw = FableClient.MC.font.width(pill) + 10;
            ClickGui.fillRoundedRect(ctx, ix + 6, iy + 6, pw, 12, 6, ColorUtil.withAlpha(ClickGui.CREAM, alpha));
            ctx.drawString(FableClient.MC.font, pill, ix + 11, iy + 8,
                    ColorUtil.withAlpha(ClickGui.BG, alpha), false);
        }

        // Hover corner buttons: export / delete.
        int cornerSize = 15;
        if (hovered && !confirm) {
            int exportX = ix + cardW - 40;
            int deleteX = ix + cardW - 21;
            int cy = iy + 6;
            this.drawCornerButton(ctx, exportX, cy, cornerSize, "\u25b2", mouseX, mouseY, alpha); // export (up arrow)
            this.drawCornerButton(ctx, deleteX, cy, cornerSize, "\u00d7", mouseX, mouseY, alpha);  // delete (×)
        }
        this.cards.add(new CardRect(profile.name, ix, iy, cardW, CARD_H));

        // Body: name + sub.
        String name = UiKit.ellipsize(profile.name, cardW - 16);
        ctx.drawString(FableClient.MC.font, name, ix + 8, iy + CARD_IMG_H + 5,
                ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
        String sub = profile.enabledModules + " modules · saved " + UiKit.fmtAgo(profile.modifiedMs);
        ctx.drawString(FableClient.MC.font, UiKit.ellipsize(sub, cardW - 16), ix + 8, iy + CARD_IMG_H + 18,
                ColorUtil.withAlpha(ClickGui.DIM, alpha), false);

        // Delete confirmation overlay.
        if (confirm) {
            ClickGui.fillRoundedRect(ctx, ix, iy, cardW, CARD_H, 12, ColorUtil.withAlpha(0xFF3A1410, alpha * 0.88));
            String line1 = "Delete '" + UiKit.ellipsize(profile.name, cardW - 30) + "'?";
            int l1w = FableClient.MC.font.width(line1);
            ctx.drawString(FableClient.MC.font, line1, ix + (cardW - l1w) / 2, iy + CARD_H / 2 - 12,
                    ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
            String line2 = "click again to confirm";
            int l2w = FableClient.MC.font.width(line2);
            ctx.drawString(FableClient.MC.font, line2, ix + (cardW - l2w) / 2, iy + CARD_H / 2 + 2,
                    ColorUtil.withAlpha(0xFFE0A49B, alpha), false);
        }
    }

    private void drawButton(GuiGraphics ctx, int[] rect, String label, boolean filled,
                            int mouseX, int mouseY, double alpha, boolean disabled) {
        int x = rect[0], y = rect[1], w = rect[2], h = rect[3];
        boolean hovered = !disabled && mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg;
        int fg;
        if (disabled) {
            bg = ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.3);
            fg = ColorUtil.withAlpha(ClickGui.DIM, alpha);
        } else if (filled) {
            bg = hovered ? UiKit.lerpColor(ClickGui.CREAM, 0xFFFFFFFF, 0.25) : ClickGui.CREAM;
            fg = ClickGui.BG;
            bg = ColorUtil.withAlpha(bg, alpha);
        } else {
            bg = ColorUtil.withAlpha(ClickGui.CREAM, alpha * (hovered ? 0.16 : 0.0));
            fg = ColorUtil.withAlpha(ClickGui.TEXT, alpha);
        }
        if (disabled || filled) {
            ClickGui.fillRoundedRect(ctx, x, y, w, h, h / 2, bg);
        } else if (hovered) {
            ClickGui.fillRoundedRect(ctx, x, y, w, h, h / 2, bg);
        }
        ClickGui.strokeRoundedRect(ctx, x, y, w, h, h / 2,
                ColorUtil.withAlpha(filled && !disabled ? ClickGui.CREAM : ClickGui.LINE, alpha * (filled && !disabled ? 0.0 : 1.0)));
        int tw = FableClient.MC.font.width(label);
        ctx.drawString(FableClient.MC.font, label, x + (w - tw) / 2, y + (h - 8) / 2, fg, false);
    }

    private void drawCornerButton(GuiGraphics ctx, int x, int y, int size, String glyph,
                                  int mouseX, int mouseY, double alpha) {
        boolean hovered = mouseX >= x && mouseX <= x + size && mouseY >= y && mouseY <= y + size;
        ClickGui.fillRoundedRect(ctx, x, y, size, size, 4,
                ColorUtil.withAlpha(0xFF05070C, alpha * (hovered ? 0.88 : 0.6)));
        ClickGui.strokeRoundedRect(ctx, x, y, size, size, 4, ColorUtil.withAlpha(ClickGui.LINE, alpha));
        int tw = FableClient.MC.font.width(glyph);
        ctx.drawString(FableClient.MC.font, glyph, x + (size - tw) / 2, y + 3,
                ColorUtil.withAlpha(hovered ? ClickGui.CREAM : ClickGui.TEXT, alpha), false);
    }

    // =============================================================== input

    /** Called when the ClickGUI screen opens — drop any in-progress input state. */
    public void resetView() {
        this.naming = false;
        this.nameInput = "";
        this.deleteArmedFor = null;
        this.scrollOffset = 0;
        this.scrollTarget = 0;
    }

        public boolean isNaming() {
        return this.naming;
    }

    /** Left click routing. Returns true if consumed. */
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        int mx = (int) mouseX, my = (int) mouseY;
        // Naming mode: only the CREATE button and cancel-by-click-outside matter.
        if (this.naming) {
            if (this.namingCreateRect != null && inRect(mx, my, this.namingCreateRect)) {
                this.submitNaming();
                return true;
            }
            return true; // swallow other clicks while naming
        }
        if (this.btnNew != null && inRect(mx, my, this.btnNew)) {
            this.startNaming();
            return true;
        }
        if (this.btnImport != null && inRect(mx, my, this.btnImport)) {
            this.toast(ConfigProfiles.importFromFile());
            return true;
        }
        if (this.emptyCreateRect != null && inRect(mx, my, this.emptyCreateRect)) {
            this.startNaming();
            return true;
        }
        if (this.btnUndo != null && inRect(mx, my, this.btnUndo)) {
            if (ConfigProfiles.getActive() != null && ConfigProfiles.dirtyCount() > 0) {
                this.toast(ConfigProfiles.undoChanges());
            }
            return true;
        }
        if (this.btnSaveAsNew != null && inRect(mx, my, this.btnSaveAsNew)) {
            this.startNaming();
            return true;
        }
        if (this.btnSave != null && inRect(mx, my, this.btnSave)) {
            ConfigProfiles.Result r = ConfigProfiles.saveActive();
            if (r.needsName) {
                this.startNaming();
            } else {
                this.toast(r);
            }
            return true;
        }
        // Cards.
        if (mouseY >= this.gridTop && mouseY <= this.gridBottom) {
            // Corner buttons first (export/delete), then card body.
            for (CardRect card : this.cards) {
                boolean cornerHit = mouseY >= card.cornerY && mouseY <= card.cornerY + 15;
                if (cornerHit && mx >= card.exportX && mx <= card.exportX + 15) {
                    this.toast(ConfigProfiles.export(card.name));
                    return true;
                }
                if (cornerHit && mx >= card.deleteX && mx <= card.deleteX + 15) {
                    if (this.deleteArmedFor != null && this.deleteArmedFor.equalsIgnoreCase(card.name)) {
                        this.toast(ConfigProfiles.delete(card.name));
                        this.deleteArmedFor = null;
                    } else {
                        this.deleteArmedFor = card.name;
                        this.deleteArmedUntil = System.currentTimeMillis() + 3500L;
                    }
                    return true;
                }
            }
            for (CardRect card : this.cards) {
                if (mx >= card.x && mx <= card.x + card.w && my >= card.y && my <= card.y + card.h) {
                    if (this.deleteArmedFor != null) {
                        this.deleteArmedFor = null; // clicking elsewhere disarms
                        return true;
                    }
                    this.toast(ConfigProfiles.switchTo(card.name));
                    return true;
                }
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (mouseY >= this.gridTop && mouseY <= this.gridBottom) {
            this.scrollTarget -= amount * 28.0;
            return true;
        }
        return false;
    }

    public boolean charTyped(char chr) {
        if (!this.naming || Character.isISOControl(chr)) {
            return false;
        }
        if (this.nameInput.length() < 24) {
            this.nameInput += chr;
        }
        return true;
    }

    public boolean keyPressed(int keyCode) {
        if (!this.naming) {
            return false;
        }
        if (keyCode == 256) { // ESC
            this.naming = false;
            this.nameInput = "";
            return true;
        }
        if (keyCode == 259) { // BACKSPACE
            if (!this.nameInput.isEmpty()) {
                this.nameInput = this.nameInput.substring(0, this.nameInput.length() - 1);
            }
            return true;
        }
        if (keyCode == 257 || keyCode == 335) { // ENTER / KP_ENTER
            this.submitNaming();
            return true;
        }
        return true; // swallow everything else while naming
    }

    private void startNaming() {
        this.naming = true;
        this.nameInput = "";
        this.caretNanos = System.nanoTime();
    }

    private void submitNaming() {
        ConfigProfiles.Result r = ConfigProfiles.saveAs(this.nameInput);
        this.toast(r);
        if (r.ok) {
            this.naming = false;
            this.nameInput = "";
        }
    }

    private void toast(ConfigProfiles.Result r) {
        if (r == null) return;
        if (FableClient.TOASTS != null) {
            FableClient.TOASTS.add(new Toast("Configs", r.message, r.ok ? Toast.Tone.INFO : Toast.Tone.DETECTED));
        }
    }

    private static boolean inRect(int mx, int my, int[] rect) {
        return mx >= rect[0] && mx <= rect[0] + rect[2] && my >= rect[1] && my <= rect[1] + rect[3];
    }
}
