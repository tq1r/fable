package com.bagel.client.util;

import com.bagel.client.BagelClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class SpotifyArtCache {
   private static final Identifier TEXTURE_ID = Identifier.method_60655("bagel-client", "dynamic/spotify-art");
   public static final long MIN_PLAUSIBLE_BYTES = 1024L;
   private static volatile NativeImageBackedTexture texture = null;
   private static volatile int lastArtVersion = 0;
   private static volatile boolean textureLogged = false;
   private static volatile NativeImage pendingImage = null;
   private static volatile int pendingVersion = 0;

   private SpotifyArtCache() {
   }

   public static Identifier getTextureId() {
      return texture != null ? TEXTURE_ID : null;
   }

   public static void submitPending(NativeImage image, int artVersion) {
      if (image != null) {
         NativeImage previous = pendingImage;
         if (previous != null && previous != image) {
            try {
               previous.close();
            } catch (Exception var4) {
            }
         }

         pendingImage = image;
         pendingVersion = artVersion;
      }
   }

   public static void checkForUpdate(String artPath, int artVersion) {
      if (artVersion != 0) {
         NativeImage image = pendingImage;
         if (image != null) {
            if (artVersion == pendingVersion) {
               pendingImage = null;

               try {
                  BagelClient.LOGGER
                     .info("[Spotify] album art loaded (NativeImage) version={} size={}x{}", new Object[]{artVersion, image.method_4307(), image.method_4323()});
                  if (texture != null) {
                     try {
                        texture.close();
                     } catch (Exception var7) {
                     }

                     texture = null;

                     try {
                        BagelClient.MC.method_1531().method_4615(TEXTURE_ID);
                     } catch (Exception var6) {
                     }
                  }

                  texture = new NativeImageBackedTexture(image);
                  texture.method_4524();
                  BagelClient.MC.method_1531().method_4616(TEXTURE_ID, texture);
                  lastArtVersion = artVersion;
                  if (!textureLogged) {
                     textureLogged = true;
                     BagelClient.LOGGER.info("[Spotify] texture registered id={}", TEXTURE_ID);
                  }
               } catch (Exception e) {
                  BagelClient.LOGGER.warn("[Spotify] Failed to update album art texture (version={})", artVersion, e);

                  try {
                     image.close();
                  } catch (Exception var5) {
                  }
               }
            }
         }
      }
   }

   public static void release() {
      if (texture != null) {
         try {
            texture.close();
         } catch (Exception var4) {
         }

         try {
            BagelClient.MC.method_1531().method_4615(TEXTURE_ID);
         } catch (Exception var3) {
         }

         texture = null;
         textureLogged = false;
         lastArtVersion = 0;
      }

      NativeImage pending = pendingImage;
      if (pending != null) {
         try {
            pending.close();
         } catch (Exception var2) {
         }

         pendingImage = null;
         pendingVersion = 0;
      }
   }
}
