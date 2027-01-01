package com.bagel.client.util;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.WeakHashMap;

public final class EncryptedStrings {
   private static final byte[] KEY = new byte[]{
      -72,
      34,
      100,
      38,
      110,
      -33,
      -127,
      -22,
      73,
      34,
      48,
      83,
      42,
      -4,
      -123,
      91,
      -40,
      -115,
      -38,
      -80,
      108,
      -62,
      -29,
      -81,
      -125,
      -91,
      -21,
      -101,
      -79,
      -103,
      114,
      -86
   };
   private static final byte[] _CLIENT_HMAC_SECRET = new byte[]{
      -39,
      67,
      51,
      71,
      13,
      -21,
      -46,
      -36,
      125,
      119,
      83,
      60,
      90,
      -91,
      -61,
      3,
      -32,
      -56,
      -23,
      -56,
      53,
      -104,
      -82,
      -102,
      -64,
      -48,
      -34,
      -63,
      -57,
      -45,
      2,
      -61,
      -114,
      83,
      92,
      119,
      58,
      -107,
      -58,
      -82,
      125,
      26,
      2,
      59,
      110,
      -91,
      -47,
      44,
      -85,
      -23,
      -75,
      -7,
      28,
      -86,
      -47,
      -43,
      -42,
      -43,
      -127,
      -81,
      -11,
      -47,
      52,
      -26
   };
   private static final byte[] _AUTH_URL = new byte[]{
      -48, 86, 16, 86, 29, -27, -82, -59, 43, 67, 87, 54, 70, -98, -22, 47, -10, -5, -65, -62, 15, -89, -113, -127, -30, -43, -101
   };
   private static final byte[] _VALIDATE_PATH = new byte[]{-105, 67, 20, 79, 65, -87, -80, -59, 63, 67, 92, 58, 78, -99, -15, 62};
   private static final byte[] _ACTIVATE_PATH = new byte[]{-105, 67, 20, 79, 65, -87, -80, -59, 40, 65, 68, 58, 92, -99, -15, 62};
   private static final byte[] _SESSION_PATH = new byte[]{-105, 67, 20, 79, 65, -87, -80, -59, 58, 71, 67, 32, 67, -109, -21};
   private static final byte[] _HEARTBEAT_PATH = new byte[]{-105, 67, 20, 79, 65, -87, -80, -59, 33, 71, 81, 33, 94, -98, -32, 58, -84};
   private static final byte[] _TAMPER_PATH = new byte[]{-105, 67, 20, 79, 65, -87, -80, -59, 61, 67, 93, 35, 79, -114};
   private static final byte[] _KEY_FILE_NAME = new byte[]{-38, 67, 3, 67, 2, -14, -22, -113, 48, 12, 68, 43, 94};
   private static final byte[] _CACHE_FILE_NAME = new byte[]{
      -38, 67, 3, 67, 2, -14, -19, -125, 42, 71, 94, 32, 79, -47, -26, 58, -69, -27, -65, -98, 6, -79, -116, -63
   };
   private static final byte[] _SESSION_CACHE_FILE = new byte[]{-38, 67, 3, 67, 2, -14, -14, -113, 58, 81, 89, 60, 68, -46, -17, 40, -73, -29};
   private static final byte[] _LICENSE_HEADER_SIG = new byte[]{-64, 15, 6, 71, 9, -70, -19, -57, 58, 75, 87};
   private static final byte[] _LICENSE_HEADER_TS = new byte[]{-64, 15, 6, 71, 9, -70, -19, -57, 61, 81};
   private static final byte[] _LICENSE_HEADER_NONCE = new byte[]{-64, 15, 6, 71, 9, -70, -19, -57, 39, 77, 94, 48, 79};
   private static final byte[] _AUTH_CERT_PIN = new byte[]{-4, 107, 55, 103, 44, -109, -60, -82};
   private static final Map<byte[], String> CACHE = new WeakHashMap<>();

   public static String CLIENT_HMAC_SECRET() {
      return decrypt(_CLIENT_HMAC_SECRET);
   }

   public static String AUTH_URL() {
      return decrypt(_AUTH_URL);
   }

   public static String VALIDATE_PATH() {
      return decrypt(_VALIDATE_PATH);
   }

   public static String ACTIVATE_PATH() {
      return decrypt(_ACTIVATE_PATH);
   }

   public static String SESSION_PATH() {
      return decrypt(_SESSION_PATH);
   }

   public static String HEARTBEAT_PATH() {
      return decrypt(_HEARTBEAT_PATH);
   }

   public static String TAMPER_PATH() {
      return decrypt(_TAMPER_PATH);
   }

   public static String KEY_FILE_NAME() {
      return decrypt(_KEY_FILE_NAME);
   }

   public static String CACHE_FILE_NAME() {
      return decrypt(_CACHE_FILE_NAME);
   }

   public static String SESSION_CACHE_FILE() {
      return decrypt(_SESSION_CACHE_FILE);
   }

   public static String LICENSE_HEADER_SIG() {
      return decrypt(_LICENSE_HEADER_SIG);
   }

   public static String LICENSE_HEADER_TS() {
      return decrypt(_LICENSE_HEADER_TS);
   }

   public static String LICENSE_HEADER_NONCE() {
      return decrypt(_LICENSE_HEADER_NONCE);
   }

   public static String AUTH_CERT_PIN() {
      return decrypt(_AUTH_CERT_PIN);
   }

   private static String decrypt(byte[] enc) {
      byte[] out = new byte[enc.length];

      for (int i = 0; i < enc.length; i++) {
         out[i] = (byte)(enc[i] ^ KEY[i % KEY.length]);
      }

      return new String(out, StandardCharsets.UTF_8);
   }
}
