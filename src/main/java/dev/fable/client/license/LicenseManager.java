package dev.fable.client.license;

import dev.fable.client.FableClient;
import dev.fable.client.module.Module;
import dev.fable.client.security.SecureHttp;
import dev.fable.client.security.SessionManager;
import dev.fable.client.util.EncryptedStrings;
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
import java.util.ArrayList;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LicenseManager {
   private static final Logger LOGGER = LoggerFactory.getLogger("fable-license");
   private static String AUTH_URL_CACHE;
   private static String CLIENT_HMAC_SECRET_CACHE;
   private static final long CACHE_TTL_MS = 21600000L;
   private static final int HTTP_TIMEOUT_MS = 8000;
   private static final Gson gson = new Gson();

   // Personal build: every license check passes locally. No key file is
   // required, no validation request is sent, the singleplayer gate never
   // fires, and the session loop (refresh, 60s heartbeat with position/
   // dimension/server IP, update check) is skipped entirely. Flip to false
   // to restore the full key/HMAC/session flow against the auth server
   // unchanged.
   public static final boolean PERSONAL_MODE = true;

   private LicenseManager.LicenseState state = LicenseManager.LicenseState.UNKNOWN;
   private String cachedKey;
   private String cachedHwid;
   private long cachedAt;
   private String cachedMessage = "";
   private static LicenseManager instance;

   private static String AUTH_URL() {
      if (AUTH_URL_CACHE == null) {
         AUTH_URL_CACHE = EncryptedStrings.AUTH_URL();
      }

      return AUTH_URL_CACHE;
   }

   private static String CLIENT_HMAC_SECRET() {
      if (CLIENT_HMAC_SECRET_CACHE == null) {
         CLIENT_HMAC_SECRET_CACHE = EncryptedStrings.CLIENT_HMAC_SECRET();
      }

      return CLIENT_HMAC_SECRET_CACHE;
   }

   public static synchronized LicenseManager get() {
      if (instance == null) {
         instance = new LicenseManager();
      }

      return instance;
   }

   private LicenseManager() {
   }

   public LicenseManager.LicenseState getState() {
      return this.state;
   }

   public String getMessage() {
      return this.cachedMessage;
   }

   public synchronized boolean isLicensed() {
      return SessionManager.isSessionUsable() ? true : this.state == LicenseManager.LicenseState.VALID;
   }

   public synchronized void tickSession() {
      if (PERSONAL_MODE) {
         return;
      }

      SessionManager.tick();
   }

   public synchronized void init() {
      if (PERSONAL_MODE) {
         this.state = LicenseManager.LicenseState.VALID;
         this.cachedMessage = "Personal build - license checks skipped.";
         return;
      }

      try {
         Path keyFile = keyFilePath();
         if (!Files.exists(keyFile)) {
            this.state = LicenseManager.LicenseState.NO_KEY;
            this.cachedMessage = "No license key file.";
            return;
         }

         this.cachedKey = Files.readString(keyFile).trim();
         this.cachedHwid = generateHwid();
         Path cacheFile = cacheFilePath();
         if (Files.exists(cacheFile)) {
            try {
               JsonObject cache = JsonParser.parseString(Files.readString(cacheFile)).getAsJsonObject();
               long cat = cache.has("at") ? cache.get("at").getAsLong() : 0L;
               String ck = cache.has("key") ? cache.get("key").getAsString() : "";
               String ch = cache.has("hwid") ? cache.get("hwid").getAsString() : "";
               boolean cv = cache.has("valid") && cache.get("valid").getAsBoolean();
               if (ck.equals(this.cachedKey) && ch.equals(this.cachedHwid) && System.currentTimeMillis() - cat < 21600000L) {
                  this.state = cv ? LicenseManager.LicenseState.VALID : LicenseManager.LicenseState.INVALID_KEY;
                  this.cachedAt = cat;
                  return;
               }
            } catch (Exception e) {
               LOGGER.warn("cache read failed: {}", e.getMessage());
            }
         }

         this.asyncValidate();
      } catch (Exception e) {
         LOGGER.error("license init failed", e);
         this.state = LicenseManager.LicenseState.UNREACHABLE;
      }
   }

   public synchronized void setKey(String newKey) {
      try {
         Files.writeString(keyFilePath(), newKey);
      } catch (Exception e) {
         LOGGER.warn("write key failed: {}", e.getMessage());
      }

      this.cachedKey = newKey;
      if (this.cachedHwid == null) {
         this.cachedHwid = generateHwid();
      }

      this.state = LicenseManager.LicenseState.UNKNOWN;
      this.cachedMessage = "Validating...";

      try {
         Files.deleteIfExists(cacheFilePath());
      } catch (Exception var3) {
      }

      this.asyncValidate();
   }

   private void asyncValidate() {
      if (this.cachedKey != null && this.cachedHwid != null) {
         Thread t = new Thread(this::doValidation, "fable-license-validate");
         t.setDaemon(true);
         t.start();
      }
   }

   private void doValidation() {
      try {
         String body = gson.toJson(Map.of("key", this.cachedKey, "hwid", this.cachedHwid));
         long ts = System.currentTimeMillis() / 1000L;
         String nonce = randomNonce();
         String sig = signRequest("POST", EncryptedStrings.VALIDATE_PATH(), ts, nonce, body, CLIENT_HMAC_SECRET());
         URL url = new URL(AUTH_URL() + EncryptedStrings.VALIDATE_PATH());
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

         this.handleValidationResponse(code, resp);
      } catch (Exception var24) {
         Exception e = var24;
         LOGGER.warn("license validation failed: {}", var24.getMessage());
         synchronized (this) {
            this.state = LicenseManager.LicenseState.UNREACHABLE;
            this.cachedMessage = "Backend unreachable: " + e.getMessage();
         }
      }
   }

   private void handleValidationResponse(int code, String resp) {
      synchronized (this) {
         try {
            JsonObject json = JsonParser.parseString(resp).getAsJsonObject();
            boolean ok = json.has("ok") && json.get("ok").getAsBoolean();
            String err = json.has("error") ? json.get("error").getAsString() : "";
            if (ok && code == 200) {
               this.state = LicenseManager.LicenseState.VALID;
               this.cachedMessage = "License active.";
               this.saveCache(true);
            } else if ("hwid_mismatch".equals(err)) {
               this.state = LicenseManager.LicenseState.HWID_MISMATCH;
               this.cachedMessage = "License bound to another machine (HWID mismatch).";
               this.saveCache(false);
               LOGGER.warn("License rejected: hwid_mismatch from backend (key bound to a different HWID)");
               SessionManager.clearSessionOnRejection();
            } else {
               this.state = !"expired".equals(err) && !"revoked".equals(err) && !"unknown_key".equals(err)
                  ? LicenseManager.LicenseState.UNREACHABLE
                  : LicenseManager.LicenseState.INVALID_KEY;
               if (this.state == LicenseManager.LicenseState.INVALID_KEY) {
                  this.cachedMessage = "License " + err + ".";
                  this.saveCache(false);
               } else {
                  this.cachedMessage = "Backend unreachable: " + (err.isEmpty() ? "(no error)" : err);
               }
            }

            this.cachedAt = System.currentTimeMillis();
            if (this.state != LicenseManager.LicenseState.VALID
               && this.state != LicenseManager.LicenseState.UNKNOWN
               && this.state != LicenseManager.LicenseState.UNREACHABLE) {
               this.disableAllModules();
            }
         } catch (Exception e) {
            this.state = LicenseManager.LicenseState.UNREACHABLE;
         }
      }
   }

   private void disableAllModules() {
      try {
         for (Module m : FableClient.MODULES.getModules()) {
            if (m.isEnabled()) {
               m.setEnabledSilently(false);
            }
         }
      } catch (Exception e) {
         LOGGER.error("disable modules failed", e);
      }
   }

   private void saveCache(boolean valid) {
      try {
         JsonObject cache = new JsonObject();
         cache.addProperty("at", System.currentTimeMillis());
         cache.addProperty("key", this.cachedKey);
         cache.addProperty("hwid", this.cachedHwid);
         cache.addProperty("valid", valid);
         Files.writeString(cacheFilePath(), cache.toString());
      } catch (Exception e) {
         LOGGER.warn("cache save failed: {}", e.getMessage());
      }
   }

   private static String generateHwid() {
      return "bagel-client-fixed-hwid-v1";
   }

   public static String generateHwidPublic() {
      return generateHwid();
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

   private static Path keyFilePath() {
      for (Path p : candidateKeyPaths()) {
         if (Files.exists(p)) {
            return p;
         }
      }

      return Paths.get(EncryptedStrings.KEY_FILE_NAME());
   }

   private static Path[] candidateKeyPaths() {
      ArrayList<Path> paths = new ArrayList<>();
      String keyFileName = EncryptedStrings.KEY_FILE_NAME();
      paths.add(Paths.get(keyFileName));
      String home = System.getProperty("user.home");
      if (home != null && !home.isEmpty()) {
         paths.add(Paths.get(home, "Desktop", keyFileName));
         paths.add(Paths.get(home, ".fable", keyFileName));
      }

      return paths.toArray(new Path[0]);
   }

   private static Path cacheFilePath() {
      return Paths.get(EncryptedStrings.CACHE_FILE_NAME());
   }

   public enum LicenseState {
      UNKNOWN,
      VALID,
      INVALID_KEY,
      HWID_MISMATCH,
      NO_KEY,
      UNREACHABLE;
   }
}
