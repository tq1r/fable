package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.TextSetting;
import dev.fable.client.toast.Toast;
import dev.fable.client.util.NameSanitizer;
import dev.fable.client.util.StaffRankMatcher;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.scoreboard.Team;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

public final class StaffWatch extends HudModule implements GuiRenderListener, UpdateListener {
   private final CycleSetting detectMode = new CycleSetting(
      "Detect", "Auto-detect staff from tab ranks and symbols, from your names list, or both.", new String[]{"Auto + Names", "Auto", "Names"}, 0
   );
   private final TextSetting rankKeywords = new TextSetting(
      "Rank Keywords",
      "Rank words that mark staff in tab names/prefixes (comma-separated, case-insensitive).",
      "owner, co-owner, founder, admin, administrator, manager, developer, dev, sr-mod, srmod, mod, moderator, jr-mod, jrmod, trial-mod, helper, staff, support",
      512
   );
   private final TextSetting staffSymbols = new TextSetting(
      "Staff Symbols", "Symbols in tab names that mark staff (DonutSMP uses coloured stars). Shown in their colour.", "★☆✦✧✩✪✫✬✭✮✯✰✵✶✷✸✹✺⭐", 64
   );
   private final CheckboxSetting alertOnDetect = new CheckboxSetting("Alert", "Toast when a staff member comes online (DETECTED tone).", true);
   private final CheckboxSetting showToast = new CheckboxSetting("Toasts", "Show toast notifications on status change.", true);
   private final CheckboxSetting vanishAlerts = new CheckboxSetting("Vanish Alerts", "Alert when a watched player appears to be vanished.", true);
   private final CheckboxSetting reload = new CheckboxSetting("Reload File", "Re-read fable-staff-watch.txt. Uncheck after.", false);
   private final CycleSetting removePlayer = new CycleSetting("Remove Player", "Select a player to remove from the watch list.", new String[]{"(none)"}, 0);
   private final Set<String> watchedPlayers = new LinkedHashSet<>();
   private final Set<String> currentlyOnline = new HashSet<>();
   private final Set<String> currentlyVanished = new HashSet<>();
   private Set<String> cachedRankKeywords = StaffRankMatcher.parseKeywords(
      "owner, co-owner, founder, admin, administrator, manager, developer, dev, sr-mod, srmod, mod, moderator, jr-mod, jrmod, trial-mod, helper, staff, support"
   );
   private String cachedRankKeywordsRaw = "owner, co-owner, founder, admin, administrator, manager, developer, dev, sr-mod, srmod, mod, moderator, jr-mod, jrmod, trial-mod, helper, staff, support";
   private String cachedStaffSymbolsRaw = "★☆✦✧✩✪✫✬✭✮✯✰✵✶✷✸✹✺⭐";
   private int tickCounter = 0;
   private static final Path WATCH_FILE = Paths.get("fable-staff-watch.txt");

   public StaffWatch() {
      super("Staff Watch", "Track staff (auto-detected from tab ranks/symbols + manual names) and get alerted on join, leave, or vanish.");
      this.addSetting(this.detectMode);
      this.addSetting(this.rankKeywords);
      this.addSetting(this.staffSymbols);
      this.addSetting(this.alertOnDetect);
      this.addSetting(this.showToast);
      this.addSetting(this.vanishAlerts);
      this.addSetting(this.reload);
      this.addSetting(this.removePlayer);
      FableClient.EVENTS.add(GuiRenderListener.class, this);
      FableClient.EVENTS.add(UpdateListener.class, this);
   }

   @Override
   protected void onEnable() {
      this.loadWatchFile();
      this.updateRemoveCycle();
   }

   public void addPlayer(String name) {
      String clean;
      if (name != null && !name.trim().isEmpty() && !this.watchedPlayers.contains(clean = name.trim().toLowerCase())) {
         this.watchedPlayers.add(clean);
         this.saveWatchFile();
         this.updateRemoveCycle();
         FableClient.LOGGER.info("[StaffWatch] Added player: {}", clean);
      }
   }

   public void removePlayer(String name) {
      String clean;
      if (name != null && this.watchedPlayers.remove(clean = name.trim().toLowerCase())) {
         this.saveWatchFile();
         this.updateRemoveCycle();
         this.currentlyOnline.remove(clean);
         this.currentlyVanished.remove(clean);
         FableClient.LOGGER.info("[StaffWatch] Removed player: {}", clean);
      }
   }

   public Set<String> getWatchedPlayers() {
      return new LinkedHashSet<>(this.watchedPlayers);
   }

   private void updateRemoveCycle() {
      if (this.watchedPlayers.isEmpty()) {
         this.removePlayer.setOptions(new String[]{"(none)"}, 0);
      } else {
         String[] options = new String[this.watchedPlayers.size()];
         int i = 0;

         for (String name : this.watchedPlayers) {
            options[i++] = name;
         }

         this.removePlayer.setOptions(options, 0);
      }
   }

   private void loadWatchFile() {
      this.watchedPlayers.clear();
      if (!Files.exists(WATCH_FILE)) {
         try {
            String template = "# Staff Watch list — one player name per line\n# Lines starting with # are comments\n# Names are case-insensitive\n# You can also add/remove players from the settings drawer\n\n# Example:\n# Hausemaster\n# popbob\n";
            Files.writeString(WATCH_FILE, template);
            FableClient.LOGGER.info("[StaffWatch] Created template watch file at {}", WATCH_FILE.toAbsolutePath());
         } catch (IOException e) {
            FableClient.LOGGER.warn("[StaffWatch] Failed to create template file: {}", e.getMessage());
         }
      } else {
         try {
            for (String line : Files.readAllLines(WATCH_FILE)) {
               String trimmed = line.trim();
               if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                  this.watchedPlayers.add(trimmed.toLowerCase());
               }
            }

            FableClient.LOGGER.info("[StaffWatch] Loaded {} watched players from {}", this.watchedPlayers.size(), WATCH_FILE.toAbsolutePath());
         } catch (IOException e) {
            FableClient.LOGGER.warn("[StaffWatch] Failed to read watch file: {}", e.getMessage());
         }

         this.updateRemoveCycle();
      }
   }

   private void saveWatchFile() {
      try {
         StringBuilder sb = new StringBuilder();
         sb.append("# Staff Watch list — managed by Fable Client\n");
         sb.append("# Add/remove players via the settings drawer or edit this file directly\n");
         sb.append("# Toggle the module off/on to reload from this file\n\n");

         for (String name : this.watchedPlayers) {
            sb.append(name).append("\n");
         }

         Files.writeString(WATCH_FILE, sb.toString());
      } catch (IOException e) {
         FableClient.LOGGER.warn("[StaffWatch] Failed to save watch file: {}", e.getMessage());
      }
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.reload.isChecked()) {
         this.loadWatchFile();
         this.reload.setChecked(false);
      }

      String selected;
      if ((selected = this.removePlayer.getSelected()) != null && !selected.equals("(none)") && this.watchedPlayers.contains(selected)) {
         this.removePlayer(selected);
      }

      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.getNetworkHandler() != null) {
         this.tickCounter++;
         if (this.tickCounter >= 40) {
            this.tickCounter = 0;
            String currentKeywordsRaw = this.rankKeywords.getValue();
            if (!currentKeywordsRaw.equals(this.cachedRankKeywordsRaw)) {
               this.cachedRankKeywordsRaw = currentKeywordsRaw;
               this.cachedRankKeywords = StaffRankMatcher.parseKeywords(currentKeywordsRaw);
            }

            String currentSymbolsRaw = this.staffSymbols.getValue();
            if (!currentSymbolsRaw.equals(this.cachedStaffSymbolsRaw)) {
               this.cachedStaffSymbolsRaw = currentSymbolsRaw;
            }

            HashSet<String> currentTabList = new HashSet<>();
            Map<String, PlayerListEntry> entryByName = new HashMap<>();

            for (PlayerListEntry entry : FableClient.MC.getNetworkHandler().getPlayerList()) {
               String display = null;
               if (entry.getDisplayName() != null) {
                  display = entry.getDisplayName().getString();
               } else if (entry.getProfile() != null && entry.getProfile().getName() != null) {
                  display = entry.getProfile().getName();
               }

               if (display != null) {
                  String lower = display.toLowerCase(Locale.ROOT);
                  currentTabList.add(lower);
                  entryByName.put(lower, entry);
               }
            }

            boolean autoEnabled = !this.detectMode.isSelected("Names");
            if (autoEnabled) {
               for (Entry<String, PlayerListEntry> e : entryByName.entrySet()) {
                  String lowerName = e.getKey();
                  PlayerListEntry entry = e.getValue();
                  String displayName = entry.getDisplayName() != null
                     ? entry.getDisplayName().getString()
                     : (entry.getProfile() != null && entry.getProfile().getName() != null ? entry.getProfile().getName() : lowerName);
                  StringBuilder fullText = new StringBuilder();
                  Team team = null;

                  try {
                     team = entry.getScoreboardTeam();
                  } catch (Throwable var19) {
                  }

                  if (team != null) {
                     Text prefix = team.getPrefix();
                     Text suffix = team.getSuffix();
                     if (prefix != null) {
                        fullText.append(prefix.getString()).append(' ');
                     }

                     fullText.append(displayName);
                     if (suffix != null) {
                        fullText.append(' ').append(suffix.getString());
                     }
                  } else {
                     fullText.append(displayName);
                  }

                  String matchedRank = StaffRankMatcher.findRankKeyword(displayName, fullText.toString(), this.cachedRankKeywords);
                  int matchedSymbol = -1;
                  if (!this.cachedStaffSymbolsRaw.isEmpty()) {
                     for (int i = 0; i < fullText.length(); i++) {
                        int cp = fullText.codePointAt(i);
                        if (StaffRankMatcher.isStaffSymbol(cp, this.cachedStaffSymbolsRaw)) {
                           matchedSymbol = cp;
                           break;
                        }
                     }
                  }

                  if ((matchedRank != null || matchedSymbol != -1) && this.watchedPlayers.add(lowerName)) {
                     if (this.alertOnDetect.isChecked() && this.showToast.isChecked()) {
                        String label = matchedRank != null ? StaffRankMatcher.capitalize(matchedRank) : "Staff";
                        FableClient.TOASTS.add(Toast.detected(NameSanitizer.sanitizePlayerName(displayName), label + " detected"));
                     }

                     this.updateRemoveCycle();
                  }
               }
            }

            HashSet<String> visibleEntities = new HashSet<>();
            if (FableClient.MC.world != null) {
               for (PlayerEntity entity : FableClient.MC.world.getPlayers()) {
                  if (entity != FableClient.MC.player) {
                     visibleEntities.add(entity.getName().getString().toLowerCase());
                  }
               }
            }

            for (String watched : this.watchedPlayers) {
               boolean wasOnline = this.currentlyOnline.contains(watched);
               boolean isOnline = currentTabList.contains(watched);
               boolean isVisible = visibleEntities.contains(watched);
               boolean wasVanished = this.currentlyVanished.contains(watched);
               if (isOnline && !wasOnline) {
                  this.currentlyOnline.add(watched);
                  if (this.showToast.isChecked()) {
                     FableClient.TOASTS.add(Toast.detected(NameSanitizer.sanitizePlayerName(watched), "Staff joined"));
                  }
               }

               if (!isOnline && wasOnline) {
                  this.currentlyOnline.remove(watched);
                  this.currentlyVanished.remove(watched);
                  if (this.showToast.isChecked()) {
                     FableClient.TOASTS.add(new Toast("Staff Watch", NameSanitizer.sanitizePlayerName(watched) + " left", Toast.Tone.INFO));
                  }
               }

               if (isOnline && !isVisible && FableClient.MC.world != null) {
                  if (!wasVanished) {
                     this.currentlyVanished.add(watched);
                     if (this.vanishAlerts.isChecked() && this.showToast.isChecked()) {
                        FableClient.TOASTS.add(Toast.detected(NameSanitizer.sanitizePlayerName(watched), "Vanished (in tab, not visible)"));
                     }
                  }
               } else if (isVisible && wasVanished) {
                  this.currentlyVanished.remove(watched);
                  if (this.vanishAlerts.isChecked() && this.showToast.isChecked()) {
                     FableClient.TOASTS.add(Toast.activated(NameSanitizer.sanitizePlayerName(watched)));
                  }
               } else if (!isOnline && wasVanished) {
                  this.currentlyVanished.remove(watched);
               }
            }

            this.currentlyOnline.retainAll(currentTabList);
         }
      }
   }

   @Override
   public void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         if (!FableClient.isDebugHudOpen()) {
            DrawContext ctx = event.context;
            int[] _pos = this.resolvePosition(
               FableClient.MC.getWindow().getScaledWidth() - 4, HudLayout.claim(HudLayout.Anchor.TOP_RIGHT, Math.max(20, this.watchedPlayers.size() * 12 + 16))
            );
            int y = _pos[1];
            int x = _pos[0];
            String header = "STAFF WATCH  " + this.currentlyOnline.size() + "/" + this.watchedPlayers.size();
            int headerWidth = FableClient.MC.textRenderer.getWidth(header);
            ctx.drawText(FableClient.MC.textRenderer, header, x - headerWidth, y, -5723984, false);
            y += 12;

            for (String name : this.watchedPlayers) {
               boolean online = this.currentlyOnline.contains(name);
               boolean vanished = this.currentlyVanished.contains(name);
               boolean inRenderDistance = false;
               if (online && !vanished && FableClient.MC.world != null) {
                  for (PlayerEntity entity : FableClient.MC.world.getPlayers()) {
                     if (entity.getName().getString().equalsIgnoreCase(name)) {
                        inRenderDistance = true;
                        break;
                     }
                  }
               }

               int color;
               String status;
               if (!online) {
                  status = "[OFF]";
                  color = -9934736;
               } else if (vanished) {
                  status = "[VANISH]";
                  color = -38037;
               } else if (inRenderDistance) {
                  status = "[NEAR]";
                  color = -11870592;
               } else {
                  status = "[ON]";
                  color = -3561392;
               }

               String line = status + " " + NameSanitizer.sanitizePlayerName(name);
               int lineWidth = FableClient.MC.textRenderer.getWidth(line);
               ctx.drawText(FableClient.MC.textRenderer, line, x - lineWidth, y, color, false);
               y += 12;
            }

            int hudWidth = FableClient.MC.textRenderer.getWidth(header) + 8;
            int hudHeight = this.watchedPlayers.size() * 12 + 16;
            HudEditor.registerBounds(this, x - hudWidth, y - hudHeight, hudWidth, hudHeight);
         }
      }
   }
}
