package com.bagel.client.security;

import com.bagel.client.BagelClient;
import com.bagel.client.license.LicenseManager;
import com.bagel.client.util.EncryptedStrings;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class SessionManager {
   private static final long JWT_TTL_SEC = 300L;
   private static final long REFRESH_THRESHOLD_SEC = 60L;
   private static final long OFFLINE_GRACE_MS = 21600000L;
   private static final long HEARTBEAT_INTERVAL_MS = 60000L;
   private static String sessionToken = null;
   private static long sessionExpiresAt = 0L;
   private static long lastHeartbeat = 0L;
   private static long lastRefreshAttempt = 0L;
   private static boolean corrupted = false;
   private static final Gson gson = new Gson();

   private SessionManager() {
   }

   public static synchronized void init() {
      loadCachedSession();
   }

   public static synchronized void tick() {
      if (!corrupted) {
         long now = System.currentTimeMillis();
         if (sessionToken != null && now / 1000L <= sessionExpiresAt - 60L) {
            if (now - lastHeartbeat > 60000L) {
               lastHeartbeat = now;
               heartbeatAsync();
            }

            if (now / 1000L % 30L == 0L) {
               AntiDebug.detect();
            }
         } else {
            if (now - lastRefreshAttempt > 5000L) {
               lastRefreshAttempt = now;
               refreshAsync();
            }
         }
      }
   }

   public static synchronized boolean isSessionValid() {
      if (corrupted) {
         return false;
      } else {
         return sessionToken == null ? false : System.currentTimeMillis() / 1000L < sessionExpiresAt;
      }
   }

   public static synchronized boolean isSessionUsable() {
      if (corrupted) {
         return false;
      }

      if (sessionToken == null) {
         return false;
      }

      long age = System.currentTimeMillis() - (sessionExpiresAt * 1000L - 300000L);
      return age < 21600000L;
   }

   public static synchronized String getToken() {
      return corrupted ? null : sessionToken;
   }

   public static synchronized void corruptSession() {
      corrupted = true;
      sessionToken = "CORRUPTED";
      sessionExpiresAt = 0L;
      BagelClient.LOGGER.error("[SessionManager] Session corrupted by security alert");
   }

   private static void refreshAsync() {
      Thread t = new Thread(SessionManager::doRefresh, "bagel-session-refresh");
      t.setDaemon(true);
      t.start();
   }

   private static void doRefresh() {
      try {
         String key = getCachedKey();
         String hwid = getCachedHwid();
         if (key == null || hwid == null) {
            BagelClient.LOGGER.warn("[SessionManager] No key/HWID — can't refresh");
            return;
         }

         String jarHash = JarIntegrity.getJarHash();
         String body = gson.toJson(Map.of("key", key, "hwid", hwid, "jar_hash", jarHash));
         long ts = System.currentTimeMillis() / 1000L;
         String nonce = randomNonce();
         String sig = signRequest("POST", EncryptedStrings.SESSION_PATH(), ts, nonce, body, EncryptedStrings.CLIENT_HMAC_SECRET());
         URL url = new URL(EncryptedStrings.AUTH_URL() + EncryptedStrings.SESSION_PATH());
         HttpURLConnection conn = SecureHttp.open(url);
         conn.setRequestMethod("POST");
         conn.setConnectTimeout(8000);
         conn.setReadTimeout(8000);
         conn.setRequestProperty("Content-Type", "application/json");
         conn.setRequestProperty(EncryptedStrings.LICENSE_HEADER_SIG(), sig);
         conn.setRequestProperty(EncryptedStrings.LICENSE_HEADER_TS(), String.valueOf(ts));
         conn.setRequestProperty(EncryptedStrings.LICENSE_HEADER_NONCE(), nonce);
         conn.setDoOutput(true);

         try (OutputStream os = conn.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
         }

         int code = conn.getResponseCode();

         String resp;
         try (Scanner s = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8)) {
            s.useDelimiter("\\A");
            resp = s.hasNext() ? s.next() : "";
         } catch (Exception e) {
            try (Scanner s2 = new Scanner(conn.getErrorStream(), StandardCharsets.UTF_8)) {
               s2.useDelimiter("\\A");
               resp = s2.hasNext() ? s2.next() : "";
            } catch (Exception e2) {
               resp = "";
            }
         }

         handleRefreshResponse(code, resp);
      } catch (Exception e) {
         BagelClient.LOGGER.warn("[SessionManager] Refresh failed: {}", e.getMessage());
      }
   }

   private static synchronized void handleRefreshResponse(int code, String resp) {
      try {
         JsonObject json = JsonParser.parseString(resp).getAsJsonObject();
         boolean ok = json.has("ok") && json.get("ok").getAsBoolean();
         if (ok && code == 200) {
            sessionToken = json.get("session_token").getAsString();
            sessionExpiresAt = json.has("expires_at") && !json.get("expires_at").isJsonNull()
               ? json.get("expires_at").getAsLong()
               : System.currentTimeMillis() / 1000L + 300L;
            saveCachedSession();
            BagelClient.LOGGER.info("[SessionManager] Session established (expires {})", sessionExpiresAt);
         } else {
            String err = json.has("error") ? json.get("error").getAsString() : "";
            BagelClient.LOGGER.warn("[SessionManager] Refresh rejected: {}", err);
            if ("hwid_mismatch".equals(err)) {
               sessionToken = null;
               sessionExpiresAt = 0L;
               saveCachedSession();
               BagelClient.LOGGER.warn("[SessionManager] Session cleared on hwid_mismatch (no local bypass)");
            }
         }
      } catch (Exception e) {
         BagelClient.LOGGER.error("[SessionManager] Failed to parse refresh response", e);
      }
   }

   public static synchronized void clearSessionOnRejection() {
      sessionToken = null;
      sessionExpiresAt = 0L;
      saveCachedSession();
   }

   private static void heartbeatAsync() {
      Thread t = new Thread(SessionManager::doHeartbeat, "bagel-heartbeat");
      t.setDaemon(true);
      t.start();
   }

   private static void doHeartbeat() {
      try {
         URL url = new URL(EncryptedStrings.AUTH_URL() + EncryptedStrings.HEARTBEAT_PATH());
         HttpURLConnection conn = SecureHttp.open(url);
         conn.setRequestMethod("POST");
         conn.setConnectTimeout(5000);
         conn.setReadTimeout(5000);
         conn.setRequestProperty("Authorization", "Bearer " + sessionToken);
         conn.setRequestProperty("Content-Type", "application/json");
         conn.setDoOutput(true);
         String body = buildHeartbeatBody();

         try (OutputStream os = conn.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
         }

         int code = conn.getResponseCode();
         if (code == 401 || code == 403) {
            sessionExpiresAt = 0L;
            BagelClient.LOGGER.warn("[SessionManager] Heartbeat rejected ({}), forcing refresh", code);
         }
      } catch (Exception var8) {
      }
   }

   private static String buildHeartbeatBody() {
      try {
         JsonObject o = new JsonObject();
         o.addProperty("mc_version", "1.21");
         if (BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
            o.addProperty("x", BagelClient.MC.field_1724.method_23317());
            o.addProperty("y", BagelClient.MC.field_1724.method_23318());
            o.addProperty("z", BagelClient.MC.field_1724.method_23321());

            try {
               String dim = BagelClient.MC.field_1687.method_27983().method_29177().toString();
               o.addProperty("dimension", dim);
            } catch (Exception var2) {
            }

            try {
               if (BagelClient.MC.method_1562() != null && BagelClient.MC.method_1562().method_45734() != null) {
                  o.addProperty("server_ip", BagelClient.MC.method_1562().method_45734().field_3761);
               } else if (BagelClient.MC.method_1496()) {
                  o.addProperty("server_ip", "singleplayer");
               }
            } catch (Exception var3) {
            }
         }

         return new Gson().toJson(o);
      } catch (Exception e) {
         return "{}";
      }
   }

   private static void loadCachedSession() {
      try {
         Path cacheFile = Paths.get(EncryptedStrings.SESSION_CACHE_FILE());
         if (!Files.exists(cacheFile)) {
            return;
         }

         JsonObject json = JsonParser.parseString(Files.readString(cacheFile)).getAsJsonObject();
         String token = json.has("token") ? json.get("token").getAsString() : null;
         long expires = json.has("expires_at") ? json.get("expires_at").getAsLong() : 0L;
         if (token != null && expires > System.currentTimeMillis() / 1000L) {
            sessionToken = token;
            sessionExpiresAt = expires;
            BagelClient.LOGGER.info("[SessionManager] Loaded cached session (expires {})", expires);
         }
      } catch (Exception e) {
         BagelClient.LOGGER.warn("[SessionManager] Failed to load cached session: {}", e.getMessage());
      }
   }

   private static void saveCachedSession() {
      try {
         JsonObject json = new JsonObject();
         json.addProperty("token", sessionToken);
         json.addProperty("expires_at", sessionExpiresAt);
         Files.writeString(Paths.get(EncryptedStrings.SESSION_CACHE_FILE()), json.toString());
      } catch (Exception e) {
         BagelClient.LOGGER.warn("[SessionManager] Failed to save cached session: {}", e.getMessage());
      }
   }

   private static String getCachedKey() {
      try {
         Path keyFile = Paths.get(EncryptedStrings.KEY_FILE_NAME());
         return !Files.exists(keyFile) ? null : Files.readString(keyFile).trim();
      } catch (Exception e) {
         return null;
      }
   }

   private static String getCachedHwid() {
      try {
         return LicenseManager.generateHwidPublic();
      } catch (Exception e) {
         return "fallback_" + Integer.toHexString(new Random().nextInt());
      }
   }

   private static String signRequest(String method, String path, long ts, String nonce, String body, String secret) throws Exception {
      String payload = method.toUpperCase() + "\n" + path + "\n" + ts + "\n" + nonce + "\n" + (body == null ? "" : body);
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      byte[] sig = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
      StringBuilder hex = new StringBuilder();

      for (byte b : sig) {
         hex.append(String.format("%02x", b));
      }

      return hex.toString();
   }

   private static String randomNonce() {
      byte[] b = new byte[8];
      new Random().nextBytes(b);
      StringBuilder hex = new StringBuilder();

      for (byte x : b) {
         hex.append(String.format("%02x", x));
      }

      return hex.toString();
   }
}
