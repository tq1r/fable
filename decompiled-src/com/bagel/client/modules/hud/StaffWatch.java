package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.TextSetting;
import com.bagel.client.toast.Toast;
import com.bagel.client.util.NameSanitizer;
import com.bagel.client.util.StaffRankMatcher;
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
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;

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
   private final CheckboxSetting reload = new CheckboxSetting("Reload File", "Re-read bagel-staff-watch.txt. Uncheck after.", false);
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
   private static final Path WATCH_FILE = Paths.get("bagel-staff-watch.txt");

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
      BagelClient.EVENTS.add(GuiRenderListener.class, this);
      BagelClient.EVENTS.add(UpdateListener.class, this);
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
         BagelClient.LOGGER.info("[StaffWatch] Added player: {}", clean);
      }
   }

   public void removePlayer(String name) {
      String clean;
      if (name != null && this.watchedPlayers.remove(clean = name.trim().toLowerCase())) {
         this.saveWatchFile();
         this.updateRemoveCycle();
         this.currentlyOnline.remove(clean);
         this.currentlyVanished.remove(clean);
         BagelClient.LOGGER.info("[StaffWatch] Removed player: {}", clean);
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
            BagelClient.LOGGER.info("[StaffWatch] Created template watch file at {}", WATCH_FILE.toAbsolutePath());
         } catch (IOException e) {
            BagelClient.LOGGER.warn("[StaffWatch] Failed to create template file: {}", e.getMessage());
         }
      } else {
         try {
            for (String line : Files.readAllLines(WATCH_FILE)) {
               String trimmed = line.trim();
               if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                  this.watchedPlayers.add(trimmed.toLowerCase());
               }
            }

            BagelClient.LOGGER.info("[StaffWatch] Loaded {} watched players from {}", this.watchedPlayers.size(), WATCH_FILE.toAbsolutePath());
         } catch (IOException e) {
            BagelClient.LOGGER.warn("[StaffWatch] Failed to read watch file: {}", e.getMessage());
         }

         this.updateRemoveCycle();
      }
   }

   private void saveWatchFile() {
      try {
         StringBuilder sb = new StringBuilder();
         sb.append("# Staff Watch list — managed by Bagel Client\n");
         sb.append("# Add/remove players via the settings drawer or edit this file directly\n");
         sb.append("# Toggle the module off/on to reload from this file\n\n");

         for (String name : this.watchedPlayers) {
            sb.append(name).append("\n");
         }

         Files.writeString(WATCH_FILE, sb.toString());
      } catch (IOException e) {
         BagelClient.LOGGER.warn("[StaffWatch] Failed to save watch file: {}", e.getMessage());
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

      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.method_1562() != null) {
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

            for (PlayerListEntry entry : BagelClient.MC.method_1562().method_2880()) {
               String display = null;
               if (entry.method_2971() != null) {
                  display = entry.method_2971().getString();
               } else if (entry.method_2966() != null && entry.method_2966().getName() != null) {
                  display = entry.method_2966().getName();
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
                  String displayName = entry.method_2971() != null
                     ? entry.method_2971().getString()
                     : (entry.method_2966() != null && entry.method_2966().getName() != null ? entry.method_2966().getName() : lowerName);
                  StringBuilder fullText = new StringBuilder();
                  Team team = null;

                  try {
                     team = entry.method_2955();
                  } catch (Throwable var19) {
                  }

                  if (team != null) {
                     Text prefix = team.method_1144();
                     Text suffix = team.method_1136();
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
                        BagelClient.TOASTS.add(Toast.detected(NameSanitizer.sanitizePlayerName(displayName), label + " detected"));
                     }

                     this.updateRemoveCycle();
                  }
               }
            }

            HashSet<String> visibleEntities = new HashSet<>();
            if (BagelClient.MC.field_1687 != null) {
               for (PlayerEntity entity : BagelClient.MC.field_1687.method_18456()) {
                  if (entity != BagelClient.MC.field_1724) {
                     visibleEntities.add(entity.method_5477().getString().toLowerCase());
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
                     BagelClient.TOASTS.add(Toast.detected(NameSanitizer.sanitizePlayerName(watched), "Staff joined"));
                  }
               }

               if (!isOnline && wasOnline) {
                  this.currentlyOnline.remove(watched);
                  this.currentlyVanished.remove(watched);
                  if (this.showToast.isChecked()) {
                     BagelClient.TOASTS.add(new Toast("Staff Watch", NameSanitizer.sanitizePlayerName(watched) + " left", Toast.Tone.INFO));
                  }
               }

               if (isOnline && !isVisible && BagelClient.MC.field_1687 != null) {
                  if (!wasVanished) {
                     this.currentlyVanished.add(watched);
                     if (this.vanishAlerts.isChecked() && this.showToast.isChecked()) {
                        BagelClient.TOASTS.add(Toast.detected(NameSanitizer.sanitizePlayerName(watched), "Vanished (in tab, not visible)"));
                     }
                  }
               } else if (isVisible && wasVanished) {
                  this.currentlyVanished.remove(watched);
                  if (this.vanishAlerts.isChecked() && this.showToast.isChecked()) {
                     BagelClient.TOASTS.add(Toast.activated(NameSanitizer.sanitizePlayerName(watched)));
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
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         if (!BagelClient.isDebugHudOpen()) {
            DrawContext ctx = event.context;
            int[] _pos = this.resolvePosition(
               BagelClient.MC.method_22683().method_4486() - 4, HudLayout.claim(HudLayout.Anchor.TOP_RIGHT, Math.max(20, this.watchedPlayers.size() * 12 + 16))
            );
            int y = _pos[1];
            int x = _pos[0];
            String header = "STAFF WATCH  " + this.currentlyOnline.size() + "/" + this.watchedPlayers.size();
            int headerWidth = BagelClient.MC.field_1772.method_1727(header);
            ctx.method_51433(BagelClient.MC.field_1772, header, x - headerWidth, y, -5723984, false);
            y += 12;

            for (String name : this.watchedPlayers) {
               boolean online = this.currentlyOnline.contains(name);
               boolean vanished = this.currentlyVanished.contains(name);
               boolean inRenderDistance = false;
               if (online && !vanished && BagelClient.MC.field_1687 != null) {
                  for (PlayerEntity entity : BagelClient.MC.field_1687.method_18456()) {
                     if (entity.method_5477().getString().equalsIgnoreCase(name)) {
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
               int lineWidth = BagelClient.MC.field_1772.method_1727(line);
               ctx.method_51433(BagelClient.MC.field_1772, line, x - lineWidth, y, color, false);
               y += 12;
            }

            int hudWidth = BagelClient.MC.field_1772.method_1727(header) + 8;
            int hudHeight = this.watchedPlayers.size() * 12 + 16;
            HudEditor.registerBounds(this, x - hudWidth, y - hudHeight, hudWidth, hudHeight);
         }
      }
   }
}
