package dev.fable.client.security;

import dev.fable.client.FableClient;
import java.io.InputStream;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;

public final class JarIntegrity {
   private static String cachedHash = null;
   private static long cachedAt = 0L;

   private JarIntegrity() {
   }

   public static synchronized String getJarHash() {
      if (cachedHash != null) {
         return cachedHash;
      }

      try {
         URL jarUrl = JarIntegrity.class.getProtectionDomain().getCodeSource().getLocation();
         if (jarUrl == null) {
            FableClient.LOGGER.warn("[JarIntegrity] No code source — running from decompiled classpath?");
            cachedHash = "UNKNOWN_NO_CODE_SOURCE";
            return cachedHash;
         }

         String jarPath = URLDecoder.decode(jarUrl.getPath(), "UTF-8");
         if (jarPath.startsWith("/") && jarPath.indexOf(58) == 2) {
            jarPath = jarPath.substring(1);
         }

         Path path;
         if (!Files.exists(path = Paths.get(jarPath))) {
            FableClient.LOGGER.warn("[JarIntegrity] Jar file not found at: {}", jarPath);
            cachedHash = "UNKNOWN_JAR_MISSING";
            return cachedHash;
         }

         MessageDigest md = MessageDigest.getInstance("SHA-256");

         try (InputStream is = Files.newInputStream(path)) {
            byte[] buffer = new byte[8192];

            int read;
            while ((read = is.read(buffer)) != -1) {
               md.update(buffer, 0, read);
            }
         }

         byte[] hash = md.digest();
         StringBuilder hex = new StringBuilder();

         for (byte b : hash) {
            hex.append(String.format("%02x", b));
         }

         cachedHash = hex.toString();
         cachedAt = System.currentTimeMillis();
         FableClient.LOGGER.info("[JarIntegrity] Computed jar hash: {}...", cachedHash.substring(0, 16));
         return cachedHash;
      } catch (Exception e) {
         FableClient.LOGGER.error("[JarIntegrity] Failed to compute jar hash", e);
         cachedHash = "UNKNOWN_ERROR";
         return cachedHash;
      }
   }

   public static boolean isHashUnknown() {
      String h = getJarHash();
      return h == null || h.startsWith("UNKNOWN_");
   }
}
