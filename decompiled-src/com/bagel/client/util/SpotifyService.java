package com.bagel.client.util;

import com.bagel.client.BagelClient;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.client.texture.NativeImage;

public final class SpotifyService {
   private static final SpotifyService INSTANCE = new SpotifyService();
   private volatile SpotifyState state = SpotifyState.INACTIVE;
   private volatile boolean stopped;
   private Thread thread;
   private Process bridgeProcess;
   private volatile long startTimeMs = 0L;
   private volatile boolean fallbackActivated = false;
   private static final long BRIDGE_GRACE_MS = 5000L;
   public volatile String songName = "";
   public volatile String artist = "";
   public volatile boolean isPlaying = false;
   public volatile int positionSec = 0;
   public volatile int durationSec = 0;
   public volatile int artVersion = 0;
   public volatile String artUrl = "";
   private volatile SpotifyState lastLoggedState = null;
   private volatile String lastLoggedTrack = null;
   private volatile int lastDecodedArtVersion = 0;

   private SpotifyService() {
   }

   public static SpotifyService get() {
      return INSTANCE;
   }

   public SpotifyState getState() {
      return this.state;
   }

   public void start() {
      this.stopped = false;
      this.startTimeMs = System.currentTimeMillis();
      this.fallbackActivated = false;
      this.lastLoggedState = null;
      this.lastLoggedTrack = null;
      this.thread = new Thread(this::run, "bagel-spotify");
      this.thread.setDaemon(true);
      this.thread.start();
   }

   public void stop() {
      this.stopped = true;
      if (this.bridgeProcess != null) {
         this.bridgeProcess.destroy();
         this.bridgeProcess = null;
      }

      if (this.thread != null) {
         this.thread.interrupt();
      }

      try {
         SpotifyArtCache.release();
      } catch (Exception var2) {
      }
   }

   private void run() {
      String os = System.getProperty("os.name", "").toLowerCase();
      if (os.contains("win")) {
         this.runWindowsBridge();
      } else if (os.contains("mac")) {
         this.runScriptLoop(
            new String[]{
               "osascript",
               "-e",
               "tell application \"System Events\"\nset p to first process whose name is \"Spotify\"\nif p exists then\ntell application \"Spotify\"\nset t to name of current track\nset a to artist of current track\nset s to player state\nset pos to player position\nset dur to duration of current track\nreturn (t & \"||\" & a & \"||\" & s & \"||\" & pos & \"||\" & dur)\nend tell\nend if\nend tell"
            },
            "mac"
         );
      } else if (!os.contains("nix") && !os.contains("nux")) {
         this.state = SpotifyState.NOT_RUNNING;
      } else {
         this.runScriptLoop(
            new String[]{
               "dbus-send",
               "--print-reply",
               "--dest=org.mpris.MediaPlayer2.spotify",
               "/org/mpris/MediaPlayer2",
               "org.freedesktop.DBus.Properties.Get",
               "string:org.mpris.MediaPlayer2.Player",
               "string:Metadata"
            },
            "linux"
         );
      }
   }

   private void runWindowsBridge() {
      Path ps1Path;
      try {
         ps1Path = this.extractBridgeScript();
      } catch (IOException e) {
         BagelClient.LOGGER.error("[Spotify] Failed to extract bridge script", e);
         this.state = SpotifyState.NOT_RUNNING;
         this.runWindowsPollingFallback();
         return;
      }

      boolean firstStart = true;

      while (!this.stopped) {
         try {
            if (firstStart) {
               BagelClient.LOGGER.info("[Spotify] bridge started (SMTC mode)");
               firstStart = false;
            } else {
               BagelClient.LOGGER.info("[Spotify] bridge restarted (SMTC mode)");
            }

            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", ps1Path.toString());
            pb.redirectErrorStream(false);
            this.bridgeProcess = pb.start();
            Thread stderrThread = new Thread(() -> this.consumeStderr(this.bridgeProcess), "bagel-spotify-stderr");
            stderrThread.setDaemon(true);
            stderrThread.start();
            BufferedReader r = new BufferedReader(new InputStreamReader(this.bridgeProcess.getInputStream(), StandardCharsets.UTF_8));

            String line;
            try {
               while (!this.stopped && (line = r.readLine()) != null) {
                  this.parseJsonLine(line);
               }
            } catch (Throwable var12) {
               try {
                  r.close();
               } catch (Throwable var9) {
                  var12.addSuppressed(var9);
               }

               throw var12;
            }

            r.close();
            if (this.bridgeProcess != null) {
               this.bridgeProcess.waitFor();
            }

            try {
               stderrThread.join(2000L);
            } catch (InterruptedException var10) {
            }
         } catch (Exception e) {
            if (this.stopped) {
               return;
            }

            BagelClient.LOGGER.warn("[Spotify] bridge process failed: {}", e.getMessage());
            this.state = SpotifyState.NOT_RUNNING;
            this.isPlaying = false;
         }

         if (this.stopped) {
            return;
         }

         if (!this.fallbackActivated
            && (this.state == SpotifyState.INACTIVE || this.state == SpotifyState.NOT_RUNNING)
            && System.currentTimeMillis() - this.startTimeMs > 5000L) {
            this.fallbackActivated = true;
            BagelClient.LOGGER.warn("[Spotify] SMTC bridge produced no data after 5s; falling back to Get-Process polling.");
            this.runWindowsPollingFallback();
            return;
         }

         try {
            Thread.sleep(2000L);
         } catch (InterruptedException ie) {
            return;
         }
      }
   }

   private void consumeStderr(Process process) {
      if (process != null) {
         String line;
         try (BufferedReader r = new BufferedReader(new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
            while (!this.stopped && (line = r.readLine()) != null) {
               if (line.startsWith("[Spotify] ")) {
                  BagelClient.LOGGER.info(line);
               }
            }
         } catch (IOException var7) {
         }
      }
   }

   private void runWindowsPollingFallback() {
      String ps = "try { $p = Get-Process Spotify -ErrorAction Stop; $p | ForEach-Object { $_.MainWindowTitle } | Where-Object { $_ -ne '' } | Select-Object -First 1 } catch { '' }";

      while (!this.stopped) {
         try {
            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-Command", ps);
            pb.redirectErrorStream(true);
            Process p = pb.start();

            String output;
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
               StringBuilder sb = new StringBuilder();

               String line;
               while ((line = r.readLine()) != null) {
                  sb.append(line).append("\n");
               }

               output = sb.toString().trim();
            }

            p.waitFor();
            this.parseWindowTitle(output);
         } catch (Exception e) {
            if (this.stopped) {
               return;
            }

            this.state = SpotifyState.NOT_RUNNING;
            this.isPlaying = false;
         }

         if (this.stopped) {
            return;
         }

         try {
            Thread.sleep(2000L);
         } catch (InterruptedException ie) {
            return;
         }
      }
   }

   private void parseWindowTitle(String title) {
      if (title == null || title.isEmpty()) {
         this.isPlaying = false;
         this.setState(SpotifyState.NOT_RUNNING);
      } else if (!title.equals("Spotify") && !title.equalsIgnoreCase("Advertisement")) {
         String cleaned = title;
         if (cleaned.endsWith(" - Spotify")) {
            cleaned = cleaned.substring(0, cleaned.length() - " - Spotify".length());
         }

         int dash = cleaned.lastIndexOf(" - ");
         if (dash > 0) {
            this.artist = cleaned.substring(0, dash).trim();
            this.songName = cleaned.substring(dash + 3).trim();
         } else {
            this.songName = cleaned.trim();
            this.artist = "";
         }

         this.isPlaying = true;
         this.setState(SpotifyState.PLAYING);
         this.artVersion = 0;
         this.artUrl = "";
      } else {
         this.isPlaying = false;
         this.setState(this.songName.isEmpty() ? SpotifyState.NOT_RUNNING : SpotifyState.PAUSED);
      }
   }

   private Path extractBridgeScript() throws IOException {
      Path tmp = Files.createTempFile("bagel-spotify-bridge", ".ps1");

      try (InputStream in = this.getClass().getResourceAsStream("/assets/bagel-client/spotify/smtc_bridge.ps1")) {
         if (in == null) {
            throw new IOException("smtc_bridge.ps1 not found on classpath");
         }

         Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
      }

      tmp.toFile().deleteOnExit();
      return tmp;
   }

   private void setState(SpotifyState newState) {
      this.state = newState;
      if (this.lastLoggedState != newState) {
         BagelClient.LOGGER.info("[Spotify] state changed: {} -> {}", this.lastLoggedState, newState);
         this.lastLoggedState = newState;
      }
   }

   private void logTrackIfChanged(String title, String artist) {
      String key = (title == null ? "" : title) + "|" + (artist == null ? "" : artist);
      if (this.lastLoggedTrack == null || !this.lastLoggedTrack.equals(key)) {
         if (!title.isEmpty() || !artist.isEmpty()) {
            BagelClient.LOGGER.info("[Spotify] track: {} - {}", title, artist);
         }

         this.lastLoggedTrack = key;
      }
   }

   private void parseJsonLine(String line) {
      if (line != null && !line.isEmpty()) {
         String trimmed = line.trim();
         if (trimmed.startsWith("{")) {
            try {
               JsonObject o = JsonParser.parseString(trimmed).getAsJsonObject();
               String title = o.has("title") ? o.get("title").getAsString() : "";
               String artist = o.has("artist") ? o.get("artist").getAsString() : "";
               if (title.isEmpty() && artist.isEmpty()) {
                  this.songName = "";
                  this.artist = "";
                  this.isPlaying = false;
                  this.setState(SpotifyState.NOT_RUNNING);
                  return;
               }

               this.songName = title;
               this.artist = artist;
               this.isPlaying = o.has("playing") && o.get("playing").getAsBoolean();
               this.setState(this.isPlaying ? SpotifyState.PLAYING : SpotifyState.PAUSED);
               if (o.has("posMs")) {
                  this.positionSec = (int)(o.get("posMs").getAsLong() / 1000L);
               }

               if (o.has("durMs")) {
                  this.durationSec = (int)(o.get("durMs").getAsLong() / 1000L);
               }

               if (o.has("artVersion")) {
                  this.artVersion = o.get("artVersion").getAsInt();
               }

               if (o.has("artPath")) {
                  this.artUrl = o.get("artPath").getAsString();
               }

               this.logTrackIfChanged(title, artist);
               this.decodeArtIfChanged();
            } catch (Exception var6) {
            }
         }
      }
   }

   private void decodeArtIfChanged() {
      int version = this.artVersion;
      if (version != 0 && this.artUrl != null && !this.artUrl.isEmpty()) {
         if (version != this.lastDecodedArtVersion) {
            this.lastDecodedArtVersion = version;
            Path p = Path.of(this.artUrl);
            if (Files.exists(p)) {
               try {
                  long size = Files.size(p);
                  if (size < 1024L) {
                     return;
                  }
               } catch (Exception ignore) {
                  return;
               }

               try (InputStream in = Files.newInputStream(p)) {
                  NativeImage image = NativeImage.method_4309(in);
                  if (image != null) {
                     SpotifyArtCache.submitPending(image, version);
                  }
               } catch (Exception e) {
                  BagelClient.LOGGER.warn("[Spotify] Failed to decode album art (version={}) {}", version, e.getMessage());
               }
            }
         }
      }
   }

   private void runScriptLoop(String[] cmd, String osKey) {
      while (!this.stopped) {
         try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            StringBuilder out = new StringBuilder();

            String line;
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
               while ((line = r.readLine()) != null) {
                  out.append(line).append("\n");
               }
            }

            p.waitFor();
            this.parseScriptOutput(out.toString().trim(), osKey);
         } catch (Exception e) {
            this.setState(SpotifyState.NOT_RUNNING);
            this.isPlaying = false;
         }

         if (this.stopped) {
            return;
         }

         try {
            Thread.sleep(2000L);
         } catch (InterruptedException ie) {
            return;
         }
      }
   }

   private void parseScriptOutput(String output, String osKey) {
      if (output != null && !output.isEmpty()) {
         if (osKey.equals("mac")) {
            String[] parts = output.split("\\|\\|");
            if (parts.length >= 3) {
               String title = parts[0].trim();
               String artist = parts[1].trim();
               this.songName = title;
               this.artist = artist;
               this.isPlaying = parts[2].trim().equals("playing");
               this.setState(this.isPlaying ? SpotifyState.PLAYING : SpotifyState.PAUSED);
               if (parts.length >= 4) {
                  try {
                     this.positionSec = (int)Double.parseDouble(parts[3].trim());
                  } catch (NumberFormatException var8) {
                  }
               }

               if (parts.length >= 5) {
                  try {
                     this.durationSec = (int)Double.parseDouble(parts[4].trim());
                  } catch (NumberFormatException var7) {
                  }
               }

               this.logTrackIfChanged(title, artist);
            }
         } else if (output.contains("xesam:title")) {
            this.isPlaying = true;
            this.setState(SpotifyState.PLAYING);
            this.songName = "Playing";
            this.artist = "Spotify";
         } else {
            this.isPlaying = false;
            this.setState(SpotifyState.NOT_RUNNING);
         }
      } else {
         this.isPlaying = false;
         this.setState(SpotifyState.NOT_RUNNING);
      }
   }
}
