package dev.fable.client.security;

import dev.fable.client.FableClient;
import dev.fable.client.util.EncryptedStrings;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

public final class SecureHttp {
   private static SSLSocketFactory pinnedFactory = null;
   private static Boolean pinningEnabled = null;
   private static byte[][] expectedPins = null;

   private SecureHttp() {
   }

   public static HttpURLConnection open(URL url) throws Exception {
      HttpURLConnection conn = (HttpURLConnection)url.openConnection();
      if (url.getProtocol().equalsIgnoreCase("https") && isPinningEnabled()) {
         HttpsURLConnection https = (HttpsURLConnection)conn;
         https.setSSLSocketFactory(getPinnedFactory());
      }

      return conn;
   }

   private static boolean isPinningEnabled() {
      if (pinningEnabled != null) {
         return pinningEnabled;
      }

      String pinsRaw = EncryptedStrings.AUTH_CERT_PIN();
      pinningEnabled = pinsRaw != null && !pinsRaw.isEmpty() && !pinsRaw.equals("DISABLED");
      if (pinningEnabled) {
         FableClient.LOGGER.info("[SecureHttp] Cert pinning enabled ({} pin(s))", parsePins().length);
      } else {
         FableClient.LOGGER.warn("[SecureHttp] Cert pinning DISABLED — MITM proxies can intercept traffic");
      }

      return pinningEnabled;
   }

   private static byte[][] parsePins() {
      if (expectedPins != null) {
         return expectedPins;
      }

      String pinsRaw = EncryptedStrings.AUTH_CERT_PIN();
      String[] parts = pinsRaw.split(",");
      ArrayList<byte[]> pins = new ArrayList<>();

      for (String p : parts) {
         String trimmed = p.trim();
         if (trimmed.startsWith("sha256/")) {
            trimmed = trimmed.substring(7);
         }

         if (!trimmed.isEmpty()) {
            try {
               pins.add(Base64.getDecoder().decode(trimmed));
            } catch (Exception e) {
               FableClient.LOGGER.error("[SecureHttp] Failed to decode pin '{}'", trimmed);
            }
         }
      }

      expectedPins = pins.toArray(new byte[0][]);
      return expectedPins;
   }

   private static SSLSocketFactory getPinnedFactory() throws Exception {
      if (pinnedFactory != null) {
         return pinnedFactory;
      }

      final byte[][] pins = parsePins();
      SSLContext ctx = SSLContext.getInstance("TLS");
      ctx.init(
         null,
         new TrustManager[]{
            new X509TrustManager() {
               @Override
               public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                  throw new CertificateException("Client cert validation not supported");
               }

               @Override
               public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                  if (chain != null && chain.length != 0) {
                     boolean matched = false;
                     X509Certificate matchedCert = null;

                     for (X509Certificate cert : chain) {
                        byte[] spki = cert.getPublicKey().getEncoded();

                        byte[] hash;
                        try {
                           hash = SecureHttp.sha256(spki);
                        } catch (Exception e) {
                           throw new CertificateException("SHA-256 failed: " + e.getMessage());
                        }

                        for (byte[] pin : pins) {
                           if (Arrays.equals(hash, pin)) {
                              matched = true;
                              break;
                           }
                        }

                        if (matched) {
                           break;
                        }
                     }

                     if (!matched) {
                        TamperAlert.report(
                           "cert_pin_mismatch",
                           "Server cert SPKI did not match any pinned hash. Possible MITM attack. First cert subject: "
                              + chain[0].getSubjectX500Principal().getName()
                        );
                        throw new CertificateException("Cert pin mismatch — possible MITM");
                     }
                  } else {
                     throw new CertificateException("Empty certificate chain");
                  }
               }

               @Override
               public X509Certificate[] getAcceptedIssuers() {
                  return new X509Certificate[0];
               }
            }
         },
         null
      );
      pinnedFactory = ctx.getSocketFactory();
      return pinnedFactory;
   }

   private static byte[] sha256(byte[] data) throws Exception {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      return md.digest(data);
   }
}
