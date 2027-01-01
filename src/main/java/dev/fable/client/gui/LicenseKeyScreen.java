package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.license.LicenseManager;
import dev.fable.client.util.ColorUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.minecraft.util.Formatting;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;

public class LicenseKeyScreen extends Screen {
   private TextFieldWidget keyField;
   private String statusMessage = "";
   private int statusColor = -2565924;
   private long pollUntil = 0L;
   private LicenseManager.LicenseState lastSeenState = null;
   private static final int COLOR_PANEL_BG = -183167720;
   private static final int COLOR_ACCENT = -858940;
   private static final int COLOR_TITLE = -1447968;
   private static final int COLOR_SUBTITLE = -858940;
   private static final int COLOR_MUTED = -9208960;
   private static final int COLOR_DIM = -11577509;
   private static final int COLOR_BORDER = -14077898;
   private static final int COLOR_GLASS = 352321535;
   private static final int COLOR_GREEN = -11870592;
   private static final int COLOR_RED = -3839138;
   private static final int COLOR_WARN = -3561392;
   private static final int PANEL_RADIUS = 10;

   public LicenseKeyScreen() {
      super(Text.literal("Fable Client — License"));
   }

   protected void init() {
      int cx = this.width / 2;
      int cy = this.height / 2;
      int fw = 280;
      this.keyField = new TextFieldWidget(this.textRenderer, cx - fw / 2, cy - 30, fw, 20, Text.literal("FABLE-XXXX-XXXX-XXXX-XXXX"));
      this.keyField.setMaxLength(40);

      try {
         Path kf = Paths.get("fable-key.txt");
         if (Files.exists(kf)) {
            this.keyField.setText(Files.readString(kf).trim());
         }
      } catch (Exception var5) {
      }

      this.keyField.setPlaceholder(Text.literal("FABLE-XXXX-XXXX-XXXX-XXXX"));
      this.addSelectableChild(this.keyField);
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Submit"), b -> this.onSubmit()).dimensions(cx - 80, cy + 4, 75, 20).build());
      this.addDrawableChild(
         ButtonWidget.builder(Text.literal("Cancel"), b -> this.close()).dimensions(cx + 5, cy + 4, 75, 20).build()
      );
      this.updateStatusFromLicense();
   }

   private void updateStatusFromLicense() {
      if (FableClient.LICENSE == null) {
         this.statusMessage = "License system not initialized.";
         this.statusColor = -3561392;
      } else {
         LicenseManager.LicenseState s;
         this.lastSeenState = s = FableClient.LICENSE.getState();
         switch (s) {
            case VALID:
               this.statusMessage = "License active";
               this.statusColor = -11870592;
               break;
            case NO_KEY:
               this.statusMessage = "Enter your key above.";
               this.statusColor = -9208960;
               break;
            case INVALID_KEY:
               this.statusMessage = "Key invalid or revoked.";
               this.statusColor = -3839138;
               break;
            case HWID_MISMATCH:
               this.statusMessage = "Key bound to another machine.";
               this.statusColor = -3561392;
               break;
            case UNREACHABLE:
               this.statusMessage = "Backend unreachable — try again.";
               this.statusColor = -3561392;
               break;
            default:
               this.statusMessage = "Validating...";
               this.statusColor = -9208960;
         }
      }
   }

   private void onSubmit() {
      String key = this.keyField.getText().trim().toUpperCase();
      if (key.isEmpty()) {
         this.statusMessage = "Please enter a key.";
         this.statusColor = -3839138;
      } else if (!key.matches("FABLE-[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}")) {
         this.statusMessage = "Invalid format. Should be FABLE-XXXX-XXXX-XXXX-XXXX.";
         this.statusColor = -3839138;
      } else {
         if (FableClient.LICENSE != null) {
            FableClient.LICENSE.setKey(key);
         }

         this.statusMessage = "Validating...";
         this.statusColor = -9208960;
         this.pollUntil = System.currentTimeMillis() + 15000L;
         this.lastSeenState = null;
      }
   }

   public void tick() {
      if (System.currentTimeMillis() < this.pollUntil) {
         LicenseManager.LicenseState s = FableClient.LICENSE != null ? FableClient.LICENSE.getState() : LicenseManager.LicenseState.UNKNOWN;
         if (s != this.lastSeenState) {
            this.updateStatusFromLicense();
            if (s == LicenseManager.LicenseState.VALID) {
               this.pollUntil = 0L;
            }
         }
      }
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      super.render(context, mouseX, mouseY, delta);
      int cx = this.width / 2;
      int cy = this.height / 2;
      int panelW = 340;
      int panelH = 160;
      int panelX = cx - panelW / 2;
      int panelY = cy - 75;
      fillRoundedRect(context, panelX, panelY, panelW, panelH, 10, ColorUtil.withAlpha(-183167720, 0.96));
      context.fill(panelX, panelY + 10, panelX + 3, panelY + panelH - 10, ColorUtil.withAlpha(-858940, 0.7));
      context.fill(panelX + 10, panelY, panelX + panelW - 10, panelY + 1, ColorUtil.withAlpha(352321535, 0.96));
      context.drawCenteredTextWithShadow(this.textRenderer, "FABLE CLIENT", cx, panelY + 10, -1447968);
      context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("License Activation"), cx, panelY + 22, ColorUtil.withAlpha(-858940, 0.8));
      this.keyField.render(context, mouseX, mouseY, delta);
      if (!this.statusMessage.isEmpty()) {
         context.drawCenteredTextWithShadow(this.textRenderer, this.statusMessage, cx, cy + 32, this.statusColor);
      }

      String help1 = "Keys are HWID-locked to the first machine that uses them.";
      String help2 = "Or put fable-key.txt in game folder / Desktop / ~/.fable/";
      context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(help1).formatted(Formatting.DARK_GRAY), cx, panelY + panelH - 22, -11577509);
      context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(help2).formatted(Formatting.DARK_GRAY), cx, panelY + panelH - 12, -11577509);
   }

   public boolean shouldPause() {
      return false;
   }

   public void close() {
      this.client.setScreen(null);
   }

   private static void fillRoundedRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      for (int row = 0; row < h; row++) {
         int xStart = x;
         int xEnd = x + w;
         if (row < r) {
            int inset = r - row;
            xStart = x + inset;
            xEnd = x + w - inset;
         }

         if (row >= h - r) {
            int inset = row - (h - r) + 1;
            xStart = x + inset;
            xEnd = x + w - inset;
         }

         ctx.fill(xStart, y + row, xEnd, y + row + 1, color);
      }
   }
}
