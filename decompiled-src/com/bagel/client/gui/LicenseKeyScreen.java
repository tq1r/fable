package com.bagel.client.gui;

import com.bagel.client.BagelClient;
import com.bagel.client.license.LicenseManager;
import com.bagel.client.util.ColorUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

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
      super(Text.method_43470("Bagel Client — License"));
   }

   protected void method_25426() {
      int cx = this.field_22789 / 2;
      int cy = this.field_22790 / 2;
      int fw = 280;
      this.keyField = new TextFieldWidget(this.field_22793, cx - fw / 2, cy - 30, fw, 20, Text.method_43470("BAGEL-XXXX-XXXX-XXXX-XXXX"));
      this.keyField.method_1880(40);

      try {
         Path kf = Paths.get("bagel-key.txt");
         if (Files.exists(kf)) {
            this.keyField.method_1852(Files.readString(kf).trim());
         }
      } catch (Exception var5) {
      }

      this.keyField.method_47404(Text.method_43470("BAGEL-XXXX-XXXX-XXXX-XXXX"));
      this.method_25429(this.keyField);
      this.method_37063(ButtonWidget.method_46430(Text.method_43470("Submit"), b -> this.onSubmit()).method_46434(cx - 80, cy + 4, 75, 20).method_46431());
      this.method_37063(ButtonWidget.method_46430(Text.method_43470("Cancel"), b -> this.method_25419()).method_46434(cx + 5, cy + 4, 75, 20).method_46431());
      this.updateStatusFromLicense();
   }

   private void updateStatusFromLicense() {
      if (BagelClient.LICENSE == null) {
         this.statusMessage = "License system not initialized.";
         this.statusColor = -3561392;
      } else {
         LicenseManager.LicenseState s;
         this.lastSeenState = s = BagelClient.LICENSE.getState();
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
      String key = this.keyField.method_1882().trim().toUpperCase();
      if (key.isEmpty()) {
         this.statusMessage = "Please enter a key.";
         this.statusColor = -3839138;
      } else if (!key.matches("BAGEL-[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}")) {
         this.statusMessage = "Invalid format. Should be BAGEL-XXXX-XXXX-XXXX-XXXX.";
         this.statusColor = -3839138;
      } else {
         if (BagelClient.LICENSE != null) {
            BagelClient.LICENSE.setKey(key);
         }

         this.statusMessage = "Validating...";
         this.statusColor = -9208960;
         this.pollUntil = System.currentTimeMillis() + 15000L;
         this.lastSeenState = null;
      }
   }

   public void method_25393() {
      if (System.currentTimeMillis() < this.pollUntil) {
         LicenseManager.LicenseState s = BagelClient.LICENSE != null ? BagelClient.LICENSE.getState() : LicenseManager.LicenseState.UNKNOWN;
         if (s != this.lastSeenState) {
            this.updateStatusFromLicense();
            if (s == LicenseManager.LicenseState.VALID) {
               this.pollUntil = 0L;
            }
         }
      }
   }

   public void method_25394(DrawContext context, int mouseX, int mouseY, float delta) {
      super.method_25394(context, mouseX, mouseY, delta);
      int cx = this.field_22789 / 2;
      int cy = this.field_22790 / 2;
      int panelW = 340;
      int panelH = 160;
      int panelX = cx - panelW / 2;
      int panelY = cy - 75;
      fillRoundedRect(context, panelX, panelY, panelW, panelH, 10, ColorUtil.withAlpha(-183167720, 0.96));
      context.method_25294(panelX, panelY + 10, panelX + 3, panelY + panelH - 10, ColorUtil.withAlpha(-858940, 0.7));
      context.method_25294(panelX + 10, panelY, panelX + panelW - 10, panelY + 1, ColorUtil.withAlpha(352321535, 0.96));
      context.method_25300(this.field_22793, "BAGEL CLIENT", cx, panelY + 10, -1447968);
      context.method_27534(this.field_22793, Text.method_43470("License Activation"), cx, panelY + 22, ColorUtil.withAlpha(-858940, 0.8));
      this.keyField.method_25394(context, mouseX, mouseY, delta);
      if (!this.statusMessage.isEmpty()) {
         context.method_25300(this.field_22793, this.statusMessage, cx, cy + 32, this.statusColor);
      }

      String help1 = "Keys are HWID-locked to the first machine that uses them.";
      String help2 = "Or put bagel-key.txt in game folder / Desktop / ~/.bagel/";
      context.method_27534(this.field_22793, Text.method_43470(help1).method_27692(Formatting.field_1063), cx, panelY + panelH - 22, -11577509);
      context.method_27534(this.field_22793, Text.method_43470(help2).method_27692(Formatting.field_1063), cx, panelY + panelH - 12, -11577509);
   }

   public boolean method_25421() {
      return false;
   }

   public void method_25419() {
      this.field_22787.method_1507(null);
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

         ctx.method_25294(xStart, y + row, xEnd, y + row + 1, color);
      }
   }
}
