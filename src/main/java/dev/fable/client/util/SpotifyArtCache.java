package dev.fable.client.util;

import dev.fable.client.FableClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class SpotifyArtCache {
   private static final Identifier TEXTURE_ID = Identifier.of("fable-client", "dynamic/spotify-art");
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
                  FableClient.LOGGER
                     .info("[Spotify] album art loaded (NativeImage) version={} size={}x{}", new Object[]{artVersion, image.getWidth(), image.getHeight()});
                  if (texture != null) {
                     try {
                        texture.close();
                     } catch (Exception var7) {
                     }

                     texture = null;

                     try {
                        FableClient.MC.getTextureManager().destroyTexture(TEXTURE_ID);
                     } catch (Exception var6) {
                     }
                  }

                  texture = new NativeImageBackedTexture(() -> "fable-spotify-art", image);
                  texture.upload();
                  FableClient.MC.getTextureManager().registerTexture(TEXTURE_ID, texture);
                  lastArtVersion = artVersion;
                  if (!textureLogged) {
                     textureLogged = true;
                     FableClient.LOGGER.info("[Spotify] texture registered id={}", TEXTURE_ID);
                  }
               } catch (Exception e) {
                  FableClient.LOGGER.warn("[Spotify] Failed to update album art texture (version={})", artVersion, e);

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
            FableClient.MC.getTextureManager().destroyTexture(TEXTURE_ID);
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
