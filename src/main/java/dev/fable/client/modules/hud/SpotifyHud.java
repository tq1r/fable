package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.gui.ClickGui;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.SpotifyArtCache;
import dev.fable.client.util.SpotifyService;
import dev.fable.client.util.SpotifyState;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;

public final class SpotifyHud extends HudModule {
   private static final int W = 200;
   private static final int H = 38;
   private int x = 4;
   private int y = 100;

   public SpotifyHud() {
      super("Spotify HUD", "Shows currently playing Spotify song.");
      FableClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         SpotifyService svc = SpotifyService.get();
         if (svc.getState() != SpotifyState.NOT_RUNNING && svc.getState() != SpotifyState.INACTIVE) {
            SpotifyArtCache.checkForUpdate(svc.artUrl, svc.artVersion);
            Identifier artId = SpotifyArtCache.getTextureId();
            DrawContext ctx = event.context;
            int[] customPos = HudEditor.getCustomPosition(this.getName());
            if (customPos != null) {
               this.x = customPos[0];
               this.y = customPos[1];
            } else if (this.customPos.isChecked()) {
               this.x = (int)this.posX.getValue();
               this.y = (int)this.posY.getValue();
            }

            String song = svc.songName.isEmpty() ? "NONE PLAYING" : svc.songName;
            String artist = svc.artist.isEmpty() ? "" : svc.artist;
            int songW = FableClient.MC.textRenderer.getWidth(song);
            int artistW = artist.isEmpty() ? 0 : FableClient.MC.textRenderer.getWidth(artist);
            int textW = Math.max(songW, artistW);
            int panelW = Math.max(132, Math.min(260, textW + 16 + (artId != null ? 34 : 0)));
            fillRounded(ctx, this.x, this.y + 1, panelW, 38, 4, ColorUtil.withAlpha(0, 0.3));
            fillRounded(ctx, this.x, this.y, panelW, 38, 4, ColorUtil.withAlpha(ClickGui.PANEL, 0.92));
            ctx.fill(this.x + 2, this.y, this.x + panelW - 2, this.y + 1, ColorUtil.withAlpha(ClickGui.CREAM, 0.5));
            int artSize = 28;
            int artX = this.x + 6;
            int artY = this.y + (38 - artSize) / 2;
            int textX = this.x + 8;
            if (artId != null) {
               ctx.drawTexture(RenderPipelines.GUI_TEXTURED, artId, artX, artY, 0.0F, 0.0F, artSize, artSize, artSize, artSize);
               textX = artX + artSize + 6;
            }

            int textW2 = panelW - (textX - this.x) - 8;
            if (artId == null) {
               textX = this.x + 8;
               textW2 = panelW - 16;
            }

            String displaySong = this.truncate(song, textW2);
            ctx.drawText(FableClient.MC.textRenderer, displaySong, textX, this.y + 6, ColorUtil.withAlpha(ClickGui.CREAM, 0.95), false);
            if (!artist.isEmpty()) {
               String displayArtist = this.truncate(artist, textW2);
               ctx.drawText(FableClient.MC.textRenderer, displayArtist, textX, this.y + 19, ColorUtil.withAlpha(ClickGui.MUTED, 0.8), false);
            }

            if (svc.isPlaying) {
               long now = System.currentTimeMillis();

               for (int i = 0; i < 3; i++) {
                  float wave = (float)Math.sin(now / 300.0 + i * 1.2) * 0.5F + 0.5F;
                  int barH = 2 + (int)(wave * 5.0);
                  int barX = textX + i * 5;
                  int barY = this.y + 38 - 8 - barH / 2;
                  fillRounded(ctx, barX, barY, 3, barH, 1, ColorUtil.withAlpha(ClickGui.CREAM, 0.8));
               }
            }

            fillRounded(ctx, this.x + 4, this.y + 38 - 3, panelW - 8, 2, 1, ColorUtil.withAlpha(ClickGui.CREAM, svc.isPlaying ? 0.3 : 0.12));
            HudEditor.registerBounds(this, this.x, this.y, panelW, 38);
         }
      }
   }

   private String truncate(String s, int maxW) {
      if (FableClient.MC.textRenderer.getWidth(s) <= maxW) {
         return s;
      }

      for (int i = s.length() - 1; i > 0; i--) {
         String truncated = s.substring(0, i) + "…";
         if (FableClient.MC.textRenderer.getWidth(truncated) <= maxW) {
            return truncated;
         }
      }

      return "…";
   }

   private static void fillRounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      if (r <= 0) {
         ctx.fill(x, y, x + w, y + h, color);
      } else {
         for (int row = 0; row < h; row++) {
            int xS = x;
            int xE = x + w;
            if (row < r) {
               int i = r - row;
               xS = x + i;
               xE = x + w - i;
            }

            if (row >= h - r) {
               int i = row - (h - r) + 1;
               xS = x + i;
               xE = x + w - i;
            }

            if (xS < xE) {
               ctx.fill(xS, y + row, xE, y + row + 1, color);
            }
         }
      }
   }
}
