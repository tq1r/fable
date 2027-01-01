/*
 * Fable Client — top-level ClickGUI controller.
 *
 * Pages (top-center segmented nav):
 *   MODULES — the classic category panels (ESP / Visual / World / Render / HUD)
 *   CONFIGS — named config profiles (image cards, save/switch/import/export)
 *   PROFILE — lifetime stats: playtime, distance, blocks, attacks + radar
 *
 * Backdrop: generated nebula + twinkling starfield (procedural in the NVG path),
 * so the GUI feels like a proper client, not a panel wall.
 *
 * Right-clicking a module still opens the floating {@link SettingsPanel}.
 */
package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.render.NvgDrawable;
import dev.fable.client.render.nanovg.NVGRenderer;
import dev.fable.client.theme.Theme;
import dev.fable.client.theme.ThemeManager;
import dev.fable.client.util.ColorUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;

public final class ClickGui
implements NvgDrawable {
    private static final long OPEN_MS = 170L;
    // Static fallbacks = the Fable theme (rederived by reloadTheme()).
    public static int BG = 0xFF161310;
    public static int PANEL = 0xFF1E1B17;
    public static int PANEL_2 = 0xFF1E1B17;
    public static int LINE = 0xFF2E2A25;
    public static int LINE_SOFT = 0xFF2E2A25;
    public static int CREAM = 0xFFF2EEE3;
    public static int CREAM_DIM = 0xFFB4AFA2;
    public static int TEXT = 0xFFEAE5DA;
    public static int MUTED = 0xFF9D988C;
    public static int DIM = 0xFF565249;
    public static int GREEN = 0xFFF2EEE3;
    private static final int PANEL_GAP = 6;
    // Total panel height = header + max body. Used to lay out the panel grid.
    private static final int PANEL_H = FablePanel.HEADER_H + FablePanel.MAX_BODY_H;
    private static final int TOP_MARGIN = 50;
    // Gear / settings button (top-right). Toggles HUD edit mode as a
    // placeholder for the upcoming global-settings dropdown.
    private static final int GEAR_SIZE = 20;
    private static final int GEAR_MARGIN = 6;
    private static final String GEAR_GLYPH = "\u2699";
    // Bottom-left info card (compact: ~200x50).
    private static final int INFO_W = 214;
    private static final int INFO_H = 56;
    private static final int INFO_MARGIN = 12;
    public enum Page { MODULES, CONFIGS, PROFILE }
    private static final Identifier NEBULA = Identifier.fromNamespaceAndPath("fable", "textures/gui/nebula_backdrop.png");

    static String searchQuery = "";
    private Page page = Page.MODULES;
    private int[] navRects = null; // [x, y, w, h] x3, recomputed per frame
    private final ConfigsPage configsPage = new ConfigsPage();
    private final ProfilePage profilePage = new ProfilePage();
    private final List<FablePanel> panels = new ArrayList<FablePanel>();
    // Floating settings panel — opened by right-clicking a module. Rendered
    // after the panels so it sits on top; clicks/drags are routed to it first.
    private SettingsPanel settingsPanel = null;
    private FablePanel draggingPanel = null;
    private long openTime;
    private boolean closing;
    private double closeProgress = 1.0;
    private Module bindingModule;
    private boolean nvgTried = false;
    private boolean nvgAvailable = false;
    private JsonObject deferredLoad = null;

    public static void reloadTheme() {
        Theme t = ThemeManager.getActiveTheme();
        BG = t.background;
        PANEL = t.panel;
        PANEL_2 = t.panel;
        LINE = t.border;
        LINE_SOFT = t.border;
        CREAM = t.accent;
        CREAM_DIM = t.accentDark;
        TEXT = t.text;
        MUTED = t.textMuted;
        DIM = t.disabled;
        GREEN = t.enabled;
    }

    public ClickGuiScreen createScreen() {
        this.openTime = System.currentTimeMillis();
        this.closing = false;
        this.closeProgress = 0.0;
        this.bindingModule = null;
        searchQuery = "";
        this.settingsPanel = null;
        this.configsPage.resetView();
        this.ensurePanels();
        return new ClickGuiScreen(this);
    }

    private void ensurePanels() {
        if (!this.panels.isEmpty()) {
            return;
        }
        int sw = FableClient.MC.getWindow().getGuiScaledWidth();
        int sh = FableClient.MC.getWindow().getGuiScaledHeight();
        ArrayList<FablePanel.Kind> kinds = new ArrayList<FablePanel.Kind>();
        ArrayList<Category> categories = new ArrayList<Category>();
        ArrayList<String> titles = new ArrayList<String>();
        categories.add(Category.ESP);
        kinds.add(FablePanel.Kind.STANDARD);
        titles.add("ESP");
        categories.add(Category.VISUAL);
        kinds.add(FablePanel.Kind.STANDARD);
        titles.add("Visual");
        categories.add(Category.WORLD);
        kinds.add(FablePanel.Kind.STANDARD);
        titles.add("World");
        categories.add(Category.RENDER);
        kinds.add(FablePanel.Kind.STANDARD);
        titles.add("Render");
        categories.add(Category.HUD);
        kinds.add(FablePanel.Kind.STANDARD);
        titles.add("HUD");
        int cols = 3;
        int rows = (categories.size() + cols - 1) / cols;
        int totalW = cols * FablePanel.WIDTH + (cols - 1) * PANEL_GAP;
        int totalH = rows * PANEL_H + (rows - 1) * PANEL_GAP;
        int startX = Math.max(10, (sw - totalW) / 2);
        int startY = Math.max(30, (sh - totalH) / 2);
        for (int i = 0; i < categories.size(); ++i) {
            int col = i % cols;
            int row = i / cols;
            double px = startX + col * (FablePanel.WIDTH + PANEL_GAP);
            double py = startY + row * (PANEL_H + PANEL_GAP);
            this.panels.add(new FablePanel((FablePanel.Kind)((Object)kinds.get(i)), (Category)((Object)categories.get(i)), (String)titles.get(i), px, py));
        }
        this.applyDeferredLoad();
    }

    public void requestClose() {
        this.closing = true;
    }

    public boolean isClosing() {
        return this.closing;
    }

    public boolean isBinding() {
        return this.bindingModule != null;
    }

    public void beginBinding(Module module) {
        this.bindingModule = module;
    }

    // -- SettingsPanel -------------------------------------------------------

    /**
     * Open (or re-target) the floating settings panel for the given module.
     * If a panel is already open for a different module, it is replaced.
     * Position: right side of the screen, just below the top bar.
     */
    public void openSettings(Module module) {
        if (module == null) return;
        if (this.settingsPanel != null && this.settingsPanel.getModule() == module) {
            return; // Already open for this module.
        }
        int sw = FableClient.MC.getWindow().getGuiScaledWidth();
        int sh = FableClient.MC.getWindow().getGuiScaledHeight();
        // Default to right side, 16px from the right edge, below the top bar.
        double px = sw - SettingsPanel.WIDTH - 16;
        double py = 50;
        // If an existing panel is open, re-use its position so switching
        // modules feels stable (panel stays put, content swaps).
        if (this.settingsPanel != null) {
            px = this.settingsPanel.getX();
            py = this.settingsPanel.getY();
        }
        // Clamp inside the viewport.
        if (px < 0.0) px = 0.0;
        if (py < 0.0) py = 0.0;
        if (px + (double) SettingsPanel.WIDTH > (double) sw) px = sw - SettingsPanel.WIDTH;
        if (py + (double) SettingsPanel.HEADER_H > (double) sh) py = sh - SettingsPanel.HEADER_H;
        this.settingsPanel = new SettingsPanel(module, px, py);
    }

    public void closeSettings() {
        this.settingsPanel = null;
    }

    public boolean isSettingsOpen() {
        return this.settingsPanel != null;
    }

    // -- Input routing -------------------------------------------------------

    public void onKeyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.bindingModule == null) {
            return;
        }
        if (keyCode == 256) {
            this.bindingModule.setKeybind(-1);
        } else {
            this.bindingModule.setKeybind(keyCode);
        }
        this.bindingModule = null;
        FableClient.CONFIG.scheduleSave();
    }

    public boolean charTyped(char chr, int modifiers) {
        if (this.page == Page.CONFIGS) {
            if (this.configsPage.charTyped(chr)) {
                return true;
            }
            // fall through to search filter (cards filter on the query)
        }
        if (this.page == Page.PROFILE) {
            return false;
        }
        if (Character.isISOControl(chr)) {
            return false;
        }
        if (searchQuery.length() >= 32) {
            return true;
        }
        if (chr == '\n' || chr == '\r') {
            return true;
        }
        searchQuery = searchQuery + chr;
        this.notifySearchChanged();
        return true;
    }

    public boolean onSearchKeyPressed(int keyCode) {
        if (keyCode != 259) {
            return false;
        }
        if (!searchQuery.isEmpty()) {
            searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            this.notifySearchChanged();
        }
        return true;
    }

    private void notifySearchChanged() {
        for (FablePanel p : this.panels) {
            p.onSearchChanged(searchQuery);
        }
    }

    // -- Page switching / config-naming keyboard handoff -----------------------

    private void switchPage(Page target) {
        if (this.page == target) {
            return;
        }
        this.page = target;
        this.configsPage.resetView();
        this.settingsPanel = null;
    }

    public boolean isConfigsNaming() {
        return this.page == Page.CONFIGS && this.configsPage.isNaming();
    }

    public boolean configsNamingChar(char chr) {
        return this.configsPage.charTyped(chr);
    }

    public boolean configsNamingKey(int keyCode) {
        return this.configsPage.keyPressed(keyCode);
    }

    public Page getPage() {
        return this.page;
    }

    public void save(JsonObject json) {
        JsonObject layout = new JsonObject();
        JsonArray arr = new JsonArray();
        for (FablePanel p : this.panels) {
            JsonObject pj = new JsonObject();
            pj.addProperty("title", p.getTitle());
            pj.addProperty("x", (Number)p.getX());
            pj.addProperty("y", (Number)p.getY());
            pj.addProperty("collapsed", Boolean.valueOf(p.isCollapsed()));
            arr.add((JsonElement)pj);
        }
        layout.add("panels", (JsonElement)arr);
        json.add("layout", (JsonElement)layout);
    }

    public void load(JsonObject json) {
        if (json == null) {
            return;
        }
        if (json.has("layout")) {
            this.deferredLoad = json.getAsJsonObject("layout");
        }
    }

    private void applyDeferredLoad() {
        if (this.deferredLoad == null) {
            return;
        }
        if (!this.deferredLoad.has("panels")) {
            this.deferredLoad = null;
            return;
        }
        block0: for (JsonElement el : this.deferredLoad.getAsJsonArray("panels")) {
            JsonObject pj = el.getAsJsonObject();
            String title = pj.get("title").getAsString();
            for (FablePanel p : this.panels) {
                if (!p.getTitle().equals(title)) continue;
                p.setPosition(pj.get("x").getAsDouble(), pj.get("y").getAsDouble());
                if (!pj.has("collapsed")) continue block0;
                p.setCollapsed(pj.get("collapsed").getAsBoolean());
                continue block0;
            }
        }
        this.deferredLoad = null;
    }

    public void saveOnClose() {
        if (FableClient.CONFIG != null) {
            FableClient.CONFIG.scheduleSave();
        }
    }

    @Override
    public void renderNvg(NVGRenderer vg, float mouseX, float mouseY, float uiWidth, float uiHeight) {
        if (vg == null) {
            return;
        }
        double eased = this.currentEased();
        this.drawBackdropNvg(vg, uiWidth, uiHeight, eased);
        if (this.page != Page.MODULES) {
            return; // Configs/Profile render entirely in the DrawContext layer
        }
        for (FablePanel p : this.panels) {
            vg.save();
            float slide = (float)((1.0 - eased) * 8.0);
            vg.translate(0.0f, slide);
            p.renderNvg(vg, eased);
            vg.restore();
        }
    }

    private void drawBackdropCtx(GuiGraphics ctx, int sw, int sh, double eased) {
        UiKit.drawCover(ctx, NEBULA, 0, 0, sw, sh, 800, 447);
        ctx.fill(0, 0, sw, sh, ColorUtil.withAlpha(0xFF05070C, eased * 0.40));
        UiKit.drawStarfield(ctx, sw, sh, System.currentTimeMillis(), 0xFFEDE9DE, eased * 0.85);
        // Darken the top bar zone + very bottom edge for legibility.
        ctx.fill(0, 0, sw, 46, ColorUtil.withAlpha(0xFF05070C, eased * 0.35));
        ctx.fill(0, sh - 24, sw, sh, ColorUtil.withAlpha(0xFF05070C, eased * 0.40));
    }

    private void drawBackdropNvg(NVGRenderer vg, float w, float h, double eased) {
        float a = (float) Math.max(0.0, Math.min(1.0, eased));
        vg.rect(0.0f, 0.0f, w, h, 0.0f, ColorUtil.withAlpha(0xFF05070C, a * 0.88));
        // Procedural nebula wisps (NVG can't sample the texture without an image
        // handle — these glow passes fake the same warm/teal/rose balance).
        vg.glow(-w * 0.10f, -h * 0.18f, w * 0.55f, h * 0.62f, 70.0f, 46.0f, ColorUtil.withAlpha(0xFF8A5A2B, a * 0.34));
        vg.glow(w * 0.60f, h * 0.48f, w * 0.52f, h * 0.58f, 70.0f, 46.0f, ColorUtil.withAlpha(0xFF2B6A6E, a * 0.32));
        vg.glow(w * 0.28f, h * 0.26f, w * 0.42f, h * 0.42f, 70.0f, 60.0f, ColorUtil.withAlpha(0xFF6E2B3A, a * 0.22));
        // Deterministic star field (stable per (i), twinkle via time).
        long t = System.currentTimeMillis();
        java.util.Random rand = new java.util.Random(20261207L);
        for (int i = 0; i < 110; i++) {
            float sx = rand.nextFloat() * w;
            float sy = rand.nextFloat() * heightSafe(h);
            float base = rand.nextFloat() < 0.85f ? 1.0f : 1.8f;
            double tw = 0.45 + 0.55 * Math.sin(t / 640.0 * (0.6 + (i % 7) * 0.23) + i * 1.7);
            vg.circle(sx, sy, base, ColorUtil.withAlpha(0xFFEDE9DE, a * (float) tw * 0.85f));
        }
    }

    private static float heightSafe(float h) { return h; }

    private double currentEased() {
        long now = System.currentTimeMillis();
        double t = Math.min(1.0, (double)(now - this.openTime) / 170.0);
        double eased = ClickGui.easeOut(t);
        if (this.closing) {
            this.closeProgress -= 0.09;
            if (this.closeProgress <= 0.0) {
                this.closeProgress = 0.0;
                FableClient.MC.setScreen(null);
                return 0.0;
            }
            eased = this.closeProgress;
        } else {
            this.closeProgress = eased;
        }
        return eased;
    }

    public void render(GuiGraphics ctx, int mouseX, int mouseY, float partialTicks) {
        int slide;
        int sw = FableClient.MC.getWindow().getGuiScaledWidth();
        int sh = FableClient.MC.getWindow().getGuiScaledHeight();
        double eased = this.currentEased();
        if (eased <= 0.0) {
            return;
        }
        if (!this.nvgAvailable) {
            this.drawBackdropCtx(ctx, sw, sh, eased);
            if (this.page == Page.MODULES) {
                slide = (int)((1.0 - eased) * 8.0);
                for (FablePanel p : this.panels) {
                    int px = (int)p.getX();
                    int py = (int)p.getY() + slide;
                    int ph = p.getHeight();
                    ClickGui.fillRoundedRect(ctx, px, py, FablePanel.WIDTH, ph, 14, ColorUtil.withAlpha(PANEL, eased));
                    if (!p.isCollapsed()) {
                        ctx.fill(px + 1, py + FablePanel.HEADER_H, px + FablePanel.WIDTH - 1, py + FablePanel.HEADER_H + 1, ColorUtil.withAlpha(LINE, eased * 0.5));
                    }
                    ClickGui.strokeRoundedRect(ctx, px, py, FablePanel.WIDTH, ph, 14, ColorUtil.withAlpha(LINE, eased));
                }
            }
        }
        this.renderTopBar(ctx, sw, eased, mouseX, mouseY);
        if (this.page == Page.MODULES) {
            slide = (int)((1.0 - eased) * 8.0);
            for (FablePanel p : this.panels) {
                double origY = p.getY();
                p.setPosition(p.getX(), origY + (double)slide);
                p.render(ctx, eased, mouseX, mouseY, searchQuery);
                p.setPosition(p.getX(), origY);
            }
            this.renderInfoCard(ctx, sw, sh, eased);
        } else if (this.page == Page.CONFIGS) {
            this.configsPage.render(ctx, sw, sh, eased, mouseX, mouseY, searchQuery);
        } else {
            this.profilePage.render(ctx, sw, sh, eased, mouseX, mouseY);
        }
        this.renderFooter(ctx, sw, sh, eased);
        // SettingsPanel renders LAST so it sits on top of every panel.
        if (this.settingsPanel != null && this.page == Page.MODULES) {
            this.settingsPanel.render(ctx, eased, mouseX, mouseY);
        }
    }

    // -- Top bar (logo / search / status / gear) -----------------------------

    private void renderTopBar(GuiGraphics ctx, int sw, double alpha, int mouseX, int mouseY) {
        // Left: tablet emblem + wordmark.
        UiKit.drawEmblem(ctx, 17, 17, 8, CREAM, alpha);
        int tx = 31;
        int ty = 8;
        var matrices = ctx.pose();
        matrices.pushMatrix();
        matrices.translate((float) tx, (float) ty);
        matrices.scale(1.18f, 1.18f);
        ctx.drawString(FableClient.MC.font, "FABLE", 0, 0, ColorUtil.withAlpha(CREAM, alpha), false);
        matrices.popMatrix();
        int ascW = (int) (FableClient.MC.font.width("FABLE") * 1.18f);
        ctx.drawString(FableClient.MC.font, " CLIENT", tx + ascW, ty + 2, ColorUtil.withAlpha(MUTED, alpha), false);

        // Center: segmented page nav (Modules / Configs / Profile).
        this.renderPageNav(ctx, sw, alpha, mouseX, mouseY);

        // Right: search + (wide screens only) FPS/Ping + gear.
        boolean statusVisible = sw >= 920;
        boolean showSearch = sw >= 640 && this.page != Page.PROFILE;
        if (showSearch) {
            this.renderSearchBar(ctx, sw, alpha, statusVisible);
        } else {
            this.searchRect = null;
        }
        this.renderStatusBar(ctx, sw, alpha, mouseX, mouseY, statusVisible);
    }

    private void renderPageNav(GuiGraphics ctx, int sw, double alpha, int mouseX, int mouseY) {
        String[] labels = { "MODULES", "CONFIGS", "PROFILE" };
        int segW = 76;
        int segH = 18;
        int gap = 4;
        int pad = 4;
        int totalW = labels.length * segW + (labels.length - 1) * gap + pad * 2;
        int startX = (sw - totalW) / 2;
        int y = 9;
        ClickGui.fillRoundedRect(ctx, startX, y, totalW, segH + pad * 2, 12, ColorUtil.withAlpha(PANEL, alpha * 0.9));
        ClickGui.strokeRoundedRect(ctx, startX, y, totalW, segH + pad * 2, 12, ColorUtil.withAlpha(LINE, alpha));
        this.navRects = new int[12];
        for (int i = 0; i < labels.length; i++) {
            int sx = startX + pad + i * (segW + gap);
            int sy = y + pad;
            this.navRects[i * 4] = sx;
            this.navRects[i * 4 + 1] = sy;
            this.navRects[i * 4 + 2] = segW;
            this.navRects[i * 4 + 3] = segH;
            boolean active = (i == 0 && this.page == Page.MODULES) || (i == 1 && this.page == Page.CONFIGS) || (i == 2 && this.page == Page.PROFILE);
            boolean hovered = mouseX >= sx && mouseX <= sx + segW && mouseY >= sy && mouseY <= sy + segH;
            if (active) {
                ClickGui.fillRoundedRect(ctx, sx, sy, segW, segH, 8, ColorUtil.withAlpha(CREAM, alpha));
            } else if (hovered) {
                ClickGui.fillRoundedRect(ctx, sx, sy, segW, segH, 8, ColorUtil.withAlpha(CREAM, alpha * 0.14));
            }
            int fg = active ? ClickGui.BG : (hovered ? ClickGui.TEXT : ClickGui.MUTED);
            // Procedural icon (9x9) at left of the label.
            int iconX = sx + 8;
            int iconY = sy + segH / 2;
            this.drawNavIcon(ctx, i, iconX, iconY, ColorUtil.withAlpha(fg, alpha));
            ctx.drawString(FableClient.MC.font, labels[i], iconX + 14, sy + (segH - 8) / 2,
                    ColorUtil.withAlpha(fg, alpha), false);
        }
    }

    private void drawNavIcon(GuiGraphics ctx, int index, int x, int y, int color) {
        // y is the icon center line.
        if (index == 0) {
            // MODULES: 2x2 grid of squares.
            for (int r = 0; r < 2; r++) {
                for (int c = 0; c < 2; c++) {
                    ctx.fill(x + c * 6, y - 5 + r * 6, x + c * 6 + 4, y - 1 + r * 6, color);
                }
            }
        } else if (index == 1) {
            // CONFIGS: floppy save disc — outline + top shutter + bottom slot.
            ClickGui.strokeRoundedRect(ctx, x, y - 6, 12, 12, 2, color);
            ctx.fill(x + 2, y - 6, x + 8, y - 3, color);          // shutter
            ctx.fill(x + 3, y + 1, x + 9, y + 5, color);          // slot
        } else {
            // PROFILE: head + shoulders.
            ctx.fill(x + 2, y - 6, x + 8, y, color); // head (5x6 block, slight round feel via extra rows)
            ctx.fill(x + 1, y - 5, x + 9, y - 1, color);
            ctx.fill(x, y + 2, x + 10, y + 6, color); // shoulders
            ctx.fill(x + 1, y + 1, x + 9, y + 3, color);
        }
    }

    private int gearX(int sw) {
        return sw - GEAR_SIZE - GEAR_MARGIN;
    }

    private int gearY() {
        return GEAR_MARGIN;
    }

    private void renderStatusBar(GuiGraphics ctx, int sw, double alpha, int mouseX, int mouseY, boolean statusVisible) {
        // Format: "FPS: 143 | Ping: 32ms" ending just left of the gear button.
        int gearX = this.gearX(sw);
        int gearY = this.gearY();
        if (statusVisible) {
            String status = this.statusText();
            int statusW = FableClient.MC.font.width(status);
            int statusX = gearX - 12 - statusW;
            int textY = gearY + (GEAR_SIZE - FableClient.MC.font.lineHeight) / 2 + 1;
            ctx.drawString(FableClient.MC.font, status, statusX, textY, ColorUtil.withAlpha(TEXT, alpha), false);
        }

        // Gear button.
        boolean hovered = mouseX >= gearX && mouseX <= gearX + GEAR_SIZE && mouseY >= gearY && mouseY <= gearY + GEAR_SIZE;
        boolean active = HudEditor.isEditMode();
        int bg = active ? ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.35)
                : ColorUtil.withAlpha(hovered ? -15197410 : -921430245, alpha * (hovered ? 1.0 : 0.85));
        ClickGui.fillRoundedRect(ctx, gearX, gearY, GEAR_SIZE, GEAR_SIZE, 4, bg);
        ClickGui.strokeRoundedRect(ctx, gearX, gearY, GEAR_SIZE, GEAR_SIZE, 4, ColorUtil.withAlpha(ClickGui.LINE, alpha));
        int glyphColor = active ? ClickGui.CREAM : (hovered ? ClickGui.TEXT : ClickGui.MUTED);
        int glyphW = FableClient.MC.font.width(GEAR_GLYPH);
        int glyphX = gearX + (GEAR_SIZE - glyphW) / 2;
        int glyphY = gearY + (GEAR_SIZE - 8) / 2 + 1;
        ctx.drawString(FableClient.MC.font, GEAR_GLYPH, glyphX, glyphY, ColorUtil.withAlpha(glyphColor, alpha), false);
    }

    private String currentPingText() {
        try {
            if (FableClient.MC.player == null || FableClient.MC.getConnection() == null) return "--ms";
            PlayerInfo entry = FableClient.MC.getConnection().getPlayerInfo(FableClient.MC.player.getUUID());
            if (entry == null) return "--ms";
            return Math.max(0, entry.getLatency()) + "ms";
        } catch (Throwable t) {
            return "--ms";
        }
    }

    private void renderSearchBar(GuiGraphics ctx, int sw, double alpha, boolean statusVisible) {
        int w = sw >= 900 ? 170 : 150;
        int gearX = this.gearX(sw);
        int rightEdge = statusVisible ? gearX - 12 - FableClient.MC.font.width(this.statusText()) - 14 : gearX - 8;
        int searchX = rightEdge - w;
        int searchY = 15;
        ClickGui.fillRoundedRect(ctx, searchX, searchY, w, 20, 7, ColorUtil.withAlpha(PANEL, alpha * 0.95));
        ClickGui.strokeRoundedRect(ctx, searchX, searchY, w, 20, 7, ColorUtil.withAlpha(LINE, alpha));
        ctx.drawString(FableClient.MC.font, "/", searchX + 9, searchY + 6, ColorUtil.withAlpha(CREAM_DIM, alpha), false);
        String placeholder = this.page == Page.CONFIGS ? "Search configs..." : "Search modules...";
        String query = searchQuery.isEmpty() ? placeholder : searchQuery;
        int qColor = searchQuery.isEmpty() ? MUTED : TEXT;
        String shown = searchQuery.isEmpty() ? query
                : (searchQuery.length() > 26 ? searchQuery.substring(0, 26) + ".." : searchQuery);
        ctx.drawString(FableClient.MC.font, shown, searchX + 21, searchY + 6, ColorUtil.withAlpha(qColor, alpha), false);
        if (!searchQuery.isEmpty()) {
            ctx.drawString(FableClient.MC.font, "\u00d7", searchX + w - 13, searchY + 6, ColorUtil.withAlpha(MUTED, alpha), false);
        }
        this.searchRect = new int[] { searchX, searchY, w, 20 };
    }

    private int[] searchRect = null;

    private String statusText() {
        String fpsVal = FableClient.FPS != null ? String.valueOf(FableClient.FPS.get()) : "--";
        return "FPS: " + fpsVal + " | Ping: " + this.currentPingText();
    }

    // -- Bottom-left info card -----------------------------------------------

    private void renderInfoCard(GuiGraphics ctx, int sw, int sh, double alpha) {
        int x = INFO_MARGIN;
        int y = sh - INFO_H - INFO_MARGIN;
        ClickGui.fillRoundedRect(ctx, x, y, INFO_W, INFO_H, 10, ColorUtil.withAlpha(PANEL, alpha * 0.94));
        ClickGui.strokeRoundedRect(ctx, x, y, INFO_W, INFO_H, 10, ColorUtil.withAlpha(LINE, alpha));
        // Emblem (left).
        int emblemY = y + INFO_H / 2 - 8;
        UiKit.drawEmblem(ctx, x + 17, emblemY + 8, 9, CREAM, alpha);
        int textX = x + 32;
        // Name + version row.
        ctx.drawString(FableClient.MC.font, "FABLE CLIENT", textX, y + 7, ColorUtil.withAlpha(CREAM, alpha), false);
        String ver = "v" + FableClient.VERSION;
        int verW = FableClient.MC.font.width(ver);
        ctx.drawString(FableClient.MC.font, ver, x + INFO_W - verW - 10, y + 7, ColorUtil.withAlpha(MUTED, alpha), false);
        ctx.drawString(FableClient.MC.font, "Zero custom packets.", textX, y + 19, ColorUtil.withAlpha(TEXT, alpha), false);
        ctx.drawString(FableClient.MC.font, "Just what the doctor ordered.", textX, y + 31, ColorUtil.withAlpha(CREAM_DIM, alpha), false);
        ctx.drawString(FableClient.MC.font, "RSHIFT close \u00b7 F8 edit HUD", textX, y + 43, ColorUtil.withAlpha(DIM, alpha), false);
    }

    private void renderFooter(GuiGraphics ctx, int sw, int sh, double alpha) {
        String right = "[LMB] TOGGLE  [RMB] SETTINGS  [RSHIFT] CLOSE";
        int rw = FableClient.MC.font.width(right);
        ctx.drawString(FableClient.MC.font, right, sw - rw - 10, sh - 14, ColorUtil.withAlpha(DIM, alpha), false);
    }

    // -- Mouse routing -------------------------------------------------------

    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        int sw = FableClient.MC.getWindow().getGuiScaledWidth();
        // Gear button (top-right).
        if (button == 0 && mouseX >= (double)this.gearX(sw) && mouseX <= (double)(this.gearX(sw) + GEAR_SIZE)
                && mouseY >= (double)this.gearY() && mouseY <= (double)(this.gearY() + GEAR_SIZE)) {
            HudEditor.toggleEditMode();
            return true;
        }
        // Segmented page nav (center).
        if (button == 0 && this.navRects != null) {
            Page[] pages = { Page.MODULES, Page.CONFIGS, Page.PROFILE };
            for (int i = 0; i < 3; i++) {
                int nx = this.navRects[i * 4];
                int ny = this.navRects[i * 4 + 1];
                int nw = this.navRects[i * 4 + 2];
                int nh = this.navRects[i * 4 + 3];
                if (mouseX >= nx && mouseX <= nx + nw && mouseY >= ny && mouseY <= ny + nh) {
                    this.switchPage(pages[i]);
                    return true;
                }
            }
        }
        // Search "x" clear button (search only exists in the Modules/Configs pages).
        if (!searchQuery.isEmpty() && button == 0 && this.searchRect != null) {
            int sx = this.searchRect[0];
            int sy = this.searchRect[1];
            int swd = this.searchRect[2];
            int shd = this.searchRect[3];
            if (mouseX >= (double)(sx + swd - 22) && mouseX <= (double)(sx + swd) && mouseY >= (double)sy && mouseY <= (double)(sy + shd)) {
                searchQuery = "";
                this.notifySearchChanged();
                return true;
            }
        }
        // Page-specific routing.
        if (this.page == Page.CONFIGS) {
            if (this.configsPage.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
            return false;
        }
        if (this.page == Page.PROFILE) {
            if (this.profilePage.mouseClicked(mouseX, mouseY, button, sw, FableClient.MC.getWindow().getGuiScaledHeight())) {
                return true;
            }
            return false;
        }
        // Settings panel (on top) — gets first chance after the top-bar
        // elements above. If the click is inside the panel, route it there.
        if (this.settingsPanel != null) {
            if (this.settingsPanel.onMouseClicked(mouseX, mouseY, button)) {
                // Detect close-button hit: SettingsPanel reports it as handled
                // but doesn't close itself — we own the panel lifecycle.
                int cx = (int) this.settingsPanel.getX() + SettingsPanel.WIDTH - SettingsPanel.CLOSE_SIZE - 6;
                int cy = (int) this.settingsPanel.getY() + (SettingsPanel.HEADER_H - SettingsPanel.CLOSE_SIZE) / 2;
                if (mouseX >= (double) cx && mouseX <= (double) (cx + SettingsPanel.CLOSE_SIZE)
                        && mouseY >= (double) cy && mouseY <= (double) (cy + SettingsPanel.CLOSE_SIZE)) {
                    this.closeSettings();
                }
                return true;
            }
            // Click outside the settings panel but it's open — fall through to
            // panels below so user can still toggle modules / open other
            // settings panels (right-click). The settings panel stays open
            // until X or ESC is pressed.
        }
        for (int i = this.panels.size() - 1; i >= 0; --i) {
            FablePanel p = this.panels.get(i);
            if (!p.onMouseClicked(mouseX, mouseY, button)) continue;
            if (p.isDragging()) {
                this.draggingPanel = p;
            }
            return true;
        }
        return false;
    }

    public boolean onMouseReleased(double mouseX, double mouseY, int button) {
        for (FablePanel p : this.panels) {
            p.onMouseReleased(mouseX, mouseY, button);
        }
        if (this.settingsPanel != null) {
            this.settingsPanel.onMouseReleased(mouseX, mouseY, button);
        }
        this.draggingPanel = null;
        return true;
    }

    public boolean onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        // Settings panel header drag takes priority (it's on top).
        if (this.settingsPanel != null && this.settingsPanel.isDragging()) {
            this.settingsPanel.onMouseDragged(mouseX, mouseY, button);
            return true;
        }
        if (this.draggingPanel != null) {
            this.draggingPanel.onMouseDragged(mouseX, mouseY, button);
            return true;
        }
        // Slider drag inside the settings panel.
        if (this.settingsPanel != null) {
            this.settingsPanel.onMouseDraggedSettings(mouseX, mouseY);
            return true;
        }
        return false;
    }

    public boolean onMouseScrolled(double mouseX, double mouseY, double amount) {
        if (this.page == Page.CONFIGS) {
            return this.configsPage.mouseScrolled(mouseX, mouseY, amount);
        }
        if (this.page == Page.PROFILE) {
            return false;
        }
        // Settings panel scroll first (it's on top).
        if (this.settingsPanel != null && this.settingsPanel.onMouseScrolled(mouseX, mouseY, amount)) {
            return true;
        }
        for (int i = this.panels.size() - 1; i >= 0; --i) {
            FablePanel p = this.panels.get(i);
            if (!p.onMouseScrolled(mouseX, mouseY, amount)) continue;
            return true;
        }
        return false;
    }

    public boolean checkNvgAvailable() {
        if (this.nvgTried) {
            return this.nvgAvailable;
        }
        this.nvgTried = true;
        try {
            NVGRenderer.get();
            this.nvgAvailable = true;
        } catch (Throwable t) {
            FableClient.LOGGER.warn("[NanoVG] Unavailable, falling back to DrawContext-only rendering", t);
            this.nvgAvailable = false;
        }
        return this.nvgAvailable;
    }

    public void disableNvg() {
        this.nvgAvailable = false;
        this.nvgTried = true;
    }

    private static double easeOut(double t) {
        return 1.0 - Math.pow(1.0 - t, 3.0);
    }

    public static double easeOutCubic(double t) {
        double x = Math.max(0.0, Math.min(1.0, t));
        return 1.0 - Math.pow(1.0 - x, 3.0);
    }

    static void fillRoundedRect(GuiGraphics ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int row = 0; row < h; ++row) {
            int inset = 0;
            if (row < r) {
                inset = r - row;
            } else if (row >= h - r) {
                inset = row - (h - r) + 1;
            }
            ctx.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }

    static void strokeRoundedRect(GuiGraphics ctx, int x, int y, int w, int h, int r, int color) {
        ctx.fill(x + r, y, x + w - r, y + 1, color);
        ctx.fill(x + r, y + h - 1, x + w - r, y + h, color);
        ctx.fill(x, y + r, x + 1, y + h - r, color);
        ctx.fill(x + w - 1, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; ++i) {
            ctx.fill(x + r - i - 1, y + i, x + r - i, y + i + 1, color);
            ctx.fill(x + i, y + r - i - 1, x + i + 1, y + r - i, color);
            ctx.fill(x + w - r + i, y + i, x + w - r + i + 1, y + i + 1, color);
            ctx.fill(x + w - i - 1, y + r - i - 1, x + w - i, y + r - i, color);
        }
    }
}
