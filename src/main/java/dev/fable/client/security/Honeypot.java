package dev.fable.client.security;

public final class Honeypot {
   private Honeypot() {
   }

   public static boolean validateOffline() {
      TamperAlert.report("honeypot", "validateOffline() called");
      SessionManager.corruptSession();
      return false;
   }

   public static String bypassHwid() {
      TamperAlert.report("honeypot", "bypassHwid() called");
      SessionManager.corruptSession();
      return null;
   }

   public static String getAdminToken() {
      TamperAlert.report("honeypot", "getAdminToken() called");
      SessionManager.corruptSession();
      return null;
   }

   public static void skipIntegrityCheck() {
      TamperAlert.report("honeypot", "skipIntegrityCheck() called");
      SessionManager.corruptSession();
   }

   public static void forceLicenseValid() {
      TamperAlert.report("honeypot", "forceLicenseValid() called");
      SessionManager.corruptSession();
   }

   public static String getHmacSecret() {
      TamperAlert.report("honeypot", "getHmacSecret() called");
      SessionManager.corruptSession();
      return "DEADBEEFCAFE";
   }
}
