package com.bagel.client.util;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class StaffRankMatcher {
   public static final String DEFAULT_RANK_KEYWORDS = "owner, co-owner, founder, admin, administrator, manager, developer, dev, sr-mod, srmod, mod, moderator, jr-mod, jrmod, trial-mod, helper, staff, support";
   public static final String DEFAULT_STAFF_SYMBOLS = "★☆✦✧✩✪✫✬✭✮✯✰✵✶✷✸✹✺⭐";
   private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ";
   private static final String ASCII_LOWER = "abcdefghijklmnopqrstuvwyz";

   private StaffRankMatcher() {
   }

   public static boolean isStaffSymbol(int codepoint, String symbols) {
      return symbols != null && !Character.isWhitespace(codepoint) && symbols.indexOf(codepoint) >= 0;
   }

   public static String normalize(String input) {
      if (input == null) {
         return "";
      }

      String stripped = input.replaceAll("§.", "");
      String normalized = Normalizer.normalize(stripped, Form.NFKC);
      StringBuilder sb = new StringBuilder(normalized.length());

      for (int i = 0; i < normalized.length(); i++) {
         char c = normalized.charAt(i);
         int idx = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ".indexOf(c);
         sb.append(idx >= 0 ? "abcdefghijklmnopqrstuvwyz".charAt(idx) : c);
      }

      return sb.toString().toLowerCase(Locale.ROOT);
   }

   public static Set<String> parseKeywords(String input) {
      LinkedHashSet<String> result = new LinkedHashSet<>();
      if (input == null) {
         return result;
      }

      for (String token : input.split("[,|]")) {
         String normalized = normalize(token).replaceAll("[^a-z0-9]", "");
         if (!normalized.isEmpty()) {
            result.add(normalized);
         }
      }

      return result;
   }

   public static String findRankKeyword(String playerName, String displayText, Set<String> keywords) {
      String normalizedDisplay = normalize(displayText);
      String normalizedName = normalize(playerName);
      if (!normalizedName.isEmpty()) {
         normalizedDisplay = normalizedDisplay.replace(normalizedName, " ");
      }

      List<String> candidates = new ArrayList<>();

      for (String token : normalizedDisplay.split("[^a-z0-9.\\-]+")) {
         if (!token.isEmpty()) {
            candidates.add(token.replaceAll("[.\\-]", ""));

            for (String sub : token.split("[.\\-]+")) {
               if (!sub.isEmpty()) {
                  candidates.add(sub);
               }
            }
         }
      }

      for (String keyword : keywords) {
         if (candidates.contains(keyword)) {
            return keyword;
         }
      }

      return null;
   }

   public static String capitalize(String input) {
      return input != null && !input.isEmpty() ? Character.toUpperCase(input.charAt(0)) + input.substring(1) : "";
   }
}
