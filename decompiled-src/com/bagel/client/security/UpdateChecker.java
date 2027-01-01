package com.bagel.client.security;

import com.bagel.client.BagelClient;
import com.bagel.client.util.EncryptedStrings;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public final class UpdateChecker {
   private static final long CHECK_INTERVAL_MS = 300000L;
   private static final long INITIAL_DELAY_MS = 10000L;
   private static volatile boolean updateAvailable = false;
   private static volatile String latestVersion = null;
   private static volatile String latestJarHash = null;
   private static long lastCheckMs = 0L;
   private static boolean firstCheckDone = false;

   private UpdateChecker() {
   }

   public static boolean isUpdateAvailable() {
      return updateAvailable;
   }

   public static String getLatestVersion() {
      return latestVersion;
   }

   public static String getLatestJarHash() {
      return latestJarHash;
   }

   public static void tick(String mcVersion) {
      long now = System.currentTimeMillis();
      if (!firstCheckDone) {
         if (now - BagelClient.STARTUP_MS >= 10000L) {
            firstCheckDone = true;
            lastCheckMs = now;
            checkAsync(mcVersion);
         }
      } else {
         if (now - lastCheckMs > 300000L) {
            lastCheckMs = now;
            checkAsync(mcVersion);
         }
      }
   }

   private static void checkAsync(String mcVersion) {
      Thread t = new Thread(() -> doCheck(mcVersion), "bagel-update-checker");
      t.setDaemon(true);
      t.start();
   }

   private static void doCheck(String mcVersion) {
      try {
         String urlStr = EncryptedStrings.AUTH_URL() + "/api/v1/latest-version?mc_version=" + mcVersion;
         URL url = new URL(urlStr);
         HttpURLConnection conn = SecureHttp.open(url);
         conn.setRequestMethod("GET");
         conn.setConnectTimeout(5000);
         conn.setReadTimeout(5000);
         int code = conn.getResponseCode();
         if (code != 200) {
            return;
         }

         Scanner s = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8);

         String resp;
         try {
            s.useDelimiter("\\A");
            resp = s.hasNext() ? s.next() : "";
         } catch (Throwable var12) {
            try {
               s.close();
            } catch (Throwable var11) {
               var12.addSuppressed(var11);
            }

            throw var12;
         }

         s.close();
         JsonObject json = JsonParser.parseString(resp).getAsJsonObject();
         if (!json.has("ok") || !json.get("ok").getAsBoolean()) {
            return;
         }

         if (!json.has("latest") || json.get("latest").isJsonNull()) {
            return;
         }

         JsonObject latest = json.getAsJsonObject("latest");
         String remoteVersion = latest.has("version") ? latest.get("version").getAsString() : null;
         String remoteHash = latest.has("jar_hash") ? latest.get("jar_hash").getAsString() : null;
         if (remoteVersion == null) {
            return;
         }

         if (isNewer(remoteVersion, "1.0.0")) {
            updateAvailable = true;
            latestVersion = remoteVersion;
            latestJarHash = remoteHash;
            BagelClient.LOGGER.info("[UpdateChecker] Update available: {} (current: {})", remoteVersion, "1.0.0");
            if (BagelClient.TOASTS != null && BagelClient.MC.field_1724 != null) {
            }
         } else {
            updateAvailable = false;
            latestVersion = null;
            latestJarHash = null;
         }
      } catch (Exception e) {
         BagelClient.LOGGER.debug("[UpdateChecker] Check failed: {}", e.getMessage());
      }
   }

   private static boolean isNewer(String remote, String local) {
      try {
         String[] r = remote.split("\\.");
         String[] l = local.split("\\.");
         int max = Math.max(r.length, l.length);

         for (int i = 0; i < max; i++) {
            int rv = i < r.length ? Integer.parseInt(r[i]) : 0;
            int lv = i < l.length ? Integer.parseInt(l[i]) : 0;
            if (rv > lv) {
               return true;
            }

            if (rv < lv) {
               return false;
            }
         }

         return false;
      } catch (Exception e) {
         return false;
      }
   }
}
