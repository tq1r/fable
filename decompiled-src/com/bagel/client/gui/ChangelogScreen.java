package com.bagel.client.gui;

import com.bagel.client.BagelClient;
import com.bagel.client.util.ColorUtil;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ChangelogScreen extends Screen {
   private static final Identifier CHANGELOG_ID = Identifier.method_60655("bagel-client", "changelog.txt");
   private static final int COLOR_BG = -183233512;
   private static final int COLOR_HEADER = -1447968;
   private static final int COLOR_VERSION = -858940;
   private static final int COLOR_SECTION = -858940;
   private static final int COLOR_TEXT = -2565924;
   private static final int COLOR_MUTED = -9208960;
   private static final int COLOR_BORDER = -14077898;
   private static final int COLOR_ACCENT = -858940;
   private final String version;
   private List<ChangelogScreen.ChangelogLine> lines;
   private int scrollOffset = 0;
   private int maxScroll = 0;
   private static final int PADDING = 16;
   private static final int LINE_HEIGHT = 12;
   private static final int SECTION_LINE_HEIGHT = 16;
   private static final int HEADER_HEIGHT = 40;

   public ChangelogScreen(String version) {
      super(Text.method_43470("Bagel Client — What's New"));
      this.version = version;
   }

   protected void method_25426() {
      this.loadChangelog();
      int cx = this.field_22789 / 2;
      int cy = this.field_22790 / 2;
      int buttonW = 100;
      int buttonY = this.field_22790 - 30;
      this.method_37063(
         ButtonWidget.method_46430(Text.method_43470("Got it"), b -> this.method_25419()).method_46434(cx - buttonW / 2, buttonY, buttonW, 20).method_46431()
      );
   }

   private void loadChangelog() {
      this.lines = new ArrayList<>();

      try {
         InputStream is = this.field_22787.method_1478().open(CHANGELOG_ID);
         BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));

         String line;
         while ((line = reader.readLine()) != null) {
            if (line.startsWith("## ")) {
               this.lines.add(new ChangelogScreen.ChangelogLine(line.substring(3), 0));
            } else if (line.startsWith("### ")) {
               this.lines.add(new ChangelogScreen.ChangelogLine(line.substring(4), 1));
            } else if (line.startsWith("- ")) {
               this.lines.add(new ChangelogScreen.ChangelogLine(line.substring(2), 2));
            } else if (!line.trim().isEmpty()) {
               this.lines.add(new ChangelogScreen.ChangelogLine(line, 3));
            }
         }

         reader.close();
      } catch (Exception e) {
         BagelClient.LOGGER.error("[ChangelogScreen] Failed to load changelog.txt", e);
         this.lines.add(new ChangelogScreen.ChangelogLine("Failed to load changelog.", 3));
      }
   }

   public void method_25394(DrawContext context, int mouseX, int mouseY, float delta) {
      context.method_25294(0, 0, this.field_22789, this.field_22790, -183233512);
      int headerY = 16;
      context.method_27534(this.field_22793, Text.method_43470("BAGEL CLIENT"), this.field_22789 / 2, headerY, -1447968);
      context.method_27534(this.field_22793, Text.method_43470("What's New in v" + this.version), this.field_22789 / 2, headerY + 12, -858940);
      int accentY = headerY + 28;
      context.method_25294(this.field_22789 / 2 - 80, accentY, this.field_22789 / 2 + 80, accentY + 1, ColorUtil.withAlpha(-858940, 0.7));
      int contentTop = 56;
      int contentBottom = this.field_22790 - 50;
      int contentHeight = contentBottom - contentTop;
      int totalHeight = 0;

      for (ChangelogScreen.ChangelogLine line : this.lines) {
         totalHeight += line.type == 1 ? 16 : 12;
      }

      this.maxScroll = Math.max(0, totalHeight - contentHeight);
      if (this.scrollOffset < 0) {
         this.scrollOffset = 0;
      }

      if (this.scrollOffset > this.maxScroll) {
         this.scrollOffset = this.maxScroll;
      }

      int drawY = contentTop - this.scrollOffset;
      int textX = 36;
      int textMaxWidth = this.field_22789 - 32 - 40;

      for (ChangelogScreen.ChangelogLine line : this.lines) {
         int lineHeight = line.type == 1 ? 16 : 12;
         if (drawY + lineHeight < contentTop) {
            drawY += lineHeight;
         } else {
            if (drawY > contentBottom) {
               break;
            }

            int indent = 0;
            int color;
            byte var30;
            switch (line.type) {
               case 0:
                  color = -858940;
                  var30 = 0;
                  break;
               case 1:
                  color = -858940;
                  int var31 = false;
                  context.method_25294(textX, drawY + 7, textX + 4, drawY + 8, ColorUtil.withAlpha(-858940, 0.5));
                  var30 = 10;
                  break;
               case 2:
                  color = -2565924;
                  var30 = 12;
                  context.method_25294(textX + var30 - 6, drawY + 4, textX + var30 - 3, drawY + 7, ColorUtil.withAlpha(-9208960, 0.8));
                  break;
               default:
                  color = -2565924;
                  var30 = 0;
            }

            Object text = line.text;
            int textWidth = this.field_22793.method_1727((String)text);
            if (textWidth > textMaxWidth - var30) {
               while (this.field_22793.method_1727((String)text + "...") > textMaxWidth - var30 && ((String)text).length() > 1) {
                  text = ((String)text).substring(0, ((String)text).length() - 1);
               }

               text = (String)text + "...";
            }

            context.method_51433(this.field_22793, (String)text, textX + var30, drawY, color, false);
            drawY += lineHeight;
         }
      }

      if (this.maxScroll > 0) {
         int trackX = this.field_22789 - 6;
         int trackY = contentTop;
         int trackH = contentHeight;
         context.method_25294(trackX, trackY, trackX + 2, trackY + trackH, ColorUtil.withAlpha(-16118512, 0.8));
         double thumbH = Math.max(20.0, (double)trackH * contentHeight / (contentHeight + this.maxScroll));
         double thumbY = trackY + (trackH - thumbH) * ((double)this.scrollOffset / this.maxScroll);
         context.method_25294(trackX, (int)thumbY, trackX + 2, (int)thumbY + (int)thumbH, ColorUtil.withAlpha(-14077898, 0.8));
      }

      super.method_25394(context, mouseX, mouseY, delta);
      if (this.maxScroll > 0) {
         String hint = "Scroll to see more";
         int hintW = this.field_22793.method_1727(hint);
         context.method_51433(this.field_22793, hint, this.field_22789 - hintW - 12, this.field_22790 - 28, ColorUtil.withAlpha(-9208960, 0.5), false);
      }
   }

   public boolean method_25421() {
      return true;
   }

   public boolean method_25401(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      this.scrollOffset -= (int)(verticalAmount * 24.0);
      if (this.scrollOffset < 0) {
         this.scrollOffset = 0;
      }

      if (this.scrollOffset > this.maxScroll) {
         this.scrollOffset = this.maxScroll;
      }

      return true;
   }

   public void method_25419() {
      BagelClient.CONFIG.setSeenVersion("1.0.0");
      this.field_22787.method_1507(null);
   }

   private static final class ChangelogLine {
      static final int TYPE_VERSION = 0;
      static final int TYPE_SECTION = 1;
      static final int TYPE_BULLET = 2;
      static final int TYPE_TEXT = 3;
      final String text;
      final int type;

      ChangelogLine(String text, int type) {
         this.text = text;
         this.type = type;
      }
   }
}
