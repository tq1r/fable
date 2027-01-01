package com.bagel.client.gui;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.render.NvgDrawable;
import com.bagel.client.render.nanovg.NVGRenderer;
import com.bagel.client.theme.Theme;
import com.bagel.client.theme.ThemeManager;
import com.bagel.client.util.ColorUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

public final class ClickGui implements NvgDrawable {
   private static final long OPEN_MS = 170L;
   public static int BG = -670429936;
   public static int PANEL = -921430245;
   public static int PANEL_2 = -921693417;
   public static int LINE = -14077898;
   public static int LINE_SOFT = -14999520;
   public static int CREAM = -858940;
   public static int CREAM_DIM = -4871534;
   public static int TEXT = -1447968;
   public static int MUTED = -9208960;
   public static int DIM = -11577509;
   public static int GREEN = -5721441;
   private static final int PANEL_GAP = 6;
   private static final int PANEL_H = 328;
   private static final int SEARCH_W = 280;
   private static final int SEARCH_H = 26;
   private static final int TOP_MARGIN = 50;
   private static final int GEAR_SIZE = 20;
   private static final int GEAR_MARGIN = 6;
   private static final String GEAR_GLYPH = "⚙";
   private static final int INFO_W = 200;
   private static final int INFO_H = 50;
   private static final int INFO_MARGIN = 12;
   static String searchQuery = "";
   private final List<BagelPanel> panels = new ArrayList<>();
   private SettingsPanel settingsPanel = null;
   private BagelPanel draggingPanel = null;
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
      this.ensurePanels();
      return new ClickGuiScreen(this);
   }

   private void ensurePanels() {
      if (this.panels.isEmpty()) {
         int sw = BagelClient.MC.method_22683().method_4486();
         int sh = BagelClient.MC.method_22683().method_4502();
         ArrayList<BagelPanel.Kind> kinds = new ArrayList<>();
         ArrayList<Category> categories = new ArrayList<>();
         ArrayList<String> titles = new ArrayList<>();
         categories.add(Category.ESP);
         kinds.add(BagelPanel.Kind.STANDARD);
         titles.add("ESP");
         categories.add(Category.VISUAL);
         kinds.add(BagelPanel.Kind.STANDARD);
         titles.add("Visual");
         categories.add(Category.WORLD);
         kinds.add(BagelPanel.Kind.STANDARD);
         titles.add("World");
         categories.add(Category.RENDER);
         kinds.add(BagelPanel.Kind.STANDARD);
         titles.add("Render");
         categories.add(Category.HUD);
         kinds.add(BagelPanel.Kind.STANDARD);
         titles.add("HUD");
         int cols = 3;
         int rows = (categories.size() + cols - 1) / cols;
         int totalW = cols * 140 + (cols - 1) * 6;
         int totalH = rows * 328 + (rows - 1) * 6;
         int startX = Math.max(10, (sw - totalW) / 2);
         int startY = Math.max(30, (sh - totalH) / 2);

         for (int i = 0; i < categories.size(); i++) {
            int col = i % cols;
            int row = i / cols;
            double px = startX + col * 146;
            double py = startY + row * 334;
            this.panels.add(new BagelPanel(kinds.get(i), categories.get(i), titles.get(i), px, py));
         }

         this.applyDeferredLoad();
      }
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

   public void openSettings(Module module) {
      if (module != null) {
         if (this.settingsPanel == null || this.settingsPanel.getModule() != module) {
            int sw = BagelClient.MC.method_22683().method_4486();
            int sh = BagelClient.MC.method_22683().method_4502();
            double px = sw - 220 - 16;
            double py = 50.0;
            if (this.settingsPanel != null) {
               px = this.settingsPanel.getX();
               py = this.settingsPanel.getY();
            }

            if (px < 0.0) {
               px = 0.0;
            }

            if (py < 0.0) {
               py = 0.0;
            }

            if (px + 220.0 > sw) {
               px = sw - 220;
            }

            if (py + 28.0 > sh) {
               py = sh - 28;
            }

            this.settingsPanel = new SettingsPanel(module, px, py);
         }
      }
   }

   public void closeSettings() {
      this.settingsPanel = null;
   }

   public boolean isSettingsOpen() {
      return this.settingsPanel != null;
   }

   public void onKeyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.bindingModule != null) {
         if (keyCode == 256) {
            this.bindingModule.setKeybind(-1);
         } else {
            this.bindingModule.setKeybind(keyCode);
         }

         this.bindingModule = null;
         BagelClient.CONFIG.scheduleSave();
      }
   }

   public boolean charTyped(char chr, int modifiers) {
      if (Character.isISOControl(chr)) {
         return false;
      } else if (searchQuery.length() >= 32) {
         return true;
      } else if (chr != '\n' && chr != '\r') {
         searchQuery = searchQuery + chr;
         this.notifySearchChanged();
         return true;
      } else {
         return true;
      }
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
      for (BagelPanel p : this.panels) {
         p.onSearchChanged(searchQuery);
      }
   }

   public void save(JsonObject json) {
      JsonObject layout = new JsonObject();
      JsonArray arr = new JsonArray();

      for (BagelPanel p : this.panels) {
         JsonObject pj = new JsonObject();
         pj.addProperty("title", p.getTitle());
         pj.addProperty("x", p.getX());
         pj.addProperty("y", p.getY());
         pj.addProperty("collapsed", p.isCollapsed());
         arr.add(pj);
      }

      layout.add("panels", arr);
      json.add("layout", layout);
   }

   public void load(JsonObject json) {
      if (json != null) {
         if (json.has("layout")) {
            this.deferredLoad = json.getAsJsonObject("layout");
         }
      }
   }

   private void applyDeferredLoad() {
      if (this.deferredLoad != null) {
         if (!this.deferredLoad.has("panels")) {
            this.deferredLoad = null;
         } else {
            for (JsonElement el : this.deferredLoad.getAsJsonArray("panels")) {
               JsonObject pj = el.getAsJsonObject();
               String title = pj.get("title").getAsString();

               for (BagelPanel p : this.panels) {
                  if (p.getTitle().equals(title)) {
                     p.setPosition(pj.get("x").getAsDouble(), pj.get("y").getAsDouble());
                     if (pj.has("collapsed")) {
                        p.setCollapsed(pj.get("collapsed").getAsBoolean());
                     }
                     break;
                  }
               }
            }

            this.deferredLoad = null;
         }
      }
   }

   public void saveOnClose() {
      if (BagelClient.CONFIG != null) {
         BagelClient.CONFIG.scheduleSave();
      }
   }

   @Override
   public void renderNvg(NVGRenderer vg, float mouseX, float mouseY, float uiWidth, float uiHeight) {
      if (vg != null) {
         double eased = this.currentEased();
         vg.rect(0.0F, 0.0F, uiWidth, uiHeight, 0.0F, ColorUtil.withAlpha(134876174, eased * 0.5));

         for (BagelPanel p : this.panels) {
            vg.save();
            float slide = (float)((1.0 - eased) * 8.0);
            vg.translate(0.0F, slide);
            p.renderNvg(vg, eased);
            vg.restore();
         }
      }
   }

   private double currentEased() {
      long now = System.currentTimeMillis();
      double t = Math.min(1.0, (now - this.openTime) / 170.0);
      double eased = easeOut(t);
      if (this.closing) {
         this.closeProgress -= 0.09;
         if (this.closeProgress <= 0.0) {
            this.closeProgress = 0.0;
            BagelClient.MC.method_1507(null);
            return 0.0;
         }

         eased = this.closeProgress;
      } else {
         this.closeProgress = eased;
      }

      return eased;
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float partialTicks) {
      int sw = BagelClient.MC.method_22683().method_4486();
      int sh = BagelClient.MC.method_22683().method_4502();
      double eased = this.currentEased();
      if (!(eased <= 0.0)) {
         if (!this.nvgAvailable) {
            ctx.method_25294(0, 0, sw, sh, ColorUtil.withAlpha(134876174, eased * 0.5));
            int slide = (int)((1.0 - eased) * 8.0);

            for (BagelPanel p : this.panels) {
               int px = (int)p.getX();
               int py = (int)p.getY() + slide;
               int ph = p.getHeight();
               fillRoundedRect(ctx, px, py, 140, ph, 8, ColorUtil.withAlpha(PANEL, eased));
               if (!p.isCollapsed()) {
                  ctx.method_25294(px + 1, py + 28, px + 140 - 1, py + 28 + 1, ColorUtil.withAlpha(LINE, eased * 0.5));
               }

               strokeRoundedRect(ctx, px, py, 140, ph, 8, ColorUtil.withAlpha(LINE, eased));
            }
         }

         this.renderTopBar(ctx, sw, eased, mouseX, mouseY);
         int slide = (int)((1.0 - eased) * 8.0);

         for (BagelPanel p : this.panels) {
            double origY = p.getY();
            p.setPosition(p.getX(), origY + slide);
            p.render(ctx, eased, mouseX, mouseY, searchQuery);
            p.setPosition(p.getX(), origY);
         }

         this.renderInfoCard(ctx, sw, sh, eased);
         this.renderFooter(ctx, sw, sh, eased);
         if (this.settingsPanel != null) {
            this.settingsPanel.render(ctx, eased, mouseX, mouseY);
         }
      }
   }

   private void renderTopBar(DrawContext ctx, int sw, double alpha, int mouseX, int mouseY) {
      String logo = "BAGEL CLIENT";
      String ver = " v1.0.0";
      int logoX = 12;
      int logoY = 10;
      ctx.method_51433(BagelClient.MC.field_1772, logo, logoX, logoY, ColorUtil.withAlpha(CREAM, alpha), false);
      int logoW = BagelClient.MC.field_1772.method_1727(logo);
      ctx.method_51433(BagelClient.MC.field_1772, ver, logoX + logoW, logoY, ColorUtil.withAlpha(MUTED, alpha), false);
      this.renderSearchBar(ctx, sw, alpha, mouseX, mouseY);
      this.renderStatusBar(ctx, sw, alpha, mouseX, mouseY);
   }

   private int gearX(int sw) {
      return sw - 20 - 6;
   }

   private int gearY() {
      return 6;
   }

   private void renderStatusBar(DrawContext ctx, int sw, double alpha, int mouseX, int mouseY) {
      int gearX = this.gearX(sw);
      int gearY = this.gearY();
      String fpsVal = BagelClient.FPS != null ? String.valueOf(BagelClient.FPS.get()) : "--";
      String pingVal = this.currentPingText();
      String status = "FPS: " + fpsVal + " | Ping: " + pingVal;
      int statusW = BagelClient.MC.field_1772.method_1727(status);
      int gap = 12;
      int statusX = gearX - gap - statusW;
      int textY = gearY + (20 - 9) / 2 + 1;
      ctx.method_51433(BagelClient.MC.field_1772, status, statusX, textY, ColorUtil.withAlpha(TEXT, alpha), false);
      boolean hovered = mouseX >= gearX && mouseX <= gearX + 20 && mouseY >= gearY && mouseY <= gearY + 20;
      boolean active = HudEditor.isEditMode();
      int bg = active ? ColorUtil.withAlpha(CREAM, alpha * 0.35) : ColorUtil.withAlpha(hovered ? -15197410 : -921430245, alpha * (hovered ? 1.0 : 0.85));
      fillRoundedRect(ctx, gearX, gearY, 20, 20, 4, bg);
      strokeRoundedRect(ctx, gearX, gearY, 20, 20, 4, ColorUtil.withAlpha(LINE, alpha));
      int glyphColor = active ? CREAM : (hovered ? TEXT : MUTED);
      int glyphW = BagelClient.MC.field_1772.method_1727("⚙");
      int glyphX = gearX + (20 - glyphW) / 2;
      int glyphY = gearY + 6 + 1;
      ctx.method_51433(BagelClient.MC.field_1772, "⚙", glyphX, glyphY, ColorUtil.withAlpha(glyphColor, alpha), false);
   }

   private String currentPingText() {
      try {
         if (BagelClient.MC.field_1724 != null && BagelClient.MC.method_1562() != null) {
            PlayerListEntry entry = BagelClient.MC.method_1562().method_2871(BagelClient.MC.field_1724.method_5667());
            return entry == null ? "--ms" : Math.max(0, entry.method_2959()) + "ms";
         } else {
            return "--ms";
         }
      } catch (Throwable t) {
         return "--ms";
      }
   }

   private void renderSearchBar(DrawContext ctx, int sw, double alpha, int mouseX, int mouseY) {
      int searchX = (sw - 280) / 2;
      int searchY = 14;
      fillRoundedRect(ctx, searchX, searchY, 280, 26, 7, ColorUtil.withAlpha(PANEL, alpha));
      strokeRoundedRect(ctx, searchX, searchY, 280, 26, 7, ColorUtil.withAlpha(LINE, alpha));
      ctx.method_51433(BagelClient.MC.field_1772, "/", searchX + 10, searchY + 9, ColorUtil.withAlpha(CREAM_DIM, alpha), false);
      String query = searchQuery.isEmpty() ? "Search modules..." : searchQuery;
      int qColor = searchQuery.isEmpty() ? MUTED : TEXT;
      ctx.method_51433(BagelClient.MC.field_1772, query, searchX + 24, searchY + 9, ColorUtil.withAlpha(qColor, alpha), false);
      if (!searchQuery.isEmpty()) {
         ctx.method_51433(BagelClient.MC.field_1772, "×", searchX + 280 - 14, searchY + 9, ColorUtil.withAlpha(MUTED, alpha), false);
      }
   }

   private void renderInfoCard(DrawContext ctx, int sw, int sh, double alpha) {
      int x = 12;
      int y = sh - 50 - 12;
      fillRoundedRect(ctx, x, y, 200, 50, 8, ColorUtil.withAlpha(PANEL, alpha));
      strokeRoundedRect(ctx, x, y, 200, 50, 8, ColorUtil.withAlpha(LINE, alpha));
      int logoSize = 14;
      int logoX = x + 8;
      int logoY = y + (50 - logoSize) / 2;
      ctx.method_25294(logoX, logoY, logoX + logoSize, logoY + logoSize, ColorUtil.withAlpha(CREAM, alpha));
      int textX = logoX + logoSize + 6;
      String name = "BAGEL CLIENT";
      ctx.method_51433(BagelClient.MC.field_1772, name, textX, y + 8, ColorUtil.withAlpha(CREAM, alpha), false);
      String ver = "v1.0.0";
      int verW = BagelClient.MC.field_1772.method_1727(ver);
      ctx.method_51433(BagelClient.MC.field_1772, ver, x + 200 - verW - 10, y + 8, ColorUtil.withAlpha(MUTED, alpha), false);
      String tagline = "Zero custom Minecraft/SMP packets.";
      ctx.method_51433(BagelClient.MC.field_1772, tagline, textX, y + 22, ColorUtil.withAlpha(TEXT, alpha), false);
      String hint = "Press RSHIFT to close. F8 to edit HUD.";
      ctx.method_51433(BagelClient.MC.field_1772, hint, textX, y + 34, ColorUtil.withAlpha(DIM, alpha), false);
   }

   private void renderFooter(DrawContext ctx, int sw, int sh, double alpha) {
      String right = "[LMB] TOGGLE  [RMB] SETTINGS  [RSHIFT] CLOSE";
      int rw = BagelClient.MC.field_1772.method_1727(right);
      ctx.method_51433(BagelClient.MC.field_1772, right, sw - rw - 10, sh - 14, ColorUtil.withAlpha(DIM, alpha), false);
   }

   public boolean onMouseClicked(double mouseX, double mouseY, int button) {
      int sw = BagelClient.MC.method_22683().method_4486();
      if (button == 0 && mouseX >= this.gearX(sw) && mouseX <= this.gearX(sw) + 20 && mouseY >= this.gearY() && mouseY <= this.gearY() + 20) {
         HudEditor.toggleEditMode();
         return true;
      }

      int searchX = (sw - 280) / 2;
      int searchY = 14;
      if (!searchQuery.isEmpty() && button == 0 && mouseX >= searchX + 280 - 24 && mouseX <= searchX + 280 && mouseY >= searchY && mouseY <= searchY + 26) {
         searchQuery = "";
         this.notifySearchChanged();
         return true;
      }

      if (this.settingsPanel != null && this.settingsPanel.onMouseClicked(mouseX, mouseY, button)) {
         int cx = (int)this.settingsPanel.getX() + 220 - 16 - 6;
         int cy = (int)this.settingsPanel.getY() + 6;
         if (mouseX >= cx && mouseX <= cx + 16 && mouseY >= cy && mouseY <= cy + 16) {
            this.closeSettings();
         }

         return true;
      } else {
         for (int i = this.panels.size() - 1; i >= 0; i--) {
            BagelPanel p = this.panels.get(i);
            if (p.onMouseClicked(mouseX, mouseY, button)) {
               if (p.isDragging()) {
                  this.draggingPanel = p;
               }

               return true;
            }
         }

         return false;
      }
   }

   public boolean onMouseReleased(double mouseX, double mouseY, int button) {
      for (BagelPanel p : this.panels) {
         p.onMouseReleased(mouseX, mouseY, button);
      }

      if (this.settingsPanel != null) {
         this.settingsPanel.onMouseReleased(mouseX, mouseY, button);
      }

      this.draggingPanel = null;
      return true;
   }

   public boolean onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      if (this.settingsPanel != null && this.settingsPanel.isDragging()) {
         this.settingsPanel.onMouseDragged(mouseX, mouseY, button);
         return true;
      } else if (this.draggingPanel != null) {
         this.draggingPanel.onMouseDragged(mouseX, mouseY, button);
         return true;
      } else if (this.settingsPanel != null) {
         this.settingsPanel.onMouseDraggedSettings(mouseX, mouseY);
         return true;
      } else {
         return false;
      }
   }

   public boolean onMouseScrolled(double mouseX, double mouseY, double amount) {
      if (this.settingsPanel != null && this.settingsPanel.onMouseScrolled(mouseX, mouseY, amount)) {
         return true;
      }

      for (int i = this.panels.size() - 1; i >= 0; i--) {
         BagelPanel p = this.panels.get(i);
         if (p.onMouseScrolled(mouseX, mouseY, amount)) {
            return true;
         }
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
         BagelClient.LOGGER.warn("[NanoVG] Unavailable, falling back to DrawContext-only rendering", t);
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

   static void fillRoundedRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      r = Math.min(r, Math.min(w, h) / 2);

      for (int row = 0; row < h; row++) {
         int inset = 0;
         if (row < r) {
            inset = r - row;
         } else if (row >= h - r) {
            inset = row - (h - r) + 1;
         }

         ctx.method_25294(x + inset, y + row, x + w - inset, y + row + 1, color);
      }
   }

   static void strokeRoundedRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      ctx.method_25294(x + r, y, x + w - r, y + 1, color);
      ctx.method_25294(x + r, y + h - 1, x + w - r, y + h, color);
      ctx.method_25294(x, y + r, x + 1, y + h - r, color);
      ctx.method_25294(x + w - 1, y + r, x + w, y + h - r, color);

      for (int i = 0; i < r; i++) {
         ctx.method_25294(x + r - i - 1, y + i, x + r - i, y + i + 1, color);
         ctx.method_25294(x + i, y + r - i - 1, x + i + 1, y + r - i, color);
         ctx.method_25294(x + w - r + i, y + i, x + w - r + i + 1, y + i + 1, color);
         ctx.method_25294(x + w - i - 1, y + r - i - 1, x + w - i, y + r - i, color);
      }
   }
}
