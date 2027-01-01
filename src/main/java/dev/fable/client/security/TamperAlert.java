package dev.fable.client.security;

import dev.fable.client.FableClient;
import dev.fable.client.license.LicenseManager;
import dev.fable.client.util.EncryptedStrings;
import com.google.gson.Gson;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class TamperAlert {
   private static final Map<String, Long> lastAlertPerType = new HashMap<>();
   private static final long RATE_LIMIT_MS = 60000L;
   private static final Gson gson = new Gson();

   private TamperAlert() {
   }

   public static void report(String alertType, String detail) {
      long now = System.currentTimeMillis();
      Long lastSent = lastAlertPerType.get(alertType);
      if (lastSent == null || now - lastSent >= 60000L) {
         lastAlertPerType.put(alertType, now);
         FableClient.LOGGER.error("[TamperAlert] {} — {}", alertType, detail);
         Thread t = new Thread(() -> sendAlert(alertType, detail), "fable-tamper-alert");
         t.setDaemon(true);
         t.start();
      }
   }

   private static void sendAlert(String alertType, String detail) {
      try {
         String key = getCachedKey();
         String hwid = getCachedHwid();
         String jarHash = JarIntegrity.getJarHash();
         String body = gson.toJson(
            Map.of(
               "key",
               key != null ? key : "unknown",
               "hwid",
               hwid != null ? hwid : "unknown",
               "jar_hash",
               jarHash != null ? jarHash : "unknown",
               "alert_type",
               alertType,
               "detail",
               detail != null ? detail : ""
            )
         );
         long ts = System.currentTimeMillis() / 1000L;
         String nonce = randomNonce();
         String sig = signRequest("POST", EncryptedStrings.TAMPER_PATH(), ts, nonce, body, EncryptedStrings.CLIENT_HMAC_SECRET());
         URL url = new URL(EncryptedStrings.AUTH_URL() + EncryptedStrings.TAMPER_PATH());
         HttpURLConnection conn = SecureHttp.open(url);
         conn.setRequestMethod("POST");
         conn.setConnectTimeout(5000);
         conn.setReadTimeout(5000);
         conn.setRequestProperty("Content-Type", "application/json");
         conn.setRequestProperty(EncryptedStrings.LICENSE_HEADER_SIG(), sig);
         conn.setRequestProperty(EncryptedStrings.LICENSE_HEADER_TS(), String.valueOf(ts));
         conn.setRequestProperty(EncryptedStrings.LICENSE_HEADER_NONCE(), nonce);
         conn.setDoOutput(true);

         try (OutputStream os = conn.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
         }

         int code = conn.getResponseCode();
         if (code != 200) {
            FableClient.LOGGER.warn("[TamperAlert] Server returned {} for alert", code);
         }
      } catch (Exception e) {
         FableClient.LOGGER.warn("[TamperAlert] Failed to send: {}", e.getMessage());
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
